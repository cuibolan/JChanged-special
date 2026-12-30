package com.changedspecial.example;

import com.changedspecial.api.EventBus;
import com.changedspecial.api.EventListener;
import com.changedspecial.api.Mod;
import com.changedspecial.api.ModContext;
import com.changedspecial.api.ModEntrypoint;
import com.changedspecial.api.ModLogger;
import com.changedspecial.api.ModMetadata;
import com.changedspecial.api.ResourceLocation;
import com.changedspecial.api.ResourceManager;
import com.changedspecial.api.Subscription;
import com.changedspecial.api.Version;
import com.changedspecial.api.event.GameEvent;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.ServiceLoader;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ExampleModTest {

    @Test
    @DisplayName("mod.json 与 @Mod 注解、ServiceLoader 声明保持一致")
    void metadataMatchesAnnotation() throws IOException {
        String json = readResource("mod.json");
        String entrypoint = readResource("META-INF/services/com.changedspecial.api.ModEntrypoint").trim();

        assertEquals(ExampleMod.class.getName(), entrypoint);

        Mod annotation = ExampleMod.class.getAnnotation(Mod.class);
        assertNotNull(annotation, "入口类必须标注 @Mod");
        assertEquals("example-mod", annotation.id());
        assertTrue(json.contains("\"id\": \"example-mod\""), "mod.json 的 id 必须与注解一致");
        assertTrue(json.contains("\"apiVersion\": 1"), "示例模组必须声明 apiVersion 1");
    }

    @Test
    @DisplayName("ServiceLoader 能发现示例模组")
    void serviceLoaderFindsEntrypoint() {
        List<ModEntrypoint> found = new ArrayList<>();
        ServiceLoader.load(ModEntrypoint.class, ExampleMod.class.getClassLoader()).forEach(found::add);

        assertTrue(found.stream().anyMatch(entrypoint -> entrypoint instanceof ExampleMod));
    }

    @Test
    @DisplayName("onLoad 读取占位资源并订阅 tick，onUnload 正常收尾")
    void lifecycleWithFakeContext() {
        RecordingContext context = new RecordingContext();
        ExampleMod mod = new ExampleMod();

        mod.onLoad(context);
        mod.onUnload(context);

        assertTrue(context.messages.stream().anyMatch(line -> line.contains("example mod loaded")));
        assertTrue(context.messages.stream().anyMatch(line -> line.contains("placeholder resource says")));
        assertTrue(context.messages.stream().anyMatch(line -> line.contains("example mod unloaded")));
        assertEquals(1, context.resourcesReads);
    }

    @Test
    @DisplayName("缺少占位资源时只告警，不抛异常")
    void missingResourceOnlyWarns() {
        RecordingContext context = new RecordingContext();
        context.exists = false;

        new ExampleMod().onLoad(context);

        assertTrue(context.messages.stream().anyMatch(line -> line.contains("placeholder resource missing")));
        assertEquals(0, context.resourcesReads);
    }

    private static String readResource(String path) throws IOException {
        try (InputStream stream = ExampleModTest.class.getClassLoader().getResourceAsStream(path)) {
            assertNotNull(stream, "missing test resource: " + path);
            ByteArrayOutputStream buffer = new ByteArrayOutputStream();
            stream.transferTo(buffer);
            return buffer.toString(StandardCharsets.UTF_8);
        }
    }

    /** 最小 ModContext 实现，只记录模组真正用到的能力。 */
    private static final class RecordingContext implements ModContext {

        private final List<String> messages = new ArrayList<>();
        private final EventBus events = new CountingEventBus();
        private final ResourceManager resources = new ResourceManager() {
            @Override
            public boolean exists(ResourceLocation location) {
                return exists;
            }

            @Override
            public InputStream open(ResourceLocation location) {
                resourcesReads++;
                return new ByteArrayInputStream("hello from placeholder\n".getBytes(StandardCharsets.UTF_8));
            }

            @Override
            public List<ResourceLocation> list(String namespace) {
                return List.of();
            }
        };

        private boolean exists = true;
        private int resourcesReads;

        @Override
        public ModMetadata metadata() {
            return ModMetadata.of("example-mod", Version.parse("0.1.0"), 1);
        }

        @Override
        public ModLogger logger() {
            return new RecordingLogger(messages);
        }

        @Override
        public EventBus events() {
            return events;
        }

        @Override
        public ResourceManager resources() {
            return resources;
        }
    }

    /** 只统计订阅数量的空实现。 */
    private static final class CountingEventBus implements EventBus {

        private int subscriptions;

        @Override
        public <T extends GameEvent> Subscription subscribe(Class<T> type, EventListener<T> listener) {
            subscriptions++;
            return new Subscription() {
                private boolean active = true;

                @Override
                public void close() {
                    active = false;
                }

                @Override
                public boolean isActive() {
                    return active;
                }
            };
        }

        @Override
        public void publish(GameEvent event) {
            // 测试不驱动事件
        }
    }

    /** 把日志写进列表，便于断言。 */
    private static final class RecordingLogger implements ModLogger {

        private final List<String> messages;

        private RecordingLogger(List<String> messages) {
            this.messages = messages;
        }

        @Override
        public void debug(String message) {
            messages.add("DEBUG " + message);
        }

        @Override
        public void info(String message) {
            messages.add("INFO " + message);
        }

        @Override
        public void warn(String message) {
            messages.add("WARN " + message);
        }

        @Override
        public void error(String message) {
            messages.add("ERROR " + message);
        }

        @Override
        public void error(String message, Throwable cause) {
            messages.add("ERROR " + message + " " + cause);
        }
    }
}
