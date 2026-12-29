package com.changedspecial.core.internal.loading;

import com.changedspecial.loader.spi.ModLoadException;
import com.changedspecial.loader.spi.ModSource;

import java.io.IOException;
import java.io.InputStream;
import java.net.MalformedURLException;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Path;
import java.util.Objects;

/**
 * 以 jar 包形式存在的模组来源。
 *
 * <p>包内文件通过为 jar 单独建立的 {@link URLClassLoader} 读取，因此 {@code mod.json}、
 * 类文件与资源可以走同一条路径解析，不需要手动解析 zip 条目。
 *
 * <p>核心内部实现，不属于模组 API。
 */
public final class JarModSource implements ModSource {

    private final Path jar;
    private URLClassLoader classLoader;

    /**
     * 构造 jar 来源。
     *
     * @param jar jar 文件路径
     */
    public JarModSource(Path jar) {
        Objects.requireNonNull(jar, "jar");
        this.jar = jar.toAbsolutePath().normalize();
    }

    @Override
    public String displayName() {
        return jar.getFileName() == null ? jar.toString() : jar.getFileName().toString();
    }

    @Override
    public InputStream openFile(String relativePath) throws IOException {
        ClassLoader loader;
        try {
            loader = classLoader();
        } catch (ModLoadException e) {
            throw new IOException("cannot open class loader for " + displayName(), e);
        }
        InputStream stream = loader.getResourceAsStream(relativePath);
        if (stream == null) {
            throw new IOException("missing entry in mod jar " + displayName() + ": " + relativePath);
        }
        return stream;
    }

    @Override
    public synchronized ClassLoader classLoader() throws ModLoadException {
        if (classLoader == null) {
            try {
                classLoader = new URLClassLoader(new URL[]{jar.toUri().toURL()}, parentLoader());
            } catch (MalformedURLException e) {
                throw new ModLoadException(null, "cannot build class loader for " + displayName(), e);
            }
        }
        return classLoader;
    }

    private static ClassLoader parentLoader() {
        ClassLoader loader = ModSource.class.getClassLoader();
        return loader == null ? ClassLoader.getSystemClassLoader() : loader;
    }

    /**
     * jar 文件路径。
     *
     * @return 绝对规范化路径
     */
    public Path jar() {
        return jar;
    }

    @Override
    public synchronized void close() {
        if (classLoader != null) {
            try {
                classLoader.close();
            } catch (IOException ignored) {
                // 关闭失败不影响后续加载。
            }
            classLoader = null;
        }
    }
}
