package com.changedspecial.core.testing;

import com.changedspecial.loader.spi.ModLoadException;
import com.changedspecial.loader.spi.ModSource;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Objects;

/**
 * 测试用模组来源：直接提供 {@code mod.json} 文本与类加载器，不碰文件系统。
 *
 * <p>这样可以在不构造真实 jar 的前提下，覆盖“解析元数据 → 实例化 → 生命周期”的完整流水线。
 */
public final class InMemoryModSource implements ModSource {

    private final String name;
    private final String metadataJson;
    private final ClassLoader loader;
    private boolean closed;

    /**
     * 使用当前测试类加载器。
     *
     * @param name         来源名
     * @param metadataJson {@code mod.json} 内容
     */
    public InMemoryModSource(String name, String metadataJson) {
        this(name, metadataJson, InMemoryModSource.class.getClassLoader());
    }

    /**
     * 指定类加载器。
     *
     * @param name         来源名
     * @param metadataJson {@code mod.json} 内容
     * @param loader       类加载器
     */
    public InMemoryModSource(String name, String metadataJson, ClassLoader loader) {
        this.name = Objects.requireNonNull(name, "name");
        this.metadataJson = Objects.requireNonNull(metadataJson, "metadataJson");
        this.loader = Objects.requireNonNull(loader, "loader");
    }

    @Override
    public String displayName() {
        return name;
    }

    @Override
    public InputStream openFile(String relativePath) throws IOException {
        if (!METADATA_FILE.equals(relativePath)) {
            throw new IOException("missing file in in-memory source: " + relativePath);
        }
        return new ByteArrayInputStream(metadataJson.getBytes(StandardCharsets.UTF_8));
    }

    @Override
    public ClassLoader classLoader() throws ModLoadException {
        return loader;
    }

    /**
     * 是否已被关闭。
     *
     * @return 已关闭返回 {@code true}
     */
    public boolean isClosed() {
        return closed;
    }

    @Override
    public void close() {
        closed = true;
    }
}
