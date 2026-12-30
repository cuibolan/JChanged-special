package com.changedspecial.core;

import com.changedspecial.api.Mod;
import com.changedspecial.api.ModContainer;
import com.changedspecial.api.ModContext;
import com.changedspecial.api.ModEntrypoint;
import com.changedspecial.api.ModState;
import com.changedspecial.api.event.GameTickEvent;
import com.changedspecial.core.testing.InMemoryModSource;
import com.changedspecial.core.testing.ModJson;
import com.changedspecial.desktop.HeadlessBackend;
import com.changedspecial.platform.Storage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ChangedRuntimeTest {

    private HeadlessBackend backend;
    private List<String> logs;

    @BeforeEach
    void setUp() {
        RuntimeTestMod.ticks.clear();
        RuntimeTestMod.unloads.set(0);
        logs = new ArrayList<>();
        backend = new HeadlessBackend(320, 240, new TempStorage());
    }

    @Test
    @DisplayName("空模组目录也能启动、跑帧并正常关闭")
    void startsWithoutMods() {
        ChangedRuntime runtime = new ChangedRuntime(backend, List::of, logs::add);

        assertTrue(runtime.start().isEmpty());
        runtime.tick(0.016);
        runtime.tick(0.032);

        assertEquals(2, runtime.tickCount());
        assertEquals(2, backend.headlessGraphics().frames());

        runtime.shutdown();
        assertTrue(backend.isClosed());
        runtime.shutdown();
        assertTrue(logs.stream().anyMatch(line -> line.contains("runtime headless starting")));
    }

    @Test
    @DisplayName("未启动时 tick 抛 IllegalStateException")
    void tickRequiresStart() {
        ChangedRuntime runtime = new ChangedRuntime(backend, List::of, logs::add);
        assertThrows(IllegalStateException.class, () -> runtime.tick(0.016));
    }

    @Test
    @DisplayName("重复 start 抛 IllegalStateException")
    void startIsSingleShot() {
        ChangedRuntime runtime = new ChangedRuntime(backend, List::of, logs::add);
        runtime.start();
        assertThrows(IllegalStateException.class, runtime::start);
    }

    @Test
    @DisplayName("默认加载流水线：元数据声明入口类，模组收到 tick 事件并在关闭时回调 onUnload")
    void loadsModThroughDefaultPipeline() {
        InMemoryModSource source = new InMemoryModSource("runtime-mod",
                ModJson.minimal("runtime-mod", "1.0.0", 1, RuntimeTestMod.class.getName()));
        ChangedRuntime runtime = new ChangedRuntime(backend, () -> List.of(source), logs::add);

        List<ModContainer> mods = runtime.start();
        assertEquals(1, mods.size());
        assertEquals(ModState.INITIALIZED, mods.get(0).state());

        runtime.tick(0.016);
        runtime.tick(0.016);

        assertEquals(List.of(0L, 1L), RuntimeTestMod.ticks);

        runtime.shutdown();
        assertEquals(1, RuntimeTestMod.unloads.get());
        assertEquals(ModState.UNLOADED, runtime.mods().get(0).state());
        assertThrows(IllegalStateException.class, () -> runtime.tick(0.016));
    }

    /** 供默认流水线反射实例化的测试模组。 */
    @Mod(id = "runtime-mod")
    public static final class RuntimeTestMod implements ModEntrypoint {

        private static final List<Long> ticks = new CopyOnWriteArrayList<>();
        private static final AtomicInteger unloads = new AtomicInteger();

        @Override
        public void onLoad(ModContext context) {
            context.logger().info("runtime test mod loaded");
            context.events().subscribe(GameTickEvent.class, event -> ticks.add(event.tick()));
        }

        @Override
        public void onUnload(ModContext context) {
            unloads.incrementAndGet();
        }
    }

    /** 不落盘的存储实现，避免测试写入用户数据目录。 */
    private static final class TempStorage implements Storage {

        private final Path root = Path.of("build", "runtime-test");

        @Override
        public Path saveDirectory() {
            return root.resolve("saves");
        }

        @Override
        public Path configDirectory() {
            return root.resolve("config");
        }

        @Override
        public Path modDirectory() {
            return root.resolve("mods");
        }

        @Override
        public Path assetDirectory() {
            return root.resolve("assets");
        }

        @Override
        public void ensureDirectories() throws IOException {
            // 测试不创建真实目录
        }
    }
}
