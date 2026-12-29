package com.changedspecial.core.internal.json;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JsonTest {

    @Test
    @DisplayName("解析嵌套对象、数组与基本类型")
    @SuppressWarnings("unchecked")
    void parsesNestedStructures() {
        String text = """
                {
                  "id": "example-mod",
                  "apiVersion": 1,
                  "enabled": true,
                  "missing": null,
                  "dependencies": [
                    {"id": "a", "minVersion": "1.2.0"},
                    {"id": "b", "optional": false}
                  ]
                }
                """;
        Map<String, Object> root = Json.parseObject(text);

        assertEquals("example-mod", root.get("id"));
        assertEquals(1.0, root.get("apiVersion"));
        assertEquals(Boolean.TRUE, root.get("enabled"));
        assertNull(root.get("missing"));

        List<Object> dependencies = (List<Object>) root.get("dependencies");
        assertEquals(2, dependencies.size());
        assertEquals("a", ((Map<String, Object>) dependencies.get(0)).get("id"));
        assertEquals("1.2.0", ((Map<String, Object>) dependencies.get(0)).get("minVersion"));
    }

    @Test
    @DisplayName("支持转义与 unicode")
    void handlesEscapes() {
        Map<String, Object> root = Json.parseObject("{\"text\":\"line\\nquote\\\"\\\\\\u4e2d\"}");
        assertEquals("line\nquote\"\\中", root.get("text"));
    }

    @Test
    @DisplayName("空对象与空数组")
    void parsesEmptyContainers() {
        assertTrue(Json.parseObject("{}").isEmpty());
        assertEquals(List.of(), Json.parse("[]"));
    }

    @Test
    @DisplayName("语法错误一律抛 JsonException")
    void rejectsMalformedJson() {
        assertThrows(Json.JsonException.class, () -> Json.parse("{"));
        assertThrows(Json.JsonException.class, () -> Json.parse("{\"a\":}"));
        assertThrows(Json.JsonException.class, () -> Json.parse("{\"a\":1,}"));
        assertThrows(Json.JsonException.class, () -> Json.parse("{\"a\":\"unterminated}"));
        assertThrows(Json.JsonException.class, () -> Json.parse("{\"a\":1} trailing"));
        assertThrows(Json.JsonException.class, () -> Json.parse("[1, 2"));
        assertThrows(Json.JsonException.class, () -> Json.parse("nope"));
        assertThrows(Json.JsonException.class, () -> Json.parse(null));
    }

    @Test
    @DisplayName("顶层必须是对象时才允许 parseObject")
    void parseObjectRequiresObjectRoot() {
        assertThrows(Json.JsonException.class, () -> Json.parseObject("[1,2,3]"));
        assertThrows(Json.JsonException.class, () -> Json.parseObject("\"text\""));
    }
}
