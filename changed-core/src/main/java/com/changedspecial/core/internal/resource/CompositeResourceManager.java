package com.changedspecial.core.internal.resource;

import com.changedspecial.api.ResourceLocation;
import com.changedspecial.api.ResourceManager;

import java.io.IOException;
import java.io.InputStream;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * 合并模组类加载器资源与引擎索引资源的复合只读管理器。
 *
 * <p>查询顺序：先查模组命名空间（模组自身资源优先），未命中再回退到引擎资源；
 * 列表按定位符合并去重。对外只暴露 {@link ResourceManager} 契约，
 * 模组拿不到两侧的具体实现与磁盘路径。
 *
 * <p>核心内部实现，不属于模组 API。
 */
public final class CompositeResourceManager implements ResourceManager {

    private final ClasspathResourceManager mods;
    private final ResourceManager engine;

    /**
     * 构造复合管理器。
     *
     * @param mods   模组类加载器资源管理器
     * @param engine 引擎索引资源管理器（未导入时应为空行为实现）
     */
    public CompositeResourceManager(ClasspathResourceManager mods, ResourceManager engine) {
        this.mods = Objects.requireNonNull(mods, "mods");
        this.engine = Objects.requireNonNull(engine, "engine");
    }

    @Override
    public boolean exists(ResourceLocation location) {
        return mods.exists(location) || engine.exists(location);
    }

    @Override
    public InputStream open(ResourceLocation location) throws IOException {
        if (mods.exists(location)) {
            return mods.open(location);
        }
        return engine.open(location);
    }

    @Override
    public List<ResourceLocation> list(String namespace) {
        Set<ResourceLocation> merged = new LinkedHashSet<>(mods.list(namespace));
        merged.addAll(engine.list(namespace));
        return List.copyOf(merged);
    }

    /**
     * 注册模组命名空间，委托给模组侧管理器。
     *
     * @param namespace 模组标识
     * @param loader    模组类加载器
     */
    public void register(String namespace, ClassLoader loader) {
        mods.register(namespace, loader);
    }

    /**
     * 注销模组命名空间，委托给模组侧管理器。
     *
     * @param namespace 模组标识
     */
    public void unregister(String namespace) {
        mods.unregister(namespace);
    }

    /**
     * 当前已注册的模组命名空间。
     *
     * @return 命名空间集合的不可变视图
     */
    public Set<String> namespaces() {
        return mods.namespaces();
    }
}
