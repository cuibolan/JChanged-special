package com.changedspecial.desktop;

import com.changedspecial.platform.Graphics;

/**
 * 无头图形后端：统计绘制调用次数，不产生画面。
 *
 * <p>用于验证游戏循环确实在绘制，而不必启动窗口或 GPU。
 */
public final class HeadlessGraphics implements Graphics {

    private final int width;
    private final int height;

    private boolean frameOpen;
    private int frames;
    private int drawCalls;

    /**
     * 构造无头图形上下文。
     *
     * @param width  逻辑宽度
     * @param height 逻辑高度
     */
    public HeadlessGraphics(int width, int height) {
        this.width = width;
        this.height = height;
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
    public void beginFrame() {
        frameOpen = true;
    }

    @Override
    public void endFrame() {
        if (frameOpen) {
            frameOpen = false;
            frames++;
        }
    }

    @Override
    public void clear(int argb) {
        if (frameOpen) {
            drawCalls++;
        }
    }

    @Override
    public void fillRect(double x, double y, double w, double h, int argb) {
        if (frameOpen) {
            drawCalls++;
        }
    }

    @Override
    public void drawText(String text, double x, double y, int argb) {
        if (frameOpen) {
            drawCalls++;
        }
    }

    @Override
    public void drawImage(String imageId, double x, double y, double w, double h) {
        if (frameOpen) {
            drawCalls++;
        }
    }

    /**
     * 已完成的帧数。
     *
     * @return 帧计数
     */
    public int frames() {
        return frames;
    }

    /**
     * 帧内有效的绘制调用次数（未开帧的调用不计入）。
     *
     * @return 绘制调用数
     */
    public int drawCalls() {
        return drawCalls;
    }

    /**
     * 当前是否处于帧内。
     *
     * @return 已调用 {@code beginFrame} 且未调用 {@code endFrame} 时返回 {@code true}
     */
    public boolean frameOpen() {
        return frameOpen;
    }
}
