package com.github.adrninistrator.jacgserver.lineage.framework.liteflow;

import com.adrninistrator.jacg.dto.annotation.*;
import com.adrninistrator.jacg.dto.writedb.*;
import com.adrninistrator.jacg.handler.annotation.AnnotationHandler;
import com.adrninistrator.jacg.handler.classes.ClassInfoHandler;
import com.adrninistrator.jacg.handler.extendsimpl.JACGExtendsImplHandler;
import com.adrninistrator.jacg.handler.method.MethodInfoHandler;
import com.adrninistrator.jacg.handler.methodcall.MethodCallHandler;
import com.github.adrninistrator.jacgserver.lineage.resource.ResourceArgumentResolver;

import java.beans.Introspector;
import java.util.*;

/**
 * Targeted JACG reads. Handlers must share one stable analysis database/batch.
 */
public final class LiteFlowJacgIndexCollector {
    private static final String[] ANNOTATIONS = {"com.yomahub.liteflow.annotation.LiteflowComponent", "org.springframework.stereotype.Component"};
    private static final int PATH_LIMIT = 20000, DEPTH = 10, TYPE_LIMIT = 20000;
    private final MethodCallHandler calls;
    private final MethodInfoHandler methods;
    private final ClassInfoHandler classes;
    private final AnnotationHandler annotations;
    private final JACGExtendsImplHandler inheritance;
    private final ResourceArgumentResolver arguments;

    public LiteFlowJacgIndexCollector(MethodCallHandler calls, MethodInfoHandler methods, ClassInfoHandler classes, AnnotationHandler annotations, JACGExtendsImplHandler inheritance, ResourceArgumentResolver arguments) {
        this.calls = calls;
        this.methods = methods;
        this.classes = classes;
        this.annotations = annotations;
        this.inheritance = inheritance;
        this.arguments = arguments;
    }

    static void recordMissingClass(String name, List<String> warnings) {
        if (!LiteFlowComponentResolver.isFrameworkBoundary(name))
            warnings.add("CLASS_METADATA_MISSING: " + name);
    }

    private static void refs(LiteFlowElParser.Node n, Set<String> refs) {
        if (n.literal) return;
        if (!n.operator) refs.add(n.value);
        else for (LiteFlowElParser.Node c : n.children) refs(c, refs);
    }

