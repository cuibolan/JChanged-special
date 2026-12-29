package com.changedspecial.core.internal.mod;

import com.changedspecial.api.EventBus;
import com.changedspecial.api.ModContext;
import com.changedspecial.api.ModLogger;
import com.changedspecial.api.ModMetadata;
import com.changedspecial.api.ResourceManager;

import java.util.Objects;

/**
 * 传给模组的上下文实现。
 *
 * <p>刻意只持有接口引用：模组拿到的是能力视图，不是运行时对象本身，无法顺着上下文
 * 反查核心内部状态。
 *
 * <p>核心内部实现，不属于模组 API。
 */
public final class ModContextImpl implements ModContext {

    private final ModMetadata metadata;
    private final ModLogger logger;
    private final EventBus events;
    private final ResourceManager resources;

    /**
     * 构造上下文。
     *
     * @param metadata  该模组的元数据
     * @param logger    带前缀的日志器
     * @param events    全局事件总线
     * @param resources 资源管理器
     */
    public ModContextImpl(ModMetadata metadata, ModLogger logger, EventBus events, ResourceManager resources) {
        this.metadata = Objects.requireNonNull(metadata, "metadata");
        this.logger = Objects.requireNonNull(logger, "logger");
        this.events = Objects.requireNonNull(events, "events");
        this.resources = Objects.requireNonNull(resources, "resources");
    }

    @Override
    public ModMetadata metadata() {
        return metadata;
    }

    @Override
    public ModLogger logger() {
        return logger;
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
