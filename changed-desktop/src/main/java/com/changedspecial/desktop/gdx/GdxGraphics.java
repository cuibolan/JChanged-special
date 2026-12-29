package com.changedspecial.desktop.gdx;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.changedspecial.platform.Graphics;

/**
 * libGDX 图形后端：在逻辑分辨率 640×480 下绘制占位色块与文本。
 *
 * <p>当前不加载任何图片素材：{@link #drawImage(String, double, double, double, double)}
 * 按资源标识的哈希选择占位颜色，后续接入真实素材时再替换为纹理图集。
 * 帧内调用约定与平台接口一致：{@link #beginFrame()} 与 {@link #endFrame()} 之间才允许绘制。
 */
public final class GdxGraphics implements Graphics {

    private final int width;
    private final int height;

    private SpriteBatch batch;
    private Texture whitePixel;
    private BitmapFont font;
    private boolean frameOpen;
    private int frames;
    private int drawCalls;

    /**
     * 构造图形上下文，逻辑分辨率由后端统一给定。
     *
     * @param width  逻辑宽度
     * @param height 逻辑高度
     */
    public GdxGraphics(int width, int height) {
        this.width = width;
        this.height = height;
    }

    /** 在 GL 上下文就绪后创建批处理与占位纹理。 */
    void create() {
        batch = new SpriteBatch();
        font = new BitmapFont();
        Pixmap pixmap = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        pixmap.setColor(Color.WHITE);
        pixmap.fill();
        whitePixel = new Texture(pixmap);
        pixmap.dispose();
    }

    /** 释放图形资源，幂等。 */
    void dispose() {
        if (whitePixel != null) {
            whitePixel.dispose();
            whitePixel = null;
        }
        if (font != null) {
            font.dispose();
            font = null;
        }
        if (batch != null) {
            batch.dispose();
            batch = null;
        }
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
        if (batch != null) {
            batch.begin();
        }
        Gdx.gl.glClearColor(0f, 0f, 0f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
    }

    @Override
    public void endFrame() {
        if (frameOpen) {
            frameOpen = false;
            if (batch != null) {
                batch.end();
            }
            frames++;
        }
    }

    @Override
    public void clear(int argb) {
        if (!frameOpen) {
            return;
        }
        Color color = fromArgb(argb);
        Gdx.gl.glClearColor(color.r, color.g, color.b, color.a);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
        drawCalls++;
    }

    @Override
    public void fillRect(double x, double y, double w, double h, int argb) {
        if (!frameOpen || batch == null) {
            return;
        }
        batch.setColor(fromArgb(argb));
        batch.draw(whitePixel, (float) x, (float) y, (float) w, (float) h);
        drawCalls++;
    }

    @Override
    public void drawText(String text, double x, double y, int argb) {
        if (!frameOpen || batch == null || font == null) {
            return;
        }
        font.setColor(fromArgb(argb));
        font.draw(batch, text, (float) x, (float) y);
        drawCalls++;
    }

    @Override
    public void drawImage(String imageId, double x, double y, double w, double h) {
        int placeholder = 0xFF555555;
        if (imageId != null) {
            placeholder = 0xFF333333 + (imageId.hashCode() & 0x00222222);
        }
        fillRect(x, y, w, h, placeholder);
    }

    /**
     * 已完成帧数，便于测试断言帧循环在绘制。
     *
     * @return 帧计数
     */
    public int frames() {
        return frames;
    }

    /**
     * 帧内有效绘制调用次数。
     *
     * @return 绘制调用数
     */
    public int drawCalls() {
        return drawCalls;
    }

    private static Color fromArgb(int argb) {
        float a = ((argb >>> 24) & 0xFF) / 255f;
        float r = ((argb >>> 16) & 0xFF) / 255f;
        float g = ((argb >>> 8) & 0xFF) / 255f;
        float b = (argb & 0xFF) / 255f;
        return new Color(r, g, b, a);
    }
}
