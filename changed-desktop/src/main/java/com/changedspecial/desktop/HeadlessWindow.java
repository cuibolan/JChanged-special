package com.changedspecial.desktop;

import com.changedspecial.platform.Window;

/**
 * 无头窗口实现：不创建真实窗口，只记录标题、尺寸与打开状态，供 CI 与测试使用。
 */
final class HeadlessWindow implements Window {

    private String title;
    private final int width;
    private final int height;
    private boolean open = true;

    /**
     * 构造无头窗口。
     *
     * @param title  初始标题
     * @param width  逻辑宽度
     * @param height 逻辑高度
     */
    HeadlessWindow(String title, int width, int height) {
        this.title = title;
        this.width = width;
        this.height = height;
    }

    @Override
    public String title() {
        return title;
    }

    @Override
    public int width() {
        return width;
    }

    @Override
    public int height() {
        return height;
    }

    @Override
    public boolean isOpen() {
        return open;
    }

    @Override
    public void setTitle(String title) {
        this.title = title == null ? "" : title;
    }

    @Override
    public void close() {
        open = false;
    }
}
