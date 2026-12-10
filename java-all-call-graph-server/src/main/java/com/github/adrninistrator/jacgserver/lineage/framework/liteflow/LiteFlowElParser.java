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
        if (n.literal || c.p != expression.length()) throw c.error();
        return n;
    }

    public static final class Node {
        public final String value;
        public final boolean operator;
        public final boolean literal;
        public final List<Node> children;

        Node(String value, boolean operator, List<Node> children) {
            this(value, operator, false, children);
        }

        Node(String value, boolean operator, boolean literal, List<Node> children) {
            this.literal = literal;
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
            if (p < s.length() && s.charAt(p) >= '0' && s.charAt(p) <= '9') {
                while (p < s.length() && s.charAt(p) >= '0' && s.charAt(p) <= '9') p++;
                String number = s.substring(start, p);
                try { Integer.parseInt(number); } catch (NumberFormatException e) { throw error(); }
                return new Node(number, false, true, Collections.emptyList());
            }
            if (p >= s.length() || !Character.isJavaIdentifierStart(s.charAt(p))) throw error();
            p++;
            while (p < s.length() && Character.isJavaIdentifierPart(s.charAt(p))) p++;
            String id = s.substring(start, p);
            List<Node> children = new ArrayList<>();
            if (!take('(')) return new Node(id, false, children);
            if (!OPS.contains(id) || take(')')) throw error();
            do {
                Node child = node(depth + 1);
                if (child.literal && !("FOR".equals(id) && children.isEmpty())) throw error();
                children.add(child);
            } while (take(','));
            if (!take(')')) throw error();
            Set<String> seen = new HashSet<>();
            while (take('.')) {
                if (++count > 10000) throw error();
                ws(); int begin = p;
                while (p < s.length() && Character.isJavaIdentifierPart(s.charAt(p))) p++;
                String modifier = s.substring(begin, p);
                boolean loop = Arrays.asList("FOR", "WHILE", "ITERATOR").contains(id);
                if (!seen.add(modifier) || !take('(')) throw error();
                List<Node> args = new ArrayList<>();
                String kind;
                if ("id".equals(modifier) || "tag".equals(modifier)) {
                    ws();
                    if (p >= s.length() || s.charAt(p++) != '"') throw error();
                    StringBuilder text = new StringBuilder();
                    while (p < s.length() && s.charAt(p) != '"') {
                        char ch = s.charAt(p++);
                        if (ch == '\\' || Character.isISOControl(ch)) throw error();
                        text.append(ch);
                    }
                    if (p >= s.length()) throw error();
                    p++;
                    args.add(new Node(text.toString(), false, true, Collections.emptyList()));
                    kind = modifier;
                } else {
                    if ("to".equals(modifier) && "SWITCH".equals(id)) kind = "TO";
                    else if ("DO".equals(modifier) && loop) kind = "DO";
                    else if ("BREAK".equals(modifier) && loop && seen.contains("DO")) kind = "BREAK";
                    else throw error();
                    do {
                        Node arg = node(depth + 2);
                        if (arg.literal) throw error();
                        args.add(arg);
                    } while (take(','));
                    if (!"TO".equals(kind) && args.size() != 1) throw error();
                }
                if (!take(')')) throw error();
                children.add(new Node(kind, true, args));
            }
            return new Node(id, true, children);
        }
    }
}
