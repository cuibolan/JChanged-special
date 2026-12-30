package com.changedspecial.core;

import com.changedspecial.api.EventBus;
import com.changedspecial.api.ModContainer;
import com.changedspecial.api.event.GameTickEvent;
import com.changedspecial.core.internal.event.SimpleEventBus;
import com.changedspecial.core.internal.loading.DirectoryModLocator;
import com.changedspecial.core.internal.loading.JsonModMetadataReader;
import com.changedspecial.core.internal.loading.ServiceLoaderModInstantiator;
import com.changedspecial.core.internal.mod.ModManager;
import com.changedspecial.core.internal.resource.ClasspathResourceManager;
import com.changedspecial.core.internal.resource.CompositeResourceManager;
import com.changedspecial.core.internal.resource.StorageResourceManager;
import com.changedspecial.loader.spi.ModLocator;
import com.changedspecial.platform.PlatformBackend;

import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * 运行时门面：装载模组、驱动帧循环、负责有序卸载。
 *
 * <p>宿主（{@code changed-game}）只需持有本对象：构造时注入平台后端，调用 {@link #start()}
 * 完成模组加载，之后每帧调用 {@link #tick(double)}，退出时调用 {@link #shutdown()}。
 *
 * <p>生命周期约定：{@code start} 只允许成功执行一次；{@code tick} 在 {@code start} 之前调用
 * 会抛 {@link IllegalStateException}，避免模组在未加载时收到事件。
 */
public final class ChangedRuntime {

    private final PlatformBackend backend;
    private final SimpleEventBus events;
    private final ModManager modManager;
    private final Consumer<String> log;

    private boolean started;
    private boolean shutdown;
    private long ticks;

    /**
     * 用默认加载策略构造运行时：扫描平台存储的模组目录，读取 {@code mod.json}，
     * 按元数据或 {@code META-INF/services} 实例化入口点。
     *
     * @param backend 平台后端
     */
    public ChangedRuntime(PlatformBackend backend) {
        this(backend, null, System.out::println);
    }

    /**
     * 指定模组发现器构造运行时，便于测试与“从任意目录加载”。
     *
     * @param backend 平台后端
     * @param locator 模组发现器；为 {@code null} 时使用平台存储的模组目录
     * @param log     宿主日志输出
     */
    public ChangedRuntime(PlatformBackend backend, ModLocator locator, Consumer<String> log) {
        this.backend = Objects.requireNonNull(backend, "backend");
        this.log = Objects.requireNonNull(log, "log");
        this.events = new SimpleEventBus(message -> log.accept("[events] " + message));
        ClasspathResourceManager classpath = new ClasspathResourceManager();
        StorageResourceManager engineResources =
                new StorageResourceManager(backend.storage().assetDirectory());
        CompositeResourceManager resources = new CompositeResourceManager(classpath, engineResources);
        ModLocator effectiveLocator = locator == null
                ? new DirectoryModLocator(backend.storage().modDirectory())
                : locator;
        this.modManager = new ModManager(effectiveLocator, new JsonModMetadataReader(),
                new ServiceLoaderModInstantiator(), events, resources, log);
    }

    /**
     * 加载模组并标记运行时进入运行状态。
     *
     * @return 加载结果，失败模组也在其中（状态为 {@code FAILED}）
     * @throws IllegalStateException 重复启动或已关闭时抛出
     */
    public List<ModContainer> start() {
        if (shutdown) {
            throw new IllegalStateException("runtime is already shut down");
        }
        if (started) {
            throw new IllegalStateException("runtime is already started");
        }
        started = true;
        log.accept("runtime " + backend.name() + " starting (" + backend.graphics().width() + "x"
                + backend.graphics().height() + ")");
        return modManager.load();
    }

    /**
     * 推进一帧：开帧、广播 tick 事件、提交帧，最后清空输入边沿。
     *
     * <p>边沿在帧末清理，保证本帧内产生的按下/松开事件能被本帧监听器读到；
     * 按住状态跨帧保留。
     *
     * @param deltaSeconds 与上一帧的间隔秒数
     * @throws IllegalStateException 尚未启动或已关闭时抛出
     */
    public void tick(double deltaSeconds) {
        if (!started) {
            throw new IllegalStateException("runtime must be started before ticking");
        }
        if (shutdown) {
            throw new IllegalStateException("runtime is already shut down");
        }
        backend.graphics().beginFrame();
        backend.graphics().clear(0xFF000000);
        events.publish(new GameTickEvent(ticks, deltaSeconds));
        backend.graphics().endFrame();
        backend.input().poll();
        ticks++;
    }

    /**
     * 卸载模组并关闭平台后端，幂等。
     */
    public void shutdown() {
        if (shutdown) {
            return;
        }
        shutdown = true;
        modManager.unloadAll();
        backend.close();
        log.accept("runtime stopped after " + ticks + " ticks");
    }

    /**
     * 已完成帧数。
     *
     * @return 帧计数
     */
    public long tickCount() {
        return ticks;
    }

    /**
     * 已发现的模组视图。
     *
     * @return 只读列表
     */
    public List<ModContainer> mods() {
        return modManager.view();
    }

    /**
     * 事件总线。
     *
     * @return 全局事件总线
     */
    public EventBus events() {
        return events;
    }

    /**
     * 平台后端。
     *
     * @return 构造时注入的后端
     */
    public PlatformBackend backend() {
        return backend;
    }
}
