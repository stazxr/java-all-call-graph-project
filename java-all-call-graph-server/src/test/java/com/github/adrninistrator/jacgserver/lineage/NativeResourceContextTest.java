package com.github.adrninistrator.jacgserver.lineage;

import org.junit.jupiter.api.Test;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

class NativeResourceContextTest {
    @Test
    void isolatesBoundaryAndDepth() {
        NativeResourceContext before = NativeResourceContext.root("controller").append(101).append(102);
        NativeResourceContext chain = before.boundary(null);
        NativeResourceContext component = chain.boundary(null);
        NativeResourceContext action = component.boundary("action");
        NativeResourceContext service = action.append(201);
        assertEquals(Arrays.asList(101, 102), before.callPath);
        assertEquals("action", service.rootHash);
        assertEquals(Collections.singletonList(201), service.callPath);
        assertEquals(6, service.level);
        assertFalse(service.canAppend(6));
        assertTrue(service.canAppend(7));
        assertFalse(chain.canAppend(50));
        assertThrows(IllegalArgumentException.class, () -> chain.append(1));
        assertThrows(IllegalArgumentException.class, () -> action.append(0));
        assertThrows(UnsupportedOperationException.class, () -> service.callPath.add(2));
    }

    @Test
    void graphBoundaryContract() {
        Map<String, Object> edge = new HashMap<>(), node = new HashMap<>();
        NativeResourceContext root = NativeResourceContext.root("controller");
        node.put("level", 1);
        assertThrows(RuntimeException.class, () -> NativeResourceContext.advance(root, edge, node, 5));
        edge.put("frameworkBoundary", true);
        NativeResourceContext chain = NativeResourceContext.advance(root, edge, node, 5);
        node.put("level", 2);
        node.put("methodHash", "action");
        NativeResourceContext action = NativeResourceContext.advance(chain, edge, node, 5);
        edge.put("callId", 9);
        node.put("level", 3);
        assertThrows(IllegalArgumentException.class, () -> NativeResourceContext.advance(action, edge, node, 5));
        edge.remove("frameworkBoundary");
        NativeResourceContext service = NativeResourceContext.advance(action, edge, node, 3);
        assertEquals("action", service.rootHash);
        assertEquals(Collections.singletonList(9), service.callPath);
        assertFalse(service.canAppend(3));
        assertThrows(IllegalArgumentException.class, () -> NativeResourceContext.advance(action, edge, node, 2));
    }

    @Test
    void ordinaryPath() {
        NativeResourceContext c = NativeResourceContext.root("root").append(1).append(2);
        assertEquals("root", c.rootHash);
        assertEquals(Arrays.asList(1, 2), c.callPath);
        assertEquals(2, c.level);
        assertFalse(c.canAppend(2));
    }
}
