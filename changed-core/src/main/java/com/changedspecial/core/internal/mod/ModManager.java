package com.changedspecial.core.internal.mod;

import com.changedspecial.api.ApiVersion;
import com.changedspecial.api.EventBus;
import com.changedspecial.api.Mod;
import com.changedspecial.api.ModContainer;
import com.changedspecial.api.ModContext;
import com.changedspecial.api.ModDependency;
import com.changedspecial.api.ModEntrypoint;
import com.changedspecial.api.ModMetadata;
import com.changedspecial.api.ModState;
import com.changedspecial.api.event.ModFailedEvent;
import com.changedspecial.api.event.ModLoadedEvent;
import com.changedspecial.core.internal.loading.DependencySorter;
import com.changedspecial.core.internal.loading.SortResult;
import com.changedspecial.core.internal.log.PrefixedModLogger;
import com.changedspecial.core.internal.resource.CompositeResourceManager;
import com.changedspecial.loader.spi.ModInstantiator;
import com.changedspecial.loader.spi.ModLoadException;
import com.changedspecial.loader.spi.ModLocator;
import com.changedspecial.loader.spi.ModMetadataReader;
import com.changedspecial.loader.spi.ModSource;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * 模组加载流水线。
 *
 * <p>完整顺序：发现 → 解析元数据 → API 版本门禁 → 依赖排序 → 依赖健康检查 → 实例化 →
 * 入口一致性校验 → 注册资源命名空间 → {@code onLoad} → 广播事件。
 *
 * <p>任一模组失败都不会中断整体启动：失败原因记在记录里并通过 {@link ModFailedEvent} 广播，
 * 依赖它的模组随后会因为“依赖未初始化”一并失败。原型阶段明确不做热重载，所以
 * {@link #load()} 只生效一次。
 *
 * <p>核心内部实现，不属于模组 API。
 */
public final class ModManager {

    private final ModLocator locator;
    private final ModMetadataReader metadataReader;
    private final ModInstantiator instantiator;
    private final EventBus events;
    private final CompositeResourceManager resources;
    private final Consumer<String> log;

    private final List<ModRecord> records = new ArrayList<>();
    private final Map<String, ModContext> contexts = new LinkedHashMap<>();
    private boolean loaded;
    private boolean unloaded;

    /**
     * 构造加载器。
     *
     * @param locator        模组发现器
     * @param metadataReader 元数据解析器
     * @param instantiator   入口点实例化策略
     * @param events         事件总线
     * @param resources      复合资源管理器，用于注册模组命名空间并暴露引擎资源
     * @param log            宿主日志输出
     */
    public ModManager(ModLocator locator,
                      ModMetadataReader metadataReader,
                      ModInstantiator instantiator,
                      EventBus events,
                      CompositeResourceManager resources,
                      Consumer<String> log) {
        this.locator = Objects.requireNonNull(locator, "locator");
        this.metadataReader = Objects.requireNonNull(metadataReader, "metadataReader");
        this.instantiator = Objects.requireNonNull(instantiator, "instantiator");
        this.events = Objects.requireNonNull(events, "events");
        this.resources = Objects.requireNonNull(resources, "resources");
        this.log = Objects.requireNonNull(log, "log");
    }

    /**
     * 执行加载，幂等：重复调用返回同一份结果。
     *
     * @return 按发现顺序排列的模组视图
     */
    public List<ModContainer> load() {
        if (loaded) {
            return view();
        }
        loaded = true;

        List<ModSource> sources = discover();
        Map<String, ModRecord> byId = readCandidates(sources);
        List<ModMetadata> compatible = applyApiVersionGate(byId);

        SortResult sort = DependencySorter.sort(compatible);
        sort.failures().forEach((id, reason) -> fail(byId.get(id), new ModLoadException(id, reason), true));

        for (ModMetadata metadata : sort.ordered()) {
            ModRecord record = byId.get(metadata.id());
            initialize(record, metadata, byId);
        }

        int initialized = 0;
        for (ModRecord record : records) {
            if (record.state() == ModState.INITIALIZED) {
                initialized++;
            }
        }
        log.accept("mod loading finished: " + initialized + " loaded, " + (records.size() - initialized) + " failed");
        return view();
    }

    private List<ModSource> discover() {
        try {
            return locator.locate();
        } catch (ModLoadException e) {
            log.accept("mod discovery failed: " + e.getMessage());
            return List.of();
        }
    }

    private Map<String, ModRecord> readCandidates(List<ModSource> sources) {
        Map<String, ModRecord> byId = new LinkedHashMap<>();
        for (ModSource source : sources) {
            try {
                ModMetadata metadata = metadataReader.read(source);
                ModRecord record = new ModRecord(metadata, source);
                records.add(record);
                byId.putIfAbsent(metadata.id(), record);
            } catch (ModLoadException e) {
                log.accept("skipping mod source " + source.displayName() + ": " + e.getMessage());
                source.close();
            }
        }
        return byId;
    }

    private List<ModMetadata> applyApiVersionGate(Map<String, ModRecord> byId) {
        List<ModMetadata> compatible = new ArrayList<>();
        for (ModRecord record : records) {
            ModMetadata metadata = record.metadata();
            if (byId.get(metadata.id()) != record) {
                fail(record, new ModLoadException(metadata.id(),
                        "duplicate mod id: another source already provides this id"), true);
                continue;
            }
            if (ApiVersion.isCompatible(metadata.apiVersion())) {
                compatible.add(metadata);
            } else {
                fail(record, new ModLoadException(metadata.id(), "declares apiVersion " + metadata.apiVersion()
                        + ", runtime supports [" + ApiVersion.MIN_SUPPORTED + ".." + ApiVersion.CURRENT + "]"), true);
            }
        }
        return compatible;
    }

    private void initialize(ModRecord record, ModMetadata metadata, Map<String, ModRecord> byId) {
        String dependencyProblem = checkDependencies(metadata, byId);
        if (dependencyProblem != null) {
            fail(record, new ModLoadException(metadata.id(), dependencyProblem), true);
            return;
        }
        ModSource source = record.source();
        try {
            ModEntrypoint entrypoint = instantiator.instantiate(source, metadata);
            verifyDeclaration(metadata, entrypoint);
            resources.register(metadata.id(), source.classLoader());
            ModContext context = new ModContextImpl(
                    metadata, new PrefixedModLogger(metadata.id(), log), events, resources);
            contexts.put(metadata.id(), context);
            entrypoint.onLoad(context);
            record.markInitialized(entrypoint);
            events.publish(new ModLoadedEvent(record));
        } catch (ModLoadException e) {
            fail(record, e, true);
        } catch (Exception | LinkageError e) {
            fail(record, new ModLoadException(metadata.id(), "onLoad failed: " + e, e), true);
        }
    }

    private static String checkDependencies(ModMetadata metadata, Map<String, ModRecord> byId) {
        for (ModDependency dependency : metadata.requiredDependencies()) {
            ModRecord target = byId.get(dependency.id());
            if (target == null) {
                return "missing required dependency '" + dependency.id() + "'";
            }
            if (target.state() != ModState.INITIALIZED) {
                return "required dependency '" + dependency.id() + "' is not initialized";
            }
        }
        return null;
    }

    private static void verifyDeclaration(ModMetadata metadata, ModEntrypoint entrypoint) throws ModLoadException {
        Mod annotation = entrypoint.getClass().getAnnotation(Mod.class);
        if (annotation != null && !annotation.id().equals(metadata.id())) {
            throw new ModLoadException(metadata.id(), "entrypoint " + entrypoint.getClass().getName()
                    + " is annotated with id '" + annotation.id() + "', expected '" + metadata.id() + "'");
        }
    }

    private void fail(ModRecord record, ModLoadException cause, boolean publish) {
        if (record == null) {
            return;
        }
        record.markFailed(cause);
        log.accept("mod failed: " + record.id() + " -> " + cause.getMessage());
        if (publish) {
            events.publish(new ModFailedEvent(record, cause));
        }
    }

    /**
     * 按加载的逆序卸载所有已初始化的模组，幂等。
     */
    public void unloadAll() {
        if (unloaded) {
            return;
        }
        unloaded = true;
        List<ModRecord> reversed = new ArrayList<>(records);
        for (int i = reversed.size() - 1; i >= 0; i--) {
            ModRecord record = reversed.get(i);
            if (record.state() != ModState.INITIALIZED) {
                continue;
            }
            ModContext context = contexts.get(record.id());
            record.entrypoint().ifPresent(entrypoint -> {
                try {
                    entrypoint.onUnload(context);
                } catch (Exception e) {
                    log.accept("mod " + record.id() + " failed during unload: " + e);
                }
            });
            resources.unregister(record.id());
            record.markUnloaded();
            record.source().close();
        }
    }

    /**
     * 当前模组视图。
     *
     * @return 按发现顺序排列的只读列表
     */
    public List<ModContainer> view() {
        return List.copyOf(records);
    }

    /**
     * 事件总线。
     *
     * @return 加载器使用的事件总线
     */
    public EventBus events() {
        return events;
    }
}
