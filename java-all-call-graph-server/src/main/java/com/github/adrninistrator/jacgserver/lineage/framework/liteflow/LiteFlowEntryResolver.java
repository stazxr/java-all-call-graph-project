package com.github.adrninistrator.jacgserver.lineage.framework.liteflow;

import java.util.*;

/**
 * Resolves one verified Java invocation; no global mapping of wrapper methods to chains.
 */
public final class LiteFlowEntryResolver {
    private final List<Rule> rules = new ArrayList<>();
    private final Map<String, Integer> counts = new HashMap<>();

    public LiteFlowEntryResolver(Collection<Rule> custom, Collection<LiteFlowXmlScanner.Chain> chains) {
        rules.add(new Rule("com.yomahub.liteflow.core.FlowExecutor", "execute2Resp", null, 1));
        rules.addAll(custom);
        for (LiteFlowXmlScanner.Chain c : chains) counts.merge(c.id, 1, Integer::sum);
    }

    /**
     * null means not a recognized execution entry.
     */
    public Result resolve(int id, String callerHash, String callee, Arguments arguments) {
        Set<Integer> positions = new LinkedHashSet<>();
        for (Rule r : rules) if (r.matches(callee)) positions.add(r.chainIdArg);
        if (positions.isEmpty()) return null;
        Result out = new Result(id, callerHash, callee);
        if (positions.size() != 1) {
            out.diagnostics.add("ENTRY_RULE_CONFLICT");
            return out;
        }
        Values v = arguments.resolve(positions.iterator().next());
        out.diagnostics.addAll(v.warnings);
        if (v.values.isEmpty()) out.diagnostics.add("CHAIN_ID_UNRESOLVED");
        for (String s : v.values) {
            int n = counts.getOrDefault(s, 0);
            if (n == 1) out.chains.add(s);
            else out.diagnostics.add((n == 0 ? "CHAIN_NOT_FOUND: " : "CHAIN_AMBIGUOUS: ") + s);
        }
        return out;
    }

    public interface Arguments {
        Values resolve(int position);
    }

    public static final class Rule {
        public final String owner, method, signature;
        public final int chainIdArg;

        public Rule(String owner, String method, String signature, int chainIdArg) {
            this.owner = Objects.requireNonNull(owner);
            this.method = Objects.requireNonNull(method);
            this.signature = signature;
            if (chainIdArg < 1) throw new IllegalArgumentException("chainIdArg");
            this.chainIdArg = chainIdArg;
        }

        boolean matches(String full) {
            return full.startsWith(owner + ":" + method + "(") && (signature == null || signature.equals(full));
        }
    }

    public static final class Values {
        public final Set<String> values;
        public final List<String> warnings;

        public Values(Collection<String> values, Collection<String> warnings) {
            this.values = Collections.unmodifiableSet(new LinkedHashSet<>(values));
            this.warnings = Collections.unmodifiableList(new ArrayList<>(warnings));
        }
    }

    public static final class Result {
        public final int callId;
        public final String callerHash, callee;
        public final Set<String> chains = new LinkedHashSet<>();
        public final List<String> diagnostics = new ArrayList<>();

        Result(int id, String hash, String callee) {
            this.callId = id;
            this.callerHash = hash;
            this.callee = callee;
        }
    }
}
