package com.changedspecial.core.internal.loading;

import com.changedspecial.api.ModMetadata;
import com.changedspecial.core.testing.InMemoryModSource;
import com.changedspecial.core.testing.ModJson;
import com.changedspecial.loader.spi.ModLoadException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JsonModMetadataReaderTest {

    private final JsonModMetadataReader reader = new JsonModMetadataReader();

    @Test
    @DisplayName("解析完整的 mod.json")
    void readsFullMetadata() throws ModLoadException {
        String json = """
                {
                  "id": "example-mod",
                  "name": "Example Mod",
                  "version": "1.2.3",
                  "apiVersion": 1,
                  "description": "demo",
                  "author": "someone",
                  "entrypoint": "com.example.ExampleMod",
                  "dependencies": [
                    {"id": "base-mod", "minVersion": "2.0.0"},
                    {"id": "extra-mod", "optional": true}
                  ]
                }
                """;
        ModMetadata metadata = reader.read(new InMemoryModSource("example-mod", json));

        assertEquals("example-mod", metadata.id());
        assertEquals("Example Mod", metadata.name());
        assertEquals("1.2.3", metadata.version().toString());
        assertEquals(1, metadata.apiVersion());
        assertEquals("demo", metadata.description());
        assertEquals("someone", metadata.author());
        assertEquals("com.example.ExampleMod", metadata.entrypoint());
        assertEquals(2, metadata.dependencies().size());
        assertTrue(metadata.dependencies().get(1).optional());
        assertEquals(1, metadata.requiredDependencies().size());
    }

    @Test
    @DisplayName("只有必需字段时其余取默认值")
    void readsMinimalMetadata() throws ModLoadException {
        ModMetadata metadata = reader.read(
                new InMemoryModSource("min", ModJson.minimal("min", "0.1.0", 1, "")));

        assertEquals("min", metadata.id());
        assertEquals("min", metadata.name());
        assertEquals("", metadata.entrypoint());
        assertEquals(0, metadata.dependencies().size());
    }

    @Test
    @DisplayName("元数据缺失或非法 JSON 时抛 ModLoadException")
    void rejectsBrokenMetadata() {
        ModLoadException missing = assertThrows(ModLoadException.class,
                () -> reader.read(new InMemoryModSource("broken", "not-json")));
        assertTrue(missing.getMessage().contains("broken"));

        String truncated = "{\"id\":\"x\",";
        assertThrows(ModLoadException.class,
                () -> reader.read(new InMemoryModSource("truncated", truncated)));
    }

    @Test
    @DisplayName("缺少必需字段时给出具体原因")
    void reportsMissingFields() {
        ModLoadException noId = assertThrows(ModLoadException.class,
                () -> reader.read(new InMemoryModSource("no-id", "{\"version\":\"1.0.0\",\"apiVersion\":1}")));
        assertTrue(noId.getMessage().contains("id"));

        ModLoadException noVersion = assertThrows(ModLoadException.class,
                () -> reader.read(new InMemoryModSource("no-version", "{\"id\":\"x\",\"apiVersion\":1}")));
        assertTrue(noVersion.getMessage().contains("version"));

        ModLoadException noApi = assertThrows(ModLoadException.class,
                () -> reader.read(new InMemoryModSource("no-api", "{\"id\":\"x\",\"version\":\"1.0.0\"}")));
        assertTrue(noApi.getMessage().contains("apiVersion"));
    }

    @Test
    @DisplayName("apiVersion 必须是非负整数")
    void rejectsNonIntegerApiVersion() {
        assertThrows(ModLoadException.class, () -> reader.read(new InMemoryModSource("fractional",
                "{\"id\":\"x\",\"version\":\"1.0.0\",\"apiVersion\":1.5}")));
        assertThrows(ModLoadException.class, () -> reader.read(new InMemoryModSource("text",
                "{\"id\":\"x\",\"version\":\"1.0.0\",\"apiVersion\":\"1\"}")));
    }

    @Test
    @DisplayName("依赖条目缺 id 或字段类型错误时报错")
    void rejectsBrokenDependencies() {
        assertThrows(ModLoadException.class, () -> reader.read(new InMemoryModSource("dep-no-id",
                "{\"id\":\"x\",\"version\":\"1.0.0\",\"apiVersion\":1,\"dependencies\":[{}]}")));
        assertThrows(ModLoadException.class, () -> reader.read(new InMemoryModSource("dep-not-array",
                "{\"id\":\"x\",\"version\":\"1.0.0\",\"apiVersion\":1,\"dependencies\":{\"id\":\"a\"}}")));
        assertThrows(ModLoadException.class, () -> reader.read(new InMemoryModSource("dep-bad-version",
                "{\"id\":\"x\",\"version\":\"1.0.0\",\"apiVersion\":1,"
                        + "\"dependencies\":[{\"id\":\"a\",\"minVersion\":\"oops\"}]}")));
    }

    @Test
    @DisplayName("非法模组 id 与非法版本被拒绝")
    void rejectsInvalidIdAndVersion() {
        assertThrows(ModLoadException.class, () -> reader.read(new InMemoryModSource("bad-id",
                ModJson.minimal("Bad Id", "1.0.0", 1, ""))));
        assertThrows(ModLoadException.class, () -> reader.read(new InMemoryModSource("bad-version",
                ModJson.minimal("ok-mod", "1.0.0-beta", 1, ""))));
    }
}
