package com.changedspecial.core.internal.loading;

import com.changedspecial.loader.spi.ModLoadException;
import com.changedspecial.loader.spi.ModSource;

import java.io.IOException;
import java.io.InputStream;
import java.net.MalformedURLException;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;

/**
 * 以“解包目录”形式存在的模组来源。
 *
 * <p>目录根下必须有 {@code mod.json}；类文件可以放在根下，也可以放在 {@code classes/} 子目录里。
 * 资源读取只允许落在目录内部，任何试图越出目录的相对路径都会被拒绝。
 *
 * <p>核心内部实现，不属于模组 API。
 */
public final class DirectoryModSource implements ModSource {

    private final Path root;
    private URLClassLoader classLoader;

    /**
     * 构造目录来源。
     *
     * @param root 模组目录根，必须存在且为目录
     */
    public DirectoryModSource(Path root) {
        Objects.requireNonNull(root, "root");
        this.root = root.toAbsolutePath().normalize();
    }

    @Override
    public String displayName() {
        return root.getFileName() == null ? root.toString() : root.getFileName().toString();
    }

    @Override
    public InputStream openFile(String relativePath) throws IOException {
        Path resolved = root.resolve(relativePath).normalize();
        if (!resolved.startsWith(root)) {
            throw new IOException("path escapes mod directory: " + relativePath);
        }
        if (!Files.isRegularFile(resolved)) {
            throw new IOException("missing file in mod directory: " + relativePath);
        }
        return Files.newInputStream(resolved);
    }

    @Override
    public synchronized ClassLoader classLoader() throws ModLoadException {
        if (classLoader == null) {
            try {
                Path classes = root.resolve("classes");
                URL url = (Files.isDirectory(classes) ? classes : root).toUri().toURL();
                classLoader = new URLClassLoader(new URL[]{url}, parentLoader());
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
     * 模组目录根。
     *
     * @return 绝对规范化路径
     */
    public Path root() {
        return root;
    }

    @Override
    public synchronized void close() {
        if (classLoader != null) {
            try {
                classLoader.close();
            } catch (IOException ignored) {
                // 关闭失败不影响后续加载：句柄由 JVM 在退出时回收。
            }
            classLoader = null;
        }
    }
}
