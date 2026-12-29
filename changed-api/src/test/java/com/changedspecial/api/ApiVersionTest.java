package com.changedspecial.api;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ApiVersionTest {

    @Test
    @DisplayName("当前 API 版本固定为 1")
    void currentIsOne() {
        assertEquals(1, ApiVersion.CURRENT);
        assertEquals(1, ApiVersion.MIN_SUPPORTED);
    }

    @Test
    @DisplayName("只接受 [MIN_SUPPORTED, CURRENT] 区间内的声明")
    void compatibilityIsClosedInterval() {
        assertTrue(ApiVersion.isCompatible(1));
        assertFalse(ApiVersion.isCompatible(0));
        assertFalse(ApiVersion.isCompatible(-1));
        assertFalse(ApiVersion.isCompatible(2));
    }
}
