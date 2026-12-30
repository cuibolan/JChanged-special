package com.changedspecial.desktop;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DesktopStorageTest {

    private static final Path HOME = Path.of("C:/Users/tester");

    @Test
    @DisplayName("Windows 走 %APPDATA%\\ChangedJava")
    void windowsUsesAppData() {
        DesktopStorage storage = new DesktopStorage("Windows 11", HOME, "C:/Users/tester/AppData/Roaming", null);

        assertEquals(Path.of("C:/Users/tester/AppData/Roaming/ChangedJava"), storage.root());
        assertEquals(Path.of("C:/Users/tester/AppData/Roaming/ChangedJava/saves"), storage.saveDirectory());
        assertEquals(Path.of("C:/Users/tester/AppData/Roaming/ChangedJava/config"), storage.configDirectory());
        assertEquals(Path.of("C:/Users/tester/AppData/Roaming/ChangedJava/mods"), storage.modDirectory());
        assertEquals(Path.of("C:/Users/tester/AppData/Roaming/ChangedJava/assets"), storage.assetDirectory());
    }

    @Test
    @DisplayName("APPDATA 缺失时按用户目录回退")
    void windowsFallsBackWithoutAppData() {
        DesktopStorage storage = new DesktopStorage("Windows 10", HOME, null, null);

        assertEquals(Path.of("C:/Users/tester/AppData/Roaming/ChangedJava"), storage.root());
    }

    @Test
    @DisplayName("macOS 走 Library/Application Support")
    void macUsesApplicationSupport() {
        DesktopStorage storage = new DesktopStorage("Mac OS X", HOME, null, null);

        assertEquals(Path.of("C:/Users/tester/Library/Application Support/ChangedJava"), storage.root());
    }

    @Test
    @DisplayName("Linux 优先 XDG_DATA_HOME，否则 ~/.local/share")
    void linuxRespectsXdg() {
        DesktopStorage xdg = new DesktopStorage("Linux", HOME, null, "/home/tester/.xdg");
        assertEquals(Path.of("/home/tester/.xdg/ChangedJava"), xdg.root());

        DesktopStorage fallback = new DesktopStorage("Linux", HOME, null, null);
        assertEquals(Path.of("C:/Users/tester/.local/share/ChangedJava"), fallback.root());
    }
}
