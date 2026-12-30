package com.changedspecial.game;

import com.changedspecial.api.ModContainer;
import com.changedspecial.api.event.GameTickEvent;
import com.changedspecial.core.ChangedRuntime;
import com.changedspecial.core.internal.loading.DirectoryModLocator;
import com.changedspecial.core.internal.resource.ResourceImportException;
import com.changedspecial.core.internal.resource.ResourceImportResult;
import com.changedspecial.core.internal.resource.ResourceImporter;
import com.changedspecial.desktop.HeadlessBackend;
import com.changedspecial.desktop.gdx.GdxBackend;
import com.changedspecial.game.proto.PrototypeScene;
import com.changedspecial.loader.spi.ModLocator;
import com.changedspecial.platform.PlatformBackend;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.function.Consumer;

/**
 * 宿主入口：选择平台后端、加载模组、驱动帧循环、干净退出。
 *
 * <p>原型阶段跑一条占位场景链路：后端发现 → 模组加载 → 场景更新与绘制 → 卸载。
 *
 * <p>支持的参数：
 * <ul>
 *   <li>{@code --mods=<dir>}：从指定目录加载模组，跳过用户数据目录</li>
 *   <li>{@code --install-dir=<dir>}：从指定 Changed 安装目录导入授权资源；未提供时检查是否已导入</li>
 *   <li>{@code --force-import}：忽略已有导入，强制重新解包</li>
 *   <li>{@code --ticks=<n>}：无头后端运行多少帧后退出，默认 60</li>
 *   <li>{@code --backend=<headless|gdx>}：选择平台后端，默认 headless</li>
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

        PlatformBackend backend;
        try {
            backend = resolveBackend(options.backend, log);
        } catch (IllegalArgumentException e) {
            log.accept("invalid arguments: " + e.getMessage());
            log.accept(usage());
            return 2;
        }

        ChangedRuntime runtime = null;
        try {
            boolean imported = ensureResources(backend, options, log);
            ModLocator locator = resolveLocator(options, backend, log);
            runtime = new ChangedRuntime(backend, locator, log);
            ChangedRuntime held = runtime;
            List<ModContainer> mods = held.start();
            log.accept("discovered " + mods.size() + " mod(s)");

            PrototypeScene scene = new PrototypeScene(!imported);
            held.events().subscribe(GameTickEvent.class, event -> {
                scene.update(backend.input());
                scene.draw(backend.graphics());
            });

            if ("gdx".equals(options.backend)) {
                GdxBackend gdx = (GdxBackend) backend;
                gdx.attachFrameDriver(() -> held.tick(1.0 / 60.0));
                gdx.run();
            } else {
                for (int i = 0; i < options.ticks; i++) {
                    held.tick(1.0 / 60.0);
                }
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
                  --mods=<dir>       load mods from <dir> instead of the platform mod directory
                  --install-dir=<dir> import original assets from the Changed installation directory
                  --force-import      re-extract assets even when an import already exists
                  --ticks=<n>        run <n> frames before exiting (headless only, default %d)
                  --backend=<name>   select platform backend: headless | gdx (default headless)
                  --help             print this message
                """.formatted(DEFAULT_TICKS);
    }

    /**
     * 检查资源是否已导入；必要时按用户指定的安装目录尝试导入。
     *
     * <p>导入失败只记录清晰错误并回退到占位场景，不让进程崩溃。
     *
     * @param backend 平台后端
     * @param options 解析后的命令行选项
     * @param log     日志输出
     * @return 已存在可读取的导入资源返回 {@code true}，否则 {@code false}
     */
    private static boolean ensureResources(PlatformBackend backend, Options options, Consumer<String> log) {
        ResourceImporter importer = new ResourceImporter(backend.storage());
        boolean imported;
        if (options.installDirectory != null) {
            try {
                ResourceImportResult result = importer.importFrom(options.installDirectory, options.forceImport);
                if (result.skipped()) {
                    log.accept("resources already imported; " + result.entryCount()
                            + " entry(ies) kept as-is (pass --force-import to re-import)");
                } else {
                    log.accept("imported " + result.entryCount() + " resource(s) from "
                            + options.installDirectory);
                }
                imported = true;
            } catch (ResourceImportException e) {
                log.accept("resource import failed: " + e.getMessage());
                imported = importer.isImported();
            }
        } else {
            imported = importer.isImported();
        }
        if (!imported) {
            log.accept("no imported original resources found; placeholder scene is active. "
                    + "Pass --install-dir=<dir> to import from the Changed installation directory.");
        }
        return imported;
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

    private static PlatformBackend resolveBackend(String name, Consumer<String> log) {
        PlatformBackend backend = switch (name) {
            case "headless" -> new HeadlessBackend();
            case "gdx" -> new GdxBackend();
            default -> throw new IllegalArgumentException("unknown backend: " + name);
        };
        log.accept("platform backend: " + backend.name());
        return backend;
    }

    /** 解析后的命令行选项。 */
    static final class Options {

        private final Path modsDirectory;
        private final Path installDirectory;
        private final boolean forceImport;
        private final int ticks;
        private final boolean help;
        private final String backend;

        private Options(Path modsDirectory, Path installDirectory, boolean forceImport,
                        int ticks, boolean help, String backend) {
            this.modsDirectory = modsDirectory;
            this.installDirectory = installDirectory;
            this.forceImport = forceImport;
            this.ticks = ticks;
            this.help = help;
            this.backend = backend;
        }

        static Options parse(String[] args) {
            Path mods = null;
            Path install = null;
            boolean forceImport = false;
            int ticks = DEFAULT_TICKS;
            boolean help = false;
            String backend = "headless";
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
                    if (value.startsWith("--install-dir=")) {
                        install = Path.of(value.substring("--install-dir=".length()));
                        continue;
                    }
                    if ("--force-import".equals(value)) {
                        forceImport = true;
                        continue;
                    }
                    if (value.startsWith("--ticks=")) {
                        ticks = parseTicks(value.substring("--ticks=".length()));
                        continue;
                    }
                    if (value.startsWith("--backend=")) {
                        backend = parseBackend(value.substring("--backend=".length()));
                        continue;
                    }
                    throw new IllegalArgumentException("unknown argument: " + value);
                }
            }
            if (ticks < 0) {
                throw new IllegalArgumentException("--ticks must not be negative");
            }
            return new Options(mods, install, forceImport, ticks, help, backend);
        }

        private static int parseTicks(String raw) {
            try {
                return Integer.parseInt(raw.trim());
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException("--ticks expects an integer, got '" + raw + "'");
            }
        }

        private static String parseBackend(String raw) {
            String value = raw.trim();
            if ("headless".equals(value) || "gdx".equals(value)) {
                return value;
            }
            throw new IllegalArgumentException("--backend expects headless or gdx, got '" + raw + "'");
        }
    }
}
