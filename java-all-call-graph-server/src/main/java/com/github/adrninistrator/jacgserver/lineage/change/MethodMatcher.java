package com.github.adrninistrator.jacgserver.lineage.change;

import java.util.*;

/**
 * Pure matching: never silently fall back to name-only.
 */
public final class MethodMatcher {
    public static String erase(String type) {
        StringBuilder b = new StringBuilder();
        int depth = 0;
        for (char c : type.toCharArray()) {
            if (c == '<') depth++;
            else if (c == '>') depth--;
            else if (depth == 0 && !Character.isWhitespace(c)) b.append(c);
            if (depth < 0) throw new IllegalArgumentException("Invalid generic type: " + type);
        }
        if (depth != 0) throw new IllegalArgumentException("Invalid generic type: " + type);
        return b.toString().replace("...", "[]");
    }

    public static List<String> select(Mode mode, String owner, String name, List<String> types, Collection<String> candidates) {
        String prefix = owner + ":" + name + "(";
        Set<String> result = new TreeSet<>();
        for (String c : candidates) {
            if (!c.startsWith(prefix) || !c.endsWith(")")) continue;
            if (mode == Mode.CLASS_METHOD || (types != null && c.equals(prefix + String.join(",", types) + ")")))
                result.add(c);
        }
        return new ArrayList<>(result);
    }

    public enum Mode {FULL_SIGNATURE, CLASS_METHOD}
}
