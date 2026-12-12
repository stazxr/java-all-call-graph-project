package com.github.adrninistrator.jacgserver.lineage.framework.liteflow;

import com.adrninistrator.jacg.dto.methodcall.MethodCallLineData;
import org.junit.jupiter.api.Test;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class NativeRootIndexTest {
    @Test
    void uniqueAndAmbiguousRoots() {
        MethodCallLineData a = mock(MethodCallLineData.class), b = mock(MethodCallLineData.class);
        when(a.getActualFullMethod()).thenReturn("a");
        when(b.getActualFullMethod()).thenReturn("b");
        List<MethodCallLineData> one = Collections.singletonList(a), two = Collections.singletonList(b);
        NativeRootIndex index = new NativeRootIndex(Arrays.asList(one, two, two, two, Collections.emptyList()));
        assertSame(one, index.unique("a"));
        assertNull(index.unique("b"));
        assertNull(index.unique("missing"));
        for (int i = 0; i < 100; i++) assertSame(one, index.unique("a"));
        verify(a, times(1)).getActualFullMethod();
        verify(b, times(3)).getActualFullMethod();
    }
}
