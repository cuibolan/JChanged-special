package com.changedspecial.platform;

/**
 * 平台后端聚合入口。
 *
 * <p>核心模块只依赖本接口及其子系统接口，不直接引用窗口库、图形 API 或音频 API。
 * 更换后端（无头、libGDX、LWJGL）时只需提供新的实现，核心与模组代码不用改动。
 */
public interface PlatformBackend extends AutoCloseable {

    /**
     * 后端名称，用于日志与诊断。
     *
     * @return 例如 {@code "headless"}、{@code "libgdx"}
     */
    String name();

    /**
     * 图形绘制子系统。
     *
     * @return 图形接口
     */
    Graphics graphics();

    /**
     * 输入子系统。
     *
     * @return 输入接口
     */
    Input input();

    /**
     * 窗口子系统。
     *
     * @return 窗口接口
     */
    Window window();

    /**
     * 音频子系统。
     *
     * @return 音频接口
     */
    Audio audio();

    /**
     * 存储路径子系统。
     *
     * @return 存储接口
     */
    Storage storage();

    /**
     * 目录选择子系统。
     *
     * @return 文件选择接口
     */
    FilePicker filePicker();

    /**
     * 释放后端持有的系统资源，幂等。
     */
    @Override
    void close();
}
