package com.changedspecial.core.internal.mod;

import com.changedspecial.api.ModContainer;
import com.changedspecial.api.ModEntrypoint;
import com.changedspecial.api.ModMetadata;
import com.changedspecial.api.ModState;
import com.changedspecial.loader.spi.ModSource;

import java.util.Objects;
import java.util.Optional;

/**
 * 运行时的模组记录：元数据、来源、状态、入口点实例与失败原因。
 *
 * <p>只对外暴露 {@link ModContainer} 视图；类加载器与来源对象都留在内部，
 * 模组之间无法通过这里互相摸到对方的类。
 *
 * <p>核心内部实现，不属于模组 API。
 */
public final class ModRecord implements ModContainer {

    private final ModMetadata metadata;
    private final ModSource source;

    private ModState state = ModState.DISCOVERED;
    private ModEntrypoint entrypoint;
    private Throwable failure;

    /**
     * 构造记录。
     *
     * @param metadata 元数据
     * @param source   模组来源
     */
    public ModRecord(ModMetadata metadata, ModSource source) {
        this.metadata = Objects.requireNonNull(metadata, "metadata");
        this.source = Objects.requireNonNull(source, "source");
    }

    @Override
    public String id() {
        return metadata.id();
    }

    @Override
    public ModMetadata metadata() {
        return metadata;
    }

    @Override
    public ModState state() {
        return state;
    }

    @Override
    public Optional<ModEntrypoint> entrypoint() {
        return Optional.ofNullable(entrypoint);
    }

    @Override
    public Optional<Throwable> failure() {
        return Optional.ofNullable(failure);
    }

    /**
     * 模组来源，供加载器读取类加载器与资源。
     *
     * @return 来源对象
     */
    public ModSource source() {
        return source;
    }

    /**
     * 标记为初始化成功。
     *
     * @param entrypoint 入口点实例
     */
    public void markInitialized(ModEntrypoint entrypoint) {
        this.entrypoint = Objects.requireNonNull(entrypoint, "entrypoint");
        this.failure = null;
        this.state = ModState.INITIALIZED;
    }

    /**
     * 标记为失败。
     *
     * @param cause 失败原因
     */
    public void markFailed(Throwable cause) {
        this.failure = Objects.requireNonNull(cause, "cause");
        this.state = ModState.FAILED;
    }

    /**
     * 标记为已卸载。
     */
    public void markUnloaded() {
        this.entrypoint = null;
        this.state = ModState.UNLOADED;
    }
}
