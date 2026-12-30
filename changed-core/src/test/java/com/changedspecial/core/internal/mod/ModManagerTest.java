package com.changedspecial.core.internal.mod;

import com.changedspecial.api.Mod;
import com.changedspecial.api.ModContainer;
import com.changedspecial.api.ModContext;
import com.changedspecial.api.ModEntrypoint;
import com.changedspecial.api.ModState;
import com.changedspecial.api.event.ModFailedEvent;
import com.changedspecial.api.event.ModLoadedEvent;
import com.changedspecial.core.internal.event.SimpleEventBus;
import com.changedspecial.core.internal.loading.JsonModMetadataReader;
import com.changedspecial.core.internal.resource.ClasspathResourceManager;
import com.changedspecial.core.internal.resource.CompositeResourceManager;
import com.changedspecial.core.internal.resource.StorageResourceManager;
import com.changedspecial.core.testing.InMemoryModSource;
import com.changedspecial.core.testing.ModJson;
import com.changedspecial.loader.spi.ModLoadException;
import com.changedspecial.loader.spi.ModLocator;
import com.changedspecial.loader.spi.ModSource;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ModManagerTest {

    @Test
    @DisplayName("按依赖顺序初始化并广播 ModLoadedEvent")
    void initializesInDependencyOrder() throws ModLoadException {
        List<String> order = new ArrayList<>();
        AtomicInteger loadedEvents = new AtomicInteger();

        ModManager manager = newManager(List.of(
                        new InMemoryModSource("consumer", ModJson.withDependencies(
                                "consumer", "1.0.0", 1, "test.Consumer", "{\"id\":\"base\"}")),
                        new InMemoryModSource("base", ModJson.minimal("base", "1.0.0", 1, "test.Base"))),
                order, Set.of());

        manager.events().subscribe(ModLoadedEvent.class, event -> loadedEvents.incrementAndGet());

        List<ModContainer> mods = manager.load();

        assertEquals(List.of("load:base", "load:consumer"), order);
        assertEquals(2, loadedEvents.get());
        assertTrue(mods.stream().allMatch(mod -> mod.state() == ModState.INITIALIZED));
    }

    @Test
    @DisplayName("apiVersion 不兼容的模组失败，其余照常加载")
    void incompatibleApiVersionFails() throws ModLoadException {
        List<String> order = new ArrayList<>();

        ModManager manager = newManager(List.of(
                        new InMemoryModSource("future", ModJson.minimal("future", "1.0.0", 2, "test.Future")),
                        new InMemoryModSource("current", ModJson.minimal("current", "1.0.0", 1, "test.Current"))),
                order, Set.of());

        List<ModContainer> mods = manager.load();

        assertEquals(ModState.FAILED, find(mods, "future").state());
        assertTrue(find(mods, "future").failure().orElseThrow().getMessage().contains("apiVersion 2"));
        assertEquals(ModState.INITIALIZED, find(mods, "current").state());
        assertEquals(List.of("load:current"), order);
    }

    @Test
    @DisplayName("缺少必需依赖的模组失败")
    void missingDependencyFails() throws ModLoadException {
        ModManager manager = newManager(List.of(
                        new InMemoryModSource("needy", ModJson.withDependencies(
                                "needy", "1.0.0", 1, "test.Needy", "{\"id\":\"absent\"}"))),
                new ArrayList<>(), Set.of());

        ModContainer mod = manager.load().get(0);

        assertEquals(ModState.FAILED, mod.state());
        assertTrue(mod.failure().orElseThrow().getMessage().contains("absent"));
    }

    @Test
    @DisplayName("依赖初始化失败的模组连带失败")
    void dependentOfFailedModAlsoFails() throws ModLoadException {
        List<String> order = new ArrayList<>();

        ModManager manager = newManager(List.of(
                        new InMemoryModSource("base", ModJson.minimal("base", "1.0.0", 1, "test.Base")),
                        new InMemoryModSource("consumer", ModJson.withDependencies(
                                "consumer", "1.0.0", 1, "test.Consumer", "{\"id\":\"base\"}"))),
                order, Set.of("base"));

        List<ModContainer> mods = manager.load();

        assertEquals(ModState.FAILED, find(mods, "base").state());
        assertEquals(ModState.FAILED, find(mods, "consumer").state());
        assertTrue(find(mods, "consumer").failure().orElseThrow().getMessage()
                .contains("not initialized"));
        assertTrue(order.contains("load:base"), "base 的 onLoad 应被调用过（随后抛错）");
    }

    @Test
    @DisplayName("onLoad 抛异常时标记失败并广播 ModFailedEvent")
    void onLoadFailureIsReported() throws ModLoadException {
        AtomicInteger failures = new AtomicInteger();
        ModManager manager = newManager(List.of(
                        new InMemoryModSource("boom", ModJson.minimal("boom", "1.0.0", 1, "test.Boom"))),
                new ArrayList<>(), Set.of("boom"));
        manager.events().subscribe(ModFailedEvent.class, event -> failures.incrementAndGet());

        ModContainer mod = manager.load().get(0);

        assertEquals(ModState.FAILED, mod.state());
        assertEquals(1, failures.get());
        assertTrue(mod.failure().orElseThrow().getMessage().contains("onLoad failed"));
    }

    @Test
    @DisplayName("入口声明的 @Mod id 与元数据不一致时拒绝加载")
    void rejectsEntrypointAnnotationMismatch() throws ModLoadException {
        ModManager manager = new ModManager(
                locatorOf(List.of(new InMemoryModSource("declared-other",
                        ModJson.minimal("declared-other", "1.0.0", 1, "test")))),
                new JsonModMetadataReader(),
                (source, metadata) -> new WrongDeclaredEntrypoint(),
                new SimpleEventBus(),
                new CompositeResourceManager(new ClasspathResourceManager(),
                        new StorageResourceManager(Path.of("build", "test-resources"))),
                message -> {
                });

        ModContainer mod = manager.load().get(0);

        assertEquals(ModState.FAILED, mod.state());
        assertTrue(mod.failure().orElseThrow().getMessage().contains("annotated with id 'other-mod'"));
    }

    @Test
    @DisplayName("重复 id 时先出现者生效，后者失败")
    void duplicateIdFailsSecondSource() throws ModLoadException {
        List<String> order = new ArrayList<>();
        ModManager manager = newManager(List.of(
                        new InMemoryModSource("first", ModJson.minimal("same", "1.0.0", 1, "test.First")),
                        new InMemoryModSource("second", ModJson.minimal("same", "2.0.0", 1, "test.Second"))),
                order, Set.of());

        List<ModContainer> mods = manager.load();

        assertEquals(2, mods.size());
        assertEquals(ModState.INITIALIZED, mods.get(0).state());
        assertEquals(ModState.FAILED, mods.get(1).state());
        assertTrue(mods.get(1).failure().orElseThrow().getMessage().contains("duplicate"));
        assertEquals(List.of("load:same"), order);
    }

    @Test
    @DisplayName("卸载按加载逆序执行并标记 UNLOADED")
    void unloadRunsInReverseOrder() throws ModLoadException {
        List<String> order = new ArrayList<>();
        ModManager manager = newManager(List.of(
                        new InMemoryModSource("a", ModJson.minimal("a", "1.0.0", 1, "test.A")),
                        new InMemoryModSource("b", ModJson.minimal("b", "1.0.0", 1, "test.B"))),
                order, Set.of());
        manager.load();
        order.clear();

        manager.unloadAll();
        manager.unloadAll();

        assertEquals(List.of("unload:b", "unload:a"), order);
        assertTrue(manager.view().stream().allMatch(mod -> mod.state() == ModState.UNLOADED));
    }

    @Test
    @DisplayName("元数据损坏的来源被跳过，不影响其他模组")
    void brokenSourceIsSkipped() throws ModLoadException {
        List<String> order = new ArrayList<>();
        ModManager manager = newManager(List.of(
                        new InMemoryModSource("broken", "{not json}"),
                        new InMemoryModSource("healthy", ModJson.minimal("healthy", "1.0.0", 1, "test.H"))),
                order, Set.of());

        List<ModContainer> mods = manager.load();

        assertEquals(1, mods.size());
        assertEquals("healthy", mods.get(0).id());
        assertEquals(ModState.INITIALIZED, mods.get(0).state());
    }

    @Test
    @DisplayName("未声明的依赖目录外的模组不受影响，load 幂等")
    void loadIsIdempotent() throws ModLoadException {
        List<String> order = new ArrayList<>();
        ModManager manager = newManager(List.of(
                        new InMemoryModSource("solo", ModJson.minimal("solo", "1.0.0", 1, "test.Solo"))),
                order, Set.of());

        List<ModContainer> first = manager.load();
        List<ModContainer> second = manager.load();

        assertEquals(1, first.size());
        assertEquals(1, second.size());
        assertEquals(List.of("load:solo"), order, "重复 load 不应重复调用 onLoad");
        assertFalse(first.isEmpty());
    }

    private static ModContainer find(List<ModContainer> mods, String id) {
        return mods.stream().filter(mod -> mod.id().equals(id)).findFirst().orElseThrow();
    }

    private static ModManager newManager(List<ModSource> sources, List<String> order, Set<String> failIds) {
        return new ModManager(
                locatorOf(sources),
                new JsonModMetadataReader(),
                (source, metadata) -> new RecordingEntrypoint(metadata.id(), order, failIds.contains(metadata.id())),
                new SimpleEventBus(),
                new CompositeResourceManager(new ClasspathResourceManager(),
                        new StorageResourceManager(Path.of("build", "test-resources"))),
                message -> {
                });
    }

    private static ModLocator locatorOf(List<ModSource> sources) {
        return () -> sources;
    }

    /** 记录生命周期调用，可选择在 onLoad 时抛异常。 */
    public static final class RecordingEntrypoint implements ModEntrypoint {

        private final String id;
        private final List<String> order;
        private final boolean failOnLoad;

        /**
         * 构造测试入口点。
         *
         * @param id         模组标识
         * @param order      生命周期记录
         * @param failOnLoad 是否在 onLoad 抛异常
         */
        public RecordingEntrypoint(String id, List<String> order, boolean failOnLoad) {
            this.id = id;
            this.order = order;
            this.failOnLoad = failOnLoad;
        }

        @Override
        public void onLoad(ModContext context) {
            order.add("load:" + id);
            if (failOnLoad) {
                throw new IllegalStateException("boom from " + id);
            }
        }

        @Override
        public void onUnload(ModContext context) {
            order.add("unload:" + id);
        }
    }

    /** 故意声明了错误 id 的入口点。 */
    @Mod(id = "other-mod")
    public static final class WrongDeclaredEntrypoint implements ModEntrypoint {
    }
}
