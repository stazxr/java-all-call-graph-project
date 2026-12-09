package com.github.adrninistrator.jacgserver.lineage.framework.liteflow;

import com.adrninistrator.jacg.dto.methodcall.MethodCallLineData;
import com.adrninistrator.jacg.dto.writedb.WriteDbData4MethodCall;

import java.util.*;
import java.util.function.Function;

/**
 * Query-order paths; native argument contexts never cross framework boundaries.
 */
public final class LiteFlowPathNormalizer {
    public static List<Node> normalize(List<LiteFlowForwardTraversal.Step> path, boolean up, Function<Integer, WriteDbData4MethodCall> lookup) {
        Objects.requireNonNull(lookup);
        List<Node> out = new ArrayList<>();
        List<Integer> context = new ArrayList<>();
        String root = null;
        for (LiteFlowForwardTraversal.Step step : path) {
            MethodCallLineData row = step.nativeRow;
            Integer id = null;
            List<WriteDbData4MethodCall> evidence = Collections.emptyList();
            if (step.frameworkEdge != null || row == null || row.getMethodCallLevel() == 0) {
                context.clear();
                root = row == null ? null : row.getActualMethodHash();
            } else {
                id = row.getMethodCallId();
                if (id <= 0 || root == null) throw new IllegalArgumentException("Invalid native context: " + step.id);
                context.add(id);
            }
            if (step.frameworkEdge != null && step.frameworkEdge.kind == LiteFlowIndex.Kind.ENTRY)
                evidence = verifyEntry(step.frameworkEdge, lookup);
            // Reverse IDs are in query order, not a forward argument-resolution context.
            out.add(new Node(out.size(), step, id, up ? Collections.emptyList() : context, up ? null : root, evidence));
        }
        return Collections.unmodifiableList(out);
    }

    static List<WriteDbData4MethodCall> verifyEntry(LiteFlowIndex.Row edge, Function<Integer, WriteDbData4MethodCall> lookup) {
        String[] fields = edge.evidence.split(" \\| ", 3);
        if (fields.length != 3 || !edge.from.startsWith("methodHash:") || !fields[0].matches("\\[[0-9]+(, [0-9]+)*\\]"))
            throw new IllegalArgumentException("Invalid ENTRY evidence: " + edge.evidence);
        String hash = edge.from.substring("methodHash:".length());
        List<WriteDbData4MethodCall> rows = new ArrayList<>();
        for (String token : fields[0].substring(1, fields[0].length() - 1).split(", ")) {
            int id = Integer.parseInt(token);
            WriteDbData4MethodCall row = lookup.apply(id);
            if (row == null || row.getCallId() != id || row.getEnabled() != 1 || !Objects.equals(hash, row.getCallerMethodHash()) || !LiteFlowJacgEntryAdapter.isInstructionCall(row.getCallType()))
                throw new IllegalArgumentException("Invalid ENTRY call: " + id);
            rows.add(row);
            hash = row.getCalleeMethodHash();
        }
        WriteDbData4MethodCall last = rows.get(rows.size() - 1);
        if (!Objects.equals(fields[1], last.getCallerMethodHash()) || !Objects.equals(fields[2], last.getCalleeFullMethod()))
            throw new IllegalArgumentException("ENTRY endpoint mismatch");
        return rows;
    }

    public static final class Node {
        public final int level;
        public final String id;
        public final MethodCallLineData nativeRow;
        public final LiteFlowIndex.Row frameworkEdge;
        public final Integer callId;
        public final List<Integer> nativeContext;
        public final String contextRootHash;
        public final List<WriteDbData4MethodCall> entryEvidence;

        private Node(int level, LiteFlowForwardTraversal.Step step, Integer callId, List<Integer> context, String root, List<WriteDbData4MethodCall> evidence) {
            this.level = level;
            id = step.id;
            nativeRow = step.nativeRow;
            frameworkEdge = step.frameworkEdge;
            this.callId = callId;
            nativeContext = Collections.unmodifiableList(new ArrayList<>(context));
            contextRootHash = root;
            entryEvidence = Collections.unmodifiableList(new ArrayList<>(evidence));
        }
    }
}
