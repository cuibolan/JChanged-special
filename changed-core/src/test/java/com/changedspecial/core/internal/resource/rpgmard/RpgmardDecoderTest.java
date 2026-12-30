package com.changedspecial.core.internal.resource.rpgmard;

import com.changedspecial.core.internal.resource.ResourceImportException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RpgmardDecoderTest {

    @Test
    @DisplayName("识别 RGSSAD 魔数，拒绝 ZIP 与空头部")
    void detectsMagicHeader() {
        assertTrue(RpgmardDecoder.looksLikeRgssArchive(new byte[]{'R', 'G', 'S', 'S', 'A', 'D', 1}));
        assertFalse(RpgmardDecoder.looksLikeRgssArchive(new byte[]{'P', 'K', 3, 4}));
        assertFalse(RpgmardDecoder.looksLikeRgssArchive(new byte[0]));
        assertFalse(RpgmardDecoder.looksLikeRgssArchive(null));
    }

    @Test
    @DisplayName("原生库缺失时判为不可用，解码抛出清晰错误，不崩溃")
    void unavailableWithoutLibrary() {
        // 显式指向一个不存在的原生库；非 Windows 平台也直接判不可用。
        RpgmardDecoder decoder = new RpgmardDecoder(Path.of("tools", "rpgmard", "does-not-exist.dll"));
        assertFalse(decoder.isAvailable());

        ResourceImportException e = assertThrows(ResourceImportException.class,
                () -> decoder.decode(new byte[]{1, 2, 3}));
        assertTrue(e.getMessage().toLowerCase(Locale.ROOT).contains("rpgmard"));
    }

    @Test
    @DisplayName("非 Windows 平台不加载原生库")
    void doesNotLoadOnNonWindows() {
        if (RpgmardDecoder.isWindows()) {
            return;
        }
        RpgmardDecoder decoder = new RpgmardDecoder(Path.of("any.dll"));
        assertFalse(decoder.isAvailable());
    }
}
