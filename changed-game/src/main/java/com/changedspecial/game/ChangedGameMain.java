package com.changedspecial.game;

import com.changedspecial.api.ModContainer;
import com.changedspecial.core.ChangedRuntime;
import com.changedspecial.core.internal.loading.DirectoryModLocator;
import com.changedspecial.loader.spi.ModLocator;
import com.changedspecial.platform.PlatformBackend;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.ServiceLoader;
import java.util.function.Consumer;

/**
 * 宿主入口：发现平台后端、加载模组、跑固定帧数后干净退出。
 *
 * <p>原型阶段不做窗口交互与真实游戏内容，这个入口只验证整条链路可用：
 * 后端发现 → 模组加载 → 帧循环 → 卸载。
 *
 * <p>支持的参数：
 * <ul>
 *   <li>{@code --mods=<dir>}：从指定目录加载模组，跳过用户数据目录</li>
 *   <li>{@code --ticks=<n>}：运行多少帧后退出，默认 60</li>
 *   <li>{@code --help}：打印用法</li>
 * </ul>
 */
public final class ChangedGameMain {

    /** 默认运行帧数。 */
    public static final int DEFAULT_TICKS = 60;

    private ChangedGameMain() {
    }

    /**
     * 进程入口。
     *
     * @param args 命令行参数
     */
    public static void main(String[] args) {
        int exitCode = run(args, System.out::println);
        if (exitCode != 0) {
            System.exit(exitCode);
        }
    }

    /**
     * 执行一次完整的启动—运行—关闭流程，便于测试直接调用。
     *
     * @param args 命令行参数
     * @param log  日志输出目标
     * @return 进程退出码：0 成功，1 运行失败，2 参数错误
     */
    public static int run(String[] args, Consumer<String> log) {
        Options options;
        try {
            options = Options.parse(args);
        } catch (IllegalArgumentException e) {
            log.accept("invalid arguments: " + e.getMessage());
            log.accept(usage());
            return 2;
        }
        if (options.help) {
            log.accept(usage());
            return 0;
        }

        PlatformBackend backend = discoverBackend(log);
        if (backend == null) {
            log.accept("no PlatformBackend implementation found on the classpath");
            return 1;
        }

        ChangedRuntime runtime = null;
        try {
            ModLocator locator = resolveLocator(options, backend, log);
            runtime = new ChangedRuntime(backend, locator, log);
            List<ModContainer> mods = runtime.start();
            log.accept("discovered " + mods.size() + " mod(s)");

            for (int i = 0; i < options.ticks; i++) {
                runtime.tick(1.0 / 60.0);
            }
            return 0;
        } catch (RuntimeException e) {
            log.accept("runtime failed: " + e);
            return 1;
        } finally {
            if (runtime != null) {
                runtime.shutdown();
            } else {
                backend.close();
            }
        }
    }

    /**
     * 用法说明。
     *
     * @return 多行用法文本
     */
    public static String usage() {
        return """
                changed-game (prototype host)
                  --mods=<dir>   load mods from <dir> instead of the platform mod directory
                  --ticks=<n>    run <n> frames before exiting (default %d)
                  --help         print this message
                """.formatted(DEFAULT_TICKS);
    }

    private static ModLocator resolveLocator(Options options, PlatformBackend backend, Consumer<String> log) {
        if (options.modsDirectory != null) {
            log.accept("using mod directory " + options.modsDirectory);
            return new DirectoryModLocator(options.modsDirectory);
        }
        try {
            backend.storage().ensureDirectories();
        } catch (IOException e) {
            log.accept("cannot create user data directories: " + e.getMessage());
        }
        Path mods = backend.storage().modDirectory();
        log.accept("using platform mod directory " + mods);
        return new DirectoryModLocator(mods);
    }

    private static PlatformBackend discoverBackend(Consumer<String> log) {
        for (PlatformBackend backend : ServiceLoader.load(PlatformBackend.class,
                ChangedGameMain.class.getClassLoader())) {
            log.accept("platform backend: " + backend.name());
            return backend;
        }
        return null;
    }

    /** 解析后的命令行选项。 */
    static final class Options {

        private final Path modsDirectory;
        private final int ticks;
        private final boolean help;

        private Options(Path modsDirectory, int ticks, boolean help) {
            this.modsDirectory = modsDirectory;
            this.ticks = ticks;
            this.help = help;
        }

        static Options parse(String[] args) {
            Path mods = null;
            int ticks = DEFAULT_TICKS;
            boolean help = false;
            if (args != null) {
                for (String arg : args) {
                    String value = arg == null ? "" : arg.trim();
                    if (value.isEmpty()) {
                        continue;
                    }
                    if ("--help".equals(value) || "-h".equals(value)) {
                        help = true;
                        continue;
                    }
                    if (value.startsWith("--mods=")) {
                        mods = Path.of(value.substring("--mods=".length()));
                        continue;
                    }
                    if (value.startsWith("--ticks=")) {
                        ticks = parseTicks(value.substring("--ticks=".length()));
                        continue;
                    }
                    throw new IllegalArgumentException("unknown argument: " + value);
                }
            }
            if (ticks < 0) {
                throw new IllegalArgumentException("--ticks must not be negative");
            }
            return new Options(mods, ticks, help);
        }

        private static int parseTicks(String raw) {
            try {
                return Integer.parseInt(raw.trim());
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException("--ticks expects an integer, got '" + raw + "'");
            }
        }
    }
}
