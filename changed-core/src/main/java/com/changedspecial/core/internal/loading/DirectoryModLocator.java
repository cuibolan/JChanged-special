package com.changedspecial.core.internal.loading;

import com.changedspecial.loader.spi.ModLoadException;
import com.changedspecial.loader.spi.ModLocator;
import com.changedspecial.loader.spi.ModSource;

import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * 扫描一个 mods 目录，产出候选来源。
 *
 * <p>识别规则：
 * <ul>
 *   <li>子目录且包含 {@code mod.json} → {@link DirectoryModSource}</li>
 *   <li>后缀为 {@code .jar} 的普通文件 → {@link JarModSource}</li>
 *   <li>其余条目忽略，不报错</li>
 * </ul>
 *
 * <p>目录不存在视为“没有模组”，不抛异常；按文件名排序保证加载顺序可复现。
 *
 * <p>核心内部实现，不属于模组 API。
 */
public final class DirectoryModLocator implements ModLocator {

    private final Path directory;

    /**
     * 构造扫描器。
     *
     * @param directory 模组目录
     */
    public DirectoryModLocator(Path directory) {
        Objects.requireNonNull(directory, "directory");
        this.directory = directory.toAbsolutePath().normalize();
    }

    @Override
    public List<ModSource> locate() throws ModLoadException {
        if (!Files.isDirectory(directory)) {
            return List.of();
        }
        List<Path> children = new ArrayList<>();
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(directory)) {
            stream.forEach(children::add);
        } catch (IOException e) {
            throw new ModLoadException(null, "cannot list mod directory " + directory, e);
        }
        children.sort(Comparator.comparing(path -> path.getFileName().toString()));

        List<ModSource> sources = new ArrayList<>();
        for (Path child : children) {
            if (Files.isDirectory(child)) {
                if (Files.isRegularFile(child.resolve("mod.json"))) {
                    sources.add(new DirectoryModSource(child));
                }
                continue;
            }
            if (Files.isRegularFile(child)
                    && child.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".jar")) {
                sources.add(new JarModSource(child));
            }
        }
        return List.copyOf(sources);
    }

    /**
     * 被扫描的目录。
     *
     * @return 绝对规范化路径
     */
    public Path directory() {
        return directory;
    }
}
