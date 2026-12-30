package com.changedspecial.desktop;

import com.changedspecial.platform.Audio;
import com.changedspecial.platform.FilePicker;
import com.changedspecial.platform.Graphics;
import com.changedspecial.platform.Input;
import com.changedspecial.platform.PlatformBackend;
import com.changedspecial.platform.Storage;
import com.changedspecial.platform.Window;

/**
 * 无头桌面后端：不创建窗口、不占用音频设备。
 *
 * <p>它让运行时在 CI 与无显示环境下也能完整启动、跑帧、加载模组。
 * libGDX（LWJGL3）后端在同一模块内以同样接口实现。
 */
public final class HeadlessBackend implements PlatformBackend {

    /** 逻辑分辨率宽度。 */
    public static final int LOGICAL_WIDTH = 640;

    /** 逻辑分辨率高度。 */
    public static final int LOGICAL_HEIGHT = 480;

    private final HeadlessGraphics graphics;
    private final HeadlessInput input;
    private final HeadlessAudio audio;
    private final HeadlessWindow window;
    private final Storage storage;
    private final FilePicker filePicker;
    private boolean closed;

    /**
     * 使用默认逻辑分辨率与当前平台的用户目录构造后端。
     */
    public HeadlessBackend() {
        this(LOGICAL_WIDTH, LOGICAL_HEIGHT, new DesktopStorage());
    }

    /**
     * 显式指定分辨率与存储。
     *
     * @param width   逻辑宽度
     * @param height  逻辑高度
     * @param storage 存储实现
     */
    public HeadlessBackend(int width, int height, Storage storage) {
        this.graphics = new HeadlessGraphics(width, height);
        this.input = new HeadlessInput();
        this.audio = new HeadlessAudio();
        this.window = new HeadlessWindow("Changed Special prototype", width, height);
        this.storage = storage;
        this.filePicker = new HeadlessFilePicker();
    }

    @Override
    public String name() {
        return "headless";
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
     * 无头图形后端实例，便于测试断言帧数。
     *
     * @return 具体类型的图形后端
     */
    public HeadlessGraphics headlessGraphics() {
        return graphics;
    }

    /**
     * 无头输入后端实例，便于测试注入按键。
     *
     * @return 具体类型的输入后端
     */
    public HeadlessInput headlessInput() {
        return input;
    }

    /**
     * 无头音频后端实例。
     *
     * @return 具体类型的音频后端
     */
    public HeadlessAudio headlessAudio() {
        return audio;
    }

    @Override
    public void close() {
        closed = true;
    }

    /**
     * 后端是否已关闭。
     *
     * @return 已关闭返回 {@code true}
     */
    public boolean isClosed() {
        return closed;
    }
}
