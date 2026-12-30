package com.changedspecial.core.internal.resource;

import com.changedspecial.api.ResourceLocation;
import com.changedspecial.api.ResourceManager;
import com.changedspecial.api.ResourceNotFoundException;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;

/**
 * 以 {@code Storage} 资源索引目录为后端的只读资源管理器。
 *
 * <p>导入器把授权素材写入用户数据目录后，本类按 {@code namespace:path} 提供只读访问；
 * 目录缺失、尚未导入时所有查询都返回空，不会抛异常。返回的流由调用方关闭，
 * 本类不向模组暴露磁盘路径。
 *
 * <p>核心内部实现，不属于模组 API。
 */
public final class StorageResourceManager implements ResourceManager {

    private final Path root;

    /**
     * 指定索引目录构造管理器。
     *
     * @param root 资源目录（通常来自 {@code Storage.assetDirectory()}）
     */
    public StorageResourceManager(Path root) {
        this.root = Objects.requireNonNull(root, "root");
    }

    @Override
    public boolean exists(ResourceLocation location) {
        if (location == null) {
            return false;
        }
        Path resolved = resolve(location);
        return resolved != null && Files.isRegularFile(resolved);
    }

    @Override
    public InputStream open(ResourceLocation location) throws IOException {
        Path resolved = resolve(location);
        if (resolved == null || !Files.isRegularFile(resolved)) {
            throw new ResourceNotFoundException(location);
        }
        return Files.newInputStream(resolved);
    }

    @Override
    public List<ResourceLocation> list(String namespace) {
        if (namespace == null || namespace.isBlank() || namespace.contains("/")
                || namespace.contains("..")) {
            return List.of();
        }
        Path namespaceDir = root.resolve(namespace);
        if (!Files.isDirectory(namespaceDir)) {
            return List.of();
        }
        List<ResourceLocation> result = new ArrayList<>();
        try (Stream<Path> walk = Files.walk(namespaceDir)) {
            walk.filter(Files::isRegularFile)
                    .sorted(Comparator.comparing(Path::toString))
                    .forEach(file -> {
                        String relative = namespaceDir.relativize(file).toString().replace('\\', '/');
                        result.add(new ResourceLocation(namespace, relative));
                    });
        } catch (IOException e) {
            return List.of();
        }
        return List.copyOf(result);
    }

    /**
     * 把定位符解析为根目录下的安全路径；越界或不可解析时返回 {@code null}。
     *
     * @param location 资源定位符
     * @return 根目录内的文件路径，不可信时返回 {@code null}
     */
    private Path resolve(ResourceLocation location) {
        if (location == null) {
            return null;
        }
        Path namespaceDir = root.resolve(location.namespace());
        Path resolved = namespaceDir.resolve(location.path()).normalize();
        try {
            Path normalizedRoot = root.toAbsolutePath().normalize();
            if (!resolved.startsWith(normalizedRoot)) {
                return null;
            }
        } catch (SecurityException e) {
            return null;
        }
        return resolved;
    }
}
