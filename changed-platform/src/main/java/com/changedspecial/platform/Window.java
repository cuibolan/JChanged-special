package com.changedspecial.platform;

/**
 * 窗口子系统抽象。
 *
 * <p>核心与模组代码只通过本接口操作窗口，不引用任何窗口库；后端负责创建、标题、
 * 尺寸与关闭。无头后端提供空实现，不创建真实窗口。
 */
public interface Window {

    /**
     * 窗口标题。
     *
     * @return 当前标题
     */
    String title();

    /**
     * 逻辑画面宽度。
     *
     * @return 宽度（逻辑像素）
     */
    int width();

    /**
     * 逻辑画面高度。
     *
     * @return 高度（逻辑像素）
     */
    int height();

    /**
     * 窗口是否处于打开状态。
     *
     * @return 打开返回 {@code true}
     */
    boolean isOpen();

    /**
     * 修改窗口标题。
     *
     * @param title 新标题，不能为 {@code null}
     */
    void setTitle(String title);

    /**
     * 请求关闭窗口，幂等。
     */
    void close();
}
