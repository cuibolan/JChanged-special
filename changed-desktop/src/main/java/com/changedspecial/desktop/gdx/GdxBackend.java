package com.changedspecial.desktop.gdx;

import com.badlogic.gdx.ApplicationListener;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import com.changedspecial.desktop.DesktopStorage;
import com.changedspecial.desktop.SwingDirectoryPicker;
import com.changedspecial.platform.Audio;
import com.changedspecial.platform.FilePicker;
import com.changedspecial.platform.Graphics;
import com.changedspecial.platform.Input;
import com.changedspecial.platform.PlatformBackend;
import com.changedspecial.platform.Storage;
import com.changedspecial.platform.Window;

/**
 * libGDX（LWJGL3）桌面后端，实现平台 SPI。
 *
 * <p>与无头后端共享同一套平台契约：核心与模组代码不引用本类。
 * libGDX 拥有自己的渲染循环，宿主把每帧驱动回调通过
 * {@link #attachFrameDriver(Runnable)} 注入，由 {@link ApplicationListener} 在
 * {@code render()} 中调用。三端（Windows/Linux/macOS）由 LWJGL3 原生库按平台选择。
 */
public final class GdxBackend implements PlatformBackend {

    /** 逻辑画面宽度。 */
    public static final int LOGICAL_WIDTH = 640;

    /** 逻辑画面高度。 */
    public static final int LOGICAL_HEIGHT = 480;

    private final GdxGraphics graphics;
    private final GdxInput input;
    private final GdxAudio audio;
    private final GdxWindow window;
    private final Storage storage;
    private final FilePicker filePicker;

    private Runnable frameDriver;
    private boolean closed;

    /**
     * 使用当前平台用户目录构造后端。
     */
    public GdxBackend() {
        this(new DesktopStorage());
    }

    /**
     * 显式注入存储实现，便于测试与定制目录。
     *
     * @param storage 存储路径实现
     */
    public GdxBackend(Storage storage) {
        this.graphics = new GdxGraphics(LOGICAL_WIDTH, LOGICAL_HEIGHT);
        this.input = new GdxInput();
        this.audio = new GdxAudio();
        this.window = new GdxWindow("Changed Special prototype", LOGICAL_WIDTH, LOGICAL_HEIGHT);
        this.storage = storage;
        this.filePicker = new SwingDirectoryPicker();
    }

    /**
     * 注入每帧驱动回调，由 libGDX 渲染循环调用。
     *
     * @param driver 每帧执行的回调；通常为运行时 {@code tick}
     */
    public void attachFrameDriver(Runnable driver) {
        this.frameDriver = driver;
    }

    /**
     * 创建窗口并进入 libGDX 渲染循环，直到窗口关闭。
     */
    public void run() {
        Lwjgl3ApplicationConfiguration config = new Lwjgl3ApplicationConfiguration();
        config.setTitle(window.title());
        config.setWindowedMode(LOGICAL_WIDTH, LOGICAL_HEIGHT);
        config.setResizable(false);
        new Lwjgl3Application(new GdxAppListener(this), config);
    }

    @Override
    public String name() {
        return "libgdx";
    }

    @Override
    public Graphics graphics() {
        return graphics;
    }

    @Override
    public Input input() {
        return input;
    }

    @Override
    public Window window() {
        return window;
    }

    @Override
    public Audio audio() {
        return audio;
    }

    @Override
    public Storage storage() {
        return storage;
    }

    @Override
    public FilePicker filePicker() {
        return filePicker;
    }

    /**
     * 后端是否已关闭。
     *
     * @return 已关闭返回 {@code true}
     */
    public boolean isClosed() {
        return closed;
    }

    @Override
    public void close() {
        closed = true;
    }

    /** 由应用监听器读取帧驱动回调。 */
    Runnable frameDriver() {
        return frameDriver;
    }

    /** 由应用监听器读取图形上下文。 */
    GdxGraphics graphicsInternal() {
        return graphics;
    }

    /** 由应用监听器读取输入处理器。 */
    GdxInput inputInternal() {
        return input;
    }

    /** libGDX 应用生命周期桥接：把创建/渲染/销毁事件转给后端组件。 */
    static final class GdxAppListener implements ApplicationListener {

        private final GdxBackend backend;

        GdxAppListener(GdxBackend backend) {
            this.backend = backend;
        }

        @Override
        public void create() {
            backend.graphicsInternal().create();
            com.badlogic.gdx.Gdx.input.setInputProcessor(backend.inputInternal());
        }

        @Override
        public void render() {
            Runnable driver = backend.frameDriver();
            if (driver != null) {
                driver.run();
            }
        }

        @Override
        public void resize(int width, int height) {
            // 原型阶段固定逻辑分辨率，不随窗口尺寸重排。
        }

        @Override
        public void pause() {
            // 原型阶段不处理暂停状态。
        }

        @Override
        public void resume() {
            // 原型阶段不处理恢复状态。
        }

        @Override
        public void dispose() {
            backend.graphicsInternal().dispose();
            backend.window().close();
            backend.close();
        }
    }
}
