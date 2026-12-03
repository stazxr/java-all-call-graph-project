package com.github.adrninistrator.jacgserver.lineage.change;

import java.util.*;

public class MethodMatcherSmoke {
    public static void main(String[] args) {
        List<String> c = Arrays.asList("demo.A:f(java.lang.Long,java.util.List,boolean)", "demo.A:f(java.lang.String,java.util.List,boolean)", "demo.B:f(java.lang.Long,java.util.List,boolean)");
        check(MethodMatcher.select(MethodMatcher.Mode.FULL_SIGNATURE, "demo.A", "f", Arrays.asList("java.lang.Long", "java.util.List", "boolean"), c).size() == 1);
        check(MethodMatcher.select(MethodMatcher.Mode.CLASS_METHOD, "demo.A", "f", null, c).size() == 2);
        check(MethodMatcher.select(MethodMatcher.Mode.FULL_SIGNATURE, "demo.A", "f", null, c).isEmpty());
        check(MethodMatcher.select(MethodMatcher.Mode.FULL_SIGNATURE, "demo.A", "f", Arrays.asList("Long", "java.util.List", "boolean"), c).isEmpty());
        check(MethodMatcher.erase("Map<String,List<Long>>[]").equals("Map[]"));
        check(MethodMatcher.erase("String...").equals("String[]"));
        System.out.println("PASS 6 matcher checks");
    }

    static void check(boolean b) {
        if (!b) throw new AssertionError();
    }
}
