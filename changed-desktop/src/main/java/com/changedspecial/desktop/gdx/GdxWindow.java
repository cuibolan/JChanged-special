package com.changedspecial.desktop.gdx;

import com.badlogic.gdx.Gdx;
import com.changedspecial.platform.Window;

/**
 * libGDX 窗口实现：标题、尺寸与打开状态委托给 LWJGL3 窗口。
 *
 * <p>标题在创建时写入配置；运行时 {@link #setTitle(String)} 仅记录值，
 * 原型阶段不回写 GLFW 窗口标题。关闭请求通过 {@code Gdx.app.exit()} 发出。
 */
final class GdxWindow implements Window {

    private String title;
    private final int width;
    private final int height;
    private boolean open = true;

    /**
     * 构造窗口句柄。
     *
     * @param title  初始标题
     * @param width  逻辑宽度
     * @param height 逻辑高度
     */
    GdxWindow(String title, int width, int height) {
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
        if (Gdx.app != null) {
            Gdx.app.exit();
        }
    }
}
