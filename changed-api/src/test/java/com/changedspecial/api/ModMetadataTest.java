package com.changedspecial.api;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ModMetadataTest {

    @Test
    @DisplayName("缺省字段被规范化为空串或 id")
    void normalizesOptionalFields() {
        ModMetadata metadata = new ModMetadata(
                "example-mod", null, Version.parse("1.0.0"), 1, null, null, null, null);

        assertEquals("example-mod", metadata.name());
        assertEquals("", metadata.description());
        assertEquals("", metadata.author());
        assertEquals("", metadata.entrypoint());
        assertEquals(List.of(), metadata.dependencies());
    }

    @Test
    @DisplayName("依赖列表不可变")
    void dependenciesAreImmutable() {
        ModMetadata metadata = new ModMetadata(
                "example-mod", "Example", Version.parse("1.0.0"), 1, "", "",
                List.of(ModDependency.required("other-mod")), "");

        assertThrows(UnsupportedOperationException.class,
                () -> metadata.dependencies().add(ModDependency.required("third-mod")));
    }

    @Test
    @DisplayName("requiredDependencies 过滤掉可选依赖")
    void requiredDependenciesFiltersOptional() {
        ModMetadata metadata = new ModMetadata(
                "example-mod", "Example", Version.parse("1.0.0"), 1, "", "",
                List.of(ModDependency.required("a"), ModDependency.optional("b")), "");

        assertEquals(1, metadata.requiredDependencies().size());
        assertEquals("a", metadata.requiredDependencies().get(0).id());
    }

    @Test
    @DisplayName("非法 id / apiVersion 直接拒绝")
    void rejectsInvalidValues() {
        assertThrows(IllegalArgumentException.class,
                () -> new ModMetadata("Bad Id", "n", Version.parse("1.0.0"), 1, "", "", List.of(), ""));
        assertThrows(IllegalArgumentException.class,
                () -> new ModMetadata("1st-mod", "n", Version.parse("1.0.0"), 1, "", "", List.of(), ""));
        assertThrows(IllegalArgumentException.class,
                () -> new ModMetadata("ok-mod", "n", Version.parse("1.0.0"), 0, "", "", List.of(), ""));
        assertThrows(NullPointerException.class,
                () -> new ModMetadata("ok-mod", "n", null, 1, "", "", List.of(), ""));
    }

    @Test
    @DisplayName("isValidId 只接受小写字母开头的 id")
    void validatesIds() {
        assertTrue(ModMetadata.isValidId("example-mod"));
        assertTrue(ModMetadata.isValidId("a"));
        assertTrue(ModMetadata.isValidId("mod_2"));
        assertFalse(ModMetadata.isValidId("Example-Mod"));
        assertFalse(ModMetadata.isValidId("-mod"));
        assertFalse(ModMetadata.isValidId("mod with space"));
        assertFalse(ModMetadata.isValidId(null));
    }
}