    public LiteFlowIndex collect(LiteFlowXmlScanner.Result scan, Collection<LiteFlowEntryResolver.Rule> entryRules, Collection<LiteFlowComponentResolver.Rule> componentRules) {
        List<String> warnings = new ArrayList<>();
        Set<String> refs = new HashSet<>();
        for (LiteFlowXmlScanner.Chain c : scan.chains) if (c.tree != null) refs(c.tree, refs);
        Map<String, LiteFlowComponentResolver.Type> types = new LinkedHashMap<>();
        Map<String, String> registered = new LinkedHashMap<>();
        Set<String> conflicts = new HashSet<>();
        int candidates = 0;
        annotationsLoop:
        for (String annotation : ANNOTATIONS)
            for (String name : annotations.queryClassesWithAnnotation(false, annotation)) {
                if (++candidates > TYPE_LIMIT) {
                    warnings.add("ANNOTATION_CANDIDATE_LIMIT");
                    break annotationsLoop;
                }
                Map<String, BaseAnnotationAttribute> attrs = annotations.queryAnnotationAttributes4Class(name, annotation);
                BaseAnnotationAttribute value = attrs == null ? null : attrs.get("value");
                if (value != null && !(value instanceof StringAnnotationAttribute)) {
                    warnings.add("COMPONENT_NAME_UNSUPPORTED: " + name);
                    continue;
                }
                String id = value == null ? "" : ((StringAnnotationAttribute) value).getAttributeString();
                if (id == null || id.isEmpty())
                    id = Introspector.decapitalize(name.substring(name.lastIndexOf('.') + 1));
                if (registered.containsKey(name) && !registered.get(name).equals(id)) {
                    warnings.add("COMPONENT_NAME_CONFLICT: " + name);
                    conflicts.add(name);
                } else registered.put(name, id);
            }
        for (Map.Entry<String, String> e : registered.entrySet())
            if (refs.contains(e.getValue()) && !conflicts.contains(e.getKey())) {
                String name = e.getKey();
                Set<String> seen = new HashSet<>();
                while (name != null && !name.equals("java.lang.Object") && seen.add(name) && !types.containsKey(name)) {
                    if (types.size() >= TYPE_LIMIT) {
                        warnings.add("TYPE_LIMIT");
                        break;
                    }
                    WriteDbData4ClassInfo c = classes.queryClassInfoByClassName(name);
                    if (c == null) {
                        recordMissingClass(name, warnings);
                        break;
                    }
                    String parent = inheritance.querySuperClassNameByFull(name);
                    Set<String> signatures = new LinkedHashSet<>();
                    for (WriteDbData4MethodInfo m : methods.queryMethodInfoByClass(name))
                        if ((m.getAccessFlags() & (0x0400 | 0x0008 | 0x0040 | 0x1000)) == 0) {
                            String full = m.getFullMethod();
                            if (full != null && full.startsWith(name + ":"))
                                signatures.add(full.substring(name.length() + 1));
                        }
                    types.put(name, new LiteFlowComponentResolver.Type(name, parent, registered.containsKey(name) && !conflicts.contains(name), registered.get(name), (c.getAccessFlags() & (0x0400 | 0x0200)) == 0, signatures));
                    name = parent;
                }
            }
        LiteFlowEntryResolver resolver = new LiteFlowEntryResolver(entryRules, scan.chains);
        LiteFlowJacgEntryAdapter adapter = new LiteFlowJacgEntryAdapter(calls, arguments, resolver);
        List<LiteFlowEntryResolver.Rule> rules = new ArrayList<>(entryRules);
        rules.add(new LiteFlowEntryResolver.Rule("com.yomahub.liteflow.core.FlowExecutor", "execute2Resp", null, 1));
        Set<String> queried = new HashSet<>();
        Set<Integer> ids = new HashSet<>();
        List<LiteFlowIndexBuilder.Entry> entries = new ArrayList<>();
        Map<String, List<WriteDbData4MethodCall>> incoming = new HashMap<>();
        int[] budget = {PATH_LIMIT};
        for (LiteFlowEntryResolver.Rule rule : rules) {
            if (!queried.add(rule.owner + ":" + rule.method)) continue;
            for (WriteDbData4MethodCall c : calls.queryNormalMethodCallByCalleeClassMethod(rule.owner, rule.method, true)) {
                if (budget[0] <= 0) break;
                if (c.getEnabled() != 1 || rules.stream().noneMatch(x -> x.matches(c.getCalleeFullMethod())) || !ids.add(c.getCallId()))
                    continue;
                expand(c.getCallerMethodHash(), Collections.singletonList(c.getCallId()), adapter, incoming, entries, budget, warnings);
            }
        }
        if (budget[0] <= 0) warnings.add("ENTRY_PATH_LIMIT");
        return new LiteFlowIndexBuilder().build(scan, new LiteFlowComponentResolver(types.values(), componentRules), entries, warnings);
    }

    private void expand(String root, List<Integer> path, LiteFlowJacgEntryAdapter adapter, Map<String, List<WriteDbData4MethodCall>> incoming, List<LiteFlowIndexBuilder.Entry> entries, int[] budget, List<String> warnings) {
        if (budget[0] <= 0) return;
        budget[0]--;
        LiteFlowEntryResolver.Result r = adapter.resolve(root, path, warnings);
        if (r == null) {
            warnings.add("ENTRY_PATH_UNVERIFIED: " + path);
            return;
        }
        boolean unresolved = r.diagnostics.stream().anyMatch(d -> d.startsWith("ROOT_ARG_UNRESOLVED"));
        // Preserve local candidates, but expand root-dependent arguments in separate caller contexts.
        if (!unresolved || !r.chains.isEmpty()) entries.add(new LiteFlowIndexBuilder.Entry(root, path, r));
        if (!unresolved) return;
        if (path.size() >= DEPTH) {
            warnings.add("ENTRY_DEPTH_LIMIT: " + path);
            entries.add(new LiteFlowIndexBuilder.Entry(root, path, r));
            return;
        }
        boolean expanded = false;
        for (WriteDbData4MethodCall c : incoming.computeIfAbsent(root, calls::queryMethodCallByCalleeHash)) {
            if (budget[0] <= 0) break;
            if (c.getEnabled() != 1 || !LiteFlowJacgEntryAdapter.isInstructionCall(c.getCallType()) || path.contains(c.getCallId()))
                continue;
            List<Integer> next = new ArrayList<>();
            next.add(c.getCallId());
            next.addAll(path);
            expanded = true;
            expand(c.getCallerMethodHash(), next, adapter, incoming, entries, budget, warnings);
        }
        if (!expanded && r.chains.isEmpty()) entries.add(new LiteFlowIndexBuilder.Entry(root, path, r));
    }
}
