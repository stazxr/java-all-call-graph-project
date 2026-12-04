package com.github.adrninistrator.jacgserver.lineage.change;

import com.github.javaparser.StaticJavaParser;
import com.github.javaparser.ast.CompilationUnit;
import org.junit.jupiter.api.Test;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

public class DeclaredMemberTypeResolverTest {
    private final CompilationUnit cu = StaticJavaParser.parse("package demo; import external.Client; class Service { interface Client {} class Data {} class Nested { interface Client {} } } class Other { interface Alien {} }");
    private final Set<String> index = new HashSet<>(Arrays.asList("demo.Service$Client", "demo.Service$Data", "demo.Service$Nested$Client", "external.Client", "demo.Other$Alien"));

    private String q(String raw) {
        return JacgMethodResolver.qualify(raw, cu, "demo.Service", index::contains);
    }

    @Test
    public void n01Interface() {
        assertEquals("demo.Service$Client", q("Client"));
    }

    @Test
    public void n02Class() {
        assertEquals("demo.Service$Data", q("Data"));
    }

    @Test
    public void n03Array() {
        assertEquals("demo.Service$Data[][]", q("Data[][]"));
    }

    @Test
    public void n04Varargs() {
        assertEquals("demo.Service$Client[]", q("Client..."));
    }

    @Test
    public void n05Scope() {
        assertEquals("demo.Service$Client", q("Client"));
        assertEquals("demo.Service$Nested$Client", JacgMethodResolver.qualify("Client", cu, "demo.Service$Nested", index::contains));
        assertThrows(IllegalArgumentException.class, () -> q("Alien"));
    }

    @Test
    public void n06Overload() {
        String a = "demo.Service:run(demo.Service$Client)", b = "demo.Service:run(external.Client)";
        assertEquals(Collections.singletonList(a), MethodMatcher.select(MethodMatcher.Mode.FULL_SIGNATURE, "demo.Service", "run", Collections.singletonList(q("Client")), Arrays.asList(a, b)));
    }

    @Test
    public void n07MissingIndex() {
        index.remove("demo.Service$Client");
        assertThrows(IllegalArgumentException.class, () -> q("Client"));
        assertTrue(MethodMatcher.select(MethodMatcher.Mode.FULL_SIGNATURE, "demo.Service", "run", null, Collections.singletonList("demo.Service:run(external.Client)")).isEmpty());
    }

    @Test
    public void n08ExplicitImport() {
        CompilationUnit imported = StaticJavaParser.parse("package demo; import external.Outer.Inner; class Service {}");
        assertEquals("external.Outer$Inner", JacgMethodResolver.qualify("Inner", imported, "demo.Service", s -> s.equals("external.Outer$Inner")));
    }
}
