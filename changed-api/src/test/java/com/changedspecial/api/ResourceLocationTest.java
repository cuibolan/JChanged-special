package com.changedspecial.api;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ResourceLocationTest {

    @Test
    @DisplayName("namespace:path 正常解析并回写")
    void parsesValidLocation() {
        ResourceLocation location = ResourceLocation.parse("example-mod:textures/tile.png");
        assertEquals("example-mod", location.namespace());
        assertEquals("textures/tile.png", location.path());
        assertEquals("example-mod:textures/tile.png", location.toString());
    }

    @Test
    @DisplayName("缺少 namespace 或多冒号时拒绝")
    void rejectsMalformedText() {
        assertThrows(IllegalArgumentException.class, () -> ResourceLocation.parse("tex/tile.png"));
        assertThrows(IllegalArgumentException.class, () -> ResourceLocation.parse(":tile.png"));
        assertThrows(IllegalArgumentException.class, () -> ResourceLocation.parse("a:"));
        assertThrows(IllegalArgumentException.class, () -> ResourceLocation.parse("a:b:c"));
        assertThrows(IllegalArgumentException.class, () -> ResourceLocation.parse(null));
    }

    @Test
    @DisplayName("大写、空段、上跳目录一律非法")
    void rejectsUnsafePaths() {
        assertThrows(IllegalArgumentException.class, () -> ResourceLocation.parse("Changed:tile.png"));
        assertThrows(IllegalArgumentException.class, () -> ResourceLocation.parse("changed:Tile.png"));
        assertThrows(IllegalArgumentException.class, () -> ResourceLocation.parse("changed:/tile.png"));
        assertThrows(IllegalArgumentException.class, () -> ResourceLocation.parse("changed:tile/"));
        assertThrows(IllegalArgumentException.class, () -> ResourceLocation.parse("changed:a//b.png"));
        assertThrows(IllegalArgumentException.class, () -> ResourceLocation.parse("changed:../secret.txt"));
        assertThrows(IllegalArgumentException.class, () -> ResourceLocation.parse("changed:a/../../secret.txt"));
    }
}
