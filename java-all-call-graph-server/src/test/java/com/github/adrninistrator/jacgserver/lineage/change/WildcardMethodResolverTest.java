package com.github.adrninistrator.jacgserver.lineage.change;

import com.github.javaparser.StaticJavaParser;
import com.github.javaparser.ast.CompilationUnit;
import org.junit.jupiter.api.Test;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

public class WildcardMethodResolverTest {
    @Test
    public void importsAndModes() {
        CompilationUnit cu = StaticJavaParser.parse("package demo; import demo.entity.*; import other.*; class Service {}");
        Set<String> index = new HashSet<>(Arrays.asList("demo.entity.Config", "demo.Local"));
        assertEquals("demo.entity.Config", JacgMethodResolver.qualify("Config", cu, index::contains));
        assertEquals("java.lang.Long", JacgMethodResolver.qualify("Long", cu, index::contains));
        assertEquals("demo.entity.Config[]", JacgMethodResolver.qualify("Config...", cu, index::contains));
        assertEquals("demo.Local", JacgMethodResolver.qualify("Local", cu, index::contains));
        String a = "demo.Service:run(demo.entity.Config,java.lang.Long)", b = "demo.Service:run(java.lang.String,java.lang.Long)";
        assertEquals(Collections.singletonList(a), MethodMatcher.select(MethodMatcher.Mode.FULL_SIGNATURE, "demo.Service", "run", Arrays.asList("demo.entity.Config", "java.lang.Long"), Arrays.asList(a, b)));
        assertEquals(Arrays.asList(a, b), MethodMatcher.select(MethodMatcher.Mode.CLASS_METHOD, "demo.Service", "run", null, Arrays.asList(a, b)));
        assertTrue(MethodMatcher.select(MethodMatcher.Mode.FULL_SIGNATURE, "demo.Service", "run", null, Arrays.asList(a, b)).isEmpty());
        index.add("other.Config");
        assertThrows(IllegalArgumentException.class, () -> JacgMethodResolver.qualify("Config", cu, index::contains));
        assertThrows(IllegalArgumentException.class, () -> JacgMethodResolver.qualify("Missing", cu, index::contains));
        index.add("other.Long");
        assertThrows(IllegalArgumentException.class, () -> JacgMethodResolver.qualify("Long", cu, index::contains));
        CompilationUnit generic = StaticJavaParser.parse("class Service<T> {}");
        assertThrows(IllegalArgumentException.class, () -> JacgMethodResolver.qualify("T", generic, q -> true));
    }
}
