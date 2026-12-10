package com.github.adrninistrator.jacgserver.lineage.framework.liteflow;

import java.beans.Introspector;
import java.util.*;

/**
 * Metadata-only resolution. The index builder supplies class hierarchy and declared methods.
 */
public final class LiteFlowComponentResolver {
    public static final String NODE = "com.yomahub.liteflow.core.NodeComponent";
    public static final String BOOLEAN = "com.yomahub.liteflow.core.NodeBooleanComponent";
    public static final String SWITCH = "com.yomahub.liteflow.core.NodeSwitchComponent";
    public static final String FOR = "com.yomahub.liteflow.core.NodeForComponent";
    public static final String ITERATOR = "com.yomahub.liteflow.core.NodeIteratorComponent";
    private final Map<String, Type> types = new HashMap<>();
    private final Map<String, List<Type>> ids = new HashMap<>();
    private final List<Rule> rules;

    public LiteFlowComponentResolver(Collection<Type> metadata, Collection<Rule> rules) {
        this.rules = new ArrayList<>(rules);
        for (Type t : metadata) {
            if (types.put(t.name, t) != null) throw new IllegalArgumentException("DUPLICATE_CLASS: " + t.name);
            if (t.registered && t.concrete) {
                String id = t.componentId;
                if (id == null || id.isEmpty())
                    id = Introspector.decapitalize(t.name.substring(t.name.lastIndexOf('.') + 1));
                ids.computeIfAbsent(id, k -> new ArrayList<>()).add(t);
            }
        }
    }

    /**
     * Known framework boundaries; business-class metadata is still required.
     */
    static boolean isFrameworkBoundary(String name) {
        return NODE.equals(name) || BOOLEAN.equals(name) || SWITCH.equals(name)
                || FOR.equals(name) || ITERATOR.equals(name);
    }

    public Result resolve(String id) {
        Result out = new Result();
        List<Type> candidates = ids.getOrDefault(id, Collections.emptyList());
        if (candidates.size() != 1) {
            out.diagnostics.add((candidates.isEmpty() ? "COMPONENT_NOT_FOUND: " : "COMPONENT_AMBIGUOUS: ") + id);
            return out;
        }
        Type t = candidates.get(0);
        Set<String> ancestry = new LinkedHashSet<>();
        String name = t.name;
        while (name != null && ancestry.add(name)) {
            Type x = types.get(name);
            if (x == null) break;
            name = x.parent;
        }
        Set<String> entries = new LinkedHashSet<>();
        for (Rule r : rules) if (ancestry.contains(r.base)) entries.add(r.signature);
        if (entries.isEmpty()) {
            if (ancestry.contains(BOOLEAN)) entries.add("processBoolean()");
            else if (ancestry.contains(SWITCH)) entries.add("processSwitch()");
            else if (ancestry.contains(FOR)) entries.add("processFor()");
            else if (ancestry.contains(ITERATOR)) entries.add("processIterator()");
            else if (ancestry.contains(NODE)) entries.add("process()");
        }
        if (entries.size() != 1) {
            out.diagnostics.add(entries.isEmpty() ? "COMPONENT_TYPE_UNRESOLVED" : "COMPONENT_RULE_CONFLICT");
            return out;
        }
        String entry = entries.iterator().next();
        for (String owner : ancestry) {
            if (owner.startsWith("com.yomahub.liteflow.core.")) break;
            Type x = types.get(owner);
            if (x != null && x.methods.contains(entry)) {
                out.methods.add(owner + ":" + entry);
                return out;
            }
        }
        out.diagnostics.add("COMPONENT_ENTRY_NOT_FOUND: " + entry);
        return out;
    }

    public static final class Type {
        public final String name, parent, componentId;
        public final boolean registered, concrete;
        public final Set<String> methods;

        /**
         * methods are concrete non-bridge, non-static declared signatures, e.g. process().
         */
        public Type(String name, String parent, boolean registered, String componentId, boolean concrete, Collection<String> methods) {
            this.name = name;
            this.parent = parent;
            this.registered = registered;
            this.componentId = componentId;
            this.concrete = concrete;
            this.methods = new LinkedHashSet<>(methods);
        }
    }

    public static final class Rule {
        public final String base, signature;

        public Rule(String base, String signature) {
            this.base = Objects.requireNonNull(base);
            this.signature = Objects.requireNonNull(signature);
        }
    }

    public static final class Result {
        public final Set<String> methods = new LinkedHashSet<>();
        public final List<String> diagnostics = new ArrayList<>();
    }
}
