package com.github.adrninistrator.jacgserver.lineage.database;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class ProjectAppNameTest {
    @Test void detectsCaseInsensitiveConflicts() {
        assertTrue(ProjectAppName.conflicts("E00301ORDER0", "e00301order0"));
        assertTrue(ProjectAppName.conflicts("Order_Service", "ORDER_SERVICE"));
        assertFalse(ProjectAppName.conflicts("Order_Service", "Order_Service2"));
        assertFalse(ProjectAppName.conflicts("Order_Service", null));
    }
    @Test void validatesNames() {
        assertTrue(ProjectAppName.isValid("e00301order0"));
        assertTrue(ProjectAppName.isValid("E00301ORDER0"));
        assertTrue(ProjectAppName.isValid("Order_Service"));
        assertTrue(ProjectAppName.isValid("A"));
        assertTrue(ProjectAppName.isValid("a123456789012345678901234"));
        for (String value : new String[]{null,"","1a","a-b","a b","订单","a1234567890123456789012345"}) {
            assertFalse(ProjectAppName.isValid(value));
        }
    }
}
