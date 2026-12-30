package com.changedspecial.desktop;

import com.changedspecial.platform.Storage;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Objects;

/**
 * 按三端规范解析用户数据目录。
 *
 * <p>根目录规则：
 * <ul>
 *   <li>Windows：{@code %APPDATA%\ChangedJava}，缺失时退回 {@code ~\AppData\Roaming\ChangedJava}</li>
 *   <li>macOS：{@code ~/Library/Application Support/ChangedJava}</li>
 *   <li>其它（Linux 等）：{@code ~/.local/share/ChangedJava}，遵循 XDG，可用 {@code XDG_DATA_HOME} 覆盖</li>
 * </ul>
 *
 * <p>构造时可显式传入操作系统名与用户主目录，便于在三端规则之间做单元测试。
 */
public final class DesktopStorage implements Storage {

    private static final String APP_DIR = "ChangedJava";

    private final Path root;

    /**
     * 使用当前运行环境推断目录。
     */
    public DesktopStorage() {
        this(System.getProperty("os.name", ""), Path.of(System.getProperty("user.home", ".")),
                System.getenv("APPDATA"), System.getenv("XDG_DATA_HOME"));
    }

    /**
     * 使用显式参数构造，供测试覆盖三端规则。
     *
     * @param osName      操作系统名（{@link System#getProperty(String)} 的 {@code os.name}）
     * @param userHome    用户主目录
     * @param appDataDir  Windows 的 {@code APPDATA}，可为 {@code null}
     * @param xdgDataHome Linux 的 {@code XDG_DATA_HOME}，可为 {@code null}
     */
    public DesktopStorage(String osName, Path userHome, String appDataDir, String xdgDataHome) {
        Objects.requireNonNull(osName, "osName");
        Objects.requireNonNull(userHome, "userHome");
        this.root = resolveRoot(osName, userHome, appDataDir, xdgDataHome);
    }

    private static Path resolveRoot(String osName, Path userHome, String appDataDir, String xdgDataHome) {
        String os = osName.toLowerCase(Locale.ROOT);
        if (os.contains("win")) {
            Path base = (appDataDir == null || appDataDir.isBlank())
                    ? userHome.resolve("AppData").resolve("Roaming")
                    : Path.of(appDataDir);
            return base.resolve(APP_DIR);
        }
        if (os.contains("mac")) {
            return userHome.resolve("Library").resolve("Application Support").resolve(APP_DIR);
        }
        Path base = (xdgDataHome == null || xdgDataHome.isBlank())
                ? userHome.resolve(".local").resolve("share")
                : Path.of(xdgDataHome);
        return base.resolve(APP_DIR);
    }

    /**
     * 平台数据根目录。
     *
     * @return 根目录
     */
    public Path root() {
        return root;
    }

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
    public void ensureDirectories() throws IOException {
        Files.createDirectories(saveDirectory());
        Files.createDirectories(configDirectory());
        Files.createDirectories(modDirectory());
        Files.createDirectories(assetDirectory());
    }
}
