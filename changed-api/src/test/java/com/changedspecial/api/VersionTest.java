package com.changedspecial.api;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VersionTest {

    @Test
    @DisplayName("省略次要/修订号时补零")
    void normalizesShortVersions() {
        assertEquals(Version.of(1, 0, 0), Version.parse("1"));
        assertEquals(Version.of(1, 2, 0), Version.parse("1.2"));
        assertEquals(Version.of(1, 2, 3), Version.parse("1.2.3"));
        assertEquals(Version.of(1, 2, 3), Version.parse("  1.2.3  "));
    }

    @Test
    @DisplayName("比较遵循 major > minor > patch")
    void comparesBySegments() {
        assertTrue(Version.parse("2.0.0").compareTo(Version.parse("1.9.9")) > 0);
        assertTrue(Version.parse("1.10.0").compareTo(Version.parse("1.9.0")) > 0);
        assertTrue(Version.parse("1.0.10").compareTo(Version.parse("1.0.9")) > 0);
        assertEquals(0, Version.parse("1.0").compareTo(Version.parse("1.0.0")));
    }

    @Test
    @DisplayName("isAtLeast 覆盖相等、更高、更低三种情况")
    void isAtLeastHandlesEquality() {
        Version current = Version.parse("1.4.0");
        assertTrue(current.isAtLeast(Version.parse("1.4.0")));
        assertTrue(current.isAtLeast(Version.parse("1.3.9")));
        assertFalse(current.isAtLeast(Version.parse("1.4.1")));
        assertTrue(current.isAtLeast(Version.ZERO));
    }

    @Test
    @DisplayName("非法文本一律抛 IllegalArgumentException")
    void rejectsInvalidText() {
        assertThrows(IllegalArgumentException.class, () -> Version.parse(null));
        assertThrows(IllegalArgumentException.class, () -> Version.parse(""));
        assertThrows(IllegalArgumentException.class, () -> Version.parse("v1.0.0"));
        assertThrows(IllegalArgumentException.class, () -> Version.parse("1.2.3.4"));
        assertThrows(IllegalArgumentException.class, () -> Version.parse("1.x"));
        assertThrows(IllegalArgumentException.class, () -> Version.of(-1, 0, 0));
    }

    @Test
    @DisplayName("toString 固定输出三段")
    void toStringIsAlwaysThreeSegments() {
        assertEquals("1.0.0", Version.parse("1").toString());
        assertEquals("1.2.3", Version.parse("1.2.3").toString());
    }
}
