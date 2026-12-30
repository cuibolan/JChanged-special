package com.changedspecial.desktop;

import com.changedspecial.platform.Storage;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HeadlessBackendTest {

    @Test
    @DisplayName("无头后端窗口 SPI 返回标题、尺寸与打开状态，close 幂等")
    void windowExposesTitleSizeAndState() {
        HeadlessBackend backend = new HeadlessBackend(640, 480, new TempStorage());

        assertEquals(640, backend.window().width());
        assertEquals(480, backend.window().height());
        assertTrue(backend.window().isOpen());
        assertEquals("Changed Special prototype", backend.window().title());

        backend.window().setTitle("demo");
        assertEquals("demo", backend.window().title());

        backend.window().close();
        assertFalse(backend.window().isOpen());
        backend.window().close();
        assertFalse(backend.window().isOpen());
    }

    /** 不落盘的存储实现。 */
    private static final class TempStorage implements Storage {

        private final Path root = Path.of("build", "backend-test");

        @Override
        public Path saveDirectory() {
            return root.resolve("saves");
        }

        @Override
        public Path configDirectory() {
            return root.resolve("config");
        }

        @Override
        public Path modDirectory() {
            return root.resolve("mods");
        }

        @Override
        public Path assetDirectory() {
            return root.resolve("assets");
        }

        @Override
        public void ensureDirectories() {
            // 测试不创建真实目录。
        }
    }
}
