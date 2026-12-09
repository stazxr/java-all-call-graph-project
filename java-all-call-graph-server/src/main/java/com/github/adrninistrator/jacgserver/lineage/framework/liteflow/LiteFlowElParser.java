package com.github.adrninistrator.jacgserver.lineage.framework.liteflow;

import java.util.*;

/**
 * Conservative parser: unsupported syntax fails closed, never guesses node IDs.
 */
public final class LiteFlowElParser {
    private static final Set<String> OPS = new HashSet<>(Arrays.asList("THEN", "WHEN", "PRE", "FINALLY", "IF", "SWITCH", "FOR", "WHILE", "ITERATOR", "AND", "OR", "NOT", "DO", "TO", "ELSE", "ELSEIF", "BREAK", "DEFAULT"));

    public Node parse(String expression) {
        if (expression == null || expression.length() > 65536) throw new IllegalArgumentException("EL_SIZE");
        Cursor c = new Cursor(expression);
        Node n = c.node(0);
        c.ws();
        if (c.take(';')) c.ws();
        if (c.p != expression.length()) throw c.error();
        return n;
    }

    public static final class Node {
        public final String value;
        public final boolean operator;
        public final List<Node> children;

        Node(String value, boolean operator, List<Node> children) {
            this.value = value;
            this.operator = operator;
            this.children = Collections.unmodifiableList(new ArrayList<>(children));
        }
    }

    private static final class Cursor {
        final String s;
        int p, count;

        Cursor(String s) {
            this.s = s;
        }

        void ws() {
            while (p < s.length() && Character.isWhitespace(s.charAt(p))) p++;
        }

        boolean take(char ch) {
            ws();
            if (p < s.length() && s.charAt(p) == ch) {
                p++;
                return true;
            }
            return false;
        }

        IllegalArgumentException error() {
            return new IllegalArgumentException("EL_UNSUPPORTED at " + p);
        }

        Node node(int depth) {
            if (depth > 64 || ++count > 10000) throw error();
            ws();
            int start = p;
            if (p >= s.length() || !Character.isJavaIdentifierStart(s.charAt(p))) throw error();
            p++;
            while (p < s.length() && Character.isJavaIdentifierPart(s.charAt(p))) p++;
            String id = s.substring(start, p);
            List<Node> children = new ArrayList<>();
            if (!take('(')) return new Node(id, false, children);
            if (!OPS.contains(id) || take(')')) throw error();
            do {
                children.add(node(depth + 1));
            } while (take(','));
            if (!take(')')) throw error();
            // Fluent EL modifiers are intentionally not interpreted in this stage.
            return new Node(id, true, children);
        }
    }
}
