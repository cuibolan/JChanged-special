package com.changedspecial.core.internal.resource;

import com.changedspecial.api.ResourceLocation;
import com.changedspecial.api.ResourceManager;
import com.changedspecial.api.ResourceNotFoundException;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 基于类加载器的资源管理器。
 *
 * <p>命名空间到类加载器的映射在模组初始化后注册：{@code example-mod:textures/x.png} 会交给
 * 该模组自己的类加载器去解析，因此不同模组的同名路径互不干扰，也不需要模组暴露文件系统路径。
 *
 * <p>核心内部实现，不属于模组 API。
 */
public final class ClasspathResourceManager implements ResourceManager {

    private final Map<String, ClassLoader> namespaces = new ConcurrentHashMap<>();

    /**
     * 为空实例，任何查询都视为不存在。
     */
    public ClasspathResourceManager() {
    }

    /**
     * 注册命名空间。
     *
     * @param namespace 命名空间，通常是模组标识
     * @param classLoader 用于解析该命名空间资源的类加载器
     * @throws IllegalArgumentException 命名空间为非法的资源命名空间时抛出
     */
    public void register(String namespace, ClassLoader classLoader) {
        Objects.requireNonNull(namespace, "namespace");
        Objects.requireNonNull(classLoader, "classLoader");
        if (namespace.isBlank()) {
            throw new IllegalArgumentException("namespace must not be blank");
        }
        namespaces.put(namespace, classLoader);
    }

    /**
     * 注销命名空间。
     *
     * @param namespace 命名空间
     */
    public void unregister(String namespace) {
        namespaces.remove(namespace);
    }

    /**
     * 当前已注册的命名空间。
     *
     * @return 命名空间集合的不可变视图
     */
    public java.util.Set<String> namespaces() {
        return java.util.Set.copyOf(namespaces.keySet());
    }

    @Override
    public boolean exists(ResourceLocation location) {
        return resolve(location).isPresent();
    }

    @Override
    public InputStream open(ResourceLocation location) throws IOException {
        Optional<InputStream> stream = resolve(location);
        if (stream.isEmpty()) {
            throw new ResourceNotFoundException(location);
        }
        return stream.get();
    }

    @Override
    public List<ResourceLocation> list(String namespace) {
        // 模组包内资源不在类加载器层做全量枚举；后续按模组清单索引后再补充。
        if (namespace == null || namespace.isBlank() || !namespaces.containsKey(namespace)) {
            return List.of();
        }
        return List.of();
    }

    private Optional<InputStream> resolve(ResourceLocation location) {
        if (location == null) {
            return Optional.empty();
        }
        ClassLoader loader = namespaces.get(location.namespace());
        if (loader == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(loader.getResourceAsStream(location.path()));
    }
}
