package com.changedspecial.core.internal.loading;

import com.changedspecial.loader.spi.ModLoadException;
import com.changedspecial.loader.spi.ModSource;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DirectoryModLocatorTest {

    @Test
    @DisplayName("识别含 mod.json 的目录与 .jar 文件，忽略其它条目")
    void findsModDirectoriesAndJars(@TempDir Path tempDir) throws IOException, ModLoadException {
        Path modDir = Files.createDirectory(tempDir.resolve("mod-a"));
        Files.writeString(modDir.resolve("mod.json"), "{\"id\":\"mod-a\"}");

        Files.createFile(tempDir.resolve("mod-b.jar"));
        Files.writeString(tempDir.resolve("notes.txt"), "ignore me");
        Files.createDirectory(tempDir.resolve("empty-dir"));

        List<ModSource> sources = new DirectoryModLocator(tempDir).locate();

        assertEquals(2, sources.size());
        assertInstanceOf(DirectoryModSource.class, sources.get(0));
        assertEquals("mod-a", sources.get(0).displayName());
        assertInstanceOf(JarModSource.class, sources.get(1));
        assertEquals("mod-b.jar", sources.get(1).displayName());
    }

    @Test
    @DisplayName("目录不存在时返回空列表而不是报错")
    void missingDirectoryYieldsEmptyList() throws ModLoadException {
        assertTrue(new DirectoryModLocator(Path.of("build", "no-such-mods")).locate().isEmpty());
    }

    @Test
    @DisplayName("目录来源拒绝越出根目录的路径")
    void directorySourceRejectsPathTraversal(@TempDir Path tempDir) throws IOException {
        Path modDir = Files.createDirectory(tempDir.resolve("mod-a"));
        Files.writeString(modDir.resolve("mod.json"), "{}");
        Files.writeString(tempDir.resolve("secret.txt"), "secret");

        DirectoryModSource source = new DirectoryModSource(modDir);
        assertTrue(assertThrowsIo(source, "../secret.txt"));
        assertTrue(assertThrowsIo(source, "missing.json"));
    }

    private static boolean assertThrowsIo(DirectoryModSource source, String path) {
        try {
            source.openFile(path).close();
            return false;
        } catch (IOException expected) {
            return true;
        }
    }
}
