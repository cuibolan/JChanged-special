package com.changedspecial.platform;

/**
 * 二维绘制子系统。
 *
 * <p>坐标单位为逻辑像素，原点在左上角，与 VX 的 544×416 逻辑分辨率一致；
 * 具体缩放与 HiDPI 处理由后端负责，核心不做像素换算。
 *
 * <p>调用顺序约定：{@link #beginFrame()} 与 {@link #endFrame()} 之间才允许绘制，
 * 其余时间的绘制调用由后端忽略或记录告警。
 */
public interface Graphics {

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
     * 开始一帧绘制。
     */
    void beginFrame();

    /**
     * 结束一帧绘制并提交。
     */
    void endFrame();

    /**
     * 用指定颜色清屏。
     *
     * @param argb 32 位颜色，格式 {@code 0xAARRGGBB}
     */
    void clear(int argb);

    /**
     * 填充矩形。
     *
     * @param x    左上角横坐标
     * @param y    左上角纵坐标
     * @param w    宽度
     * @param h    高度
     * @param argb 填充色
     */
    void fillRect(double x, double y, double w, double h, int argb);

    /**
     * 绘制单行文本。
     *
     * @param text 文本内容
     * @param x    基线起点横坐标
     * @param y    基线起点纵坐标
     * @param argb 文字颜色
     */
    void drawText(String text, double x, double y, int argb);

    /**
     * 绘制位图（占位阶段后端可用纯色块代替）。
     *
     * @param imageId 资源标识，例如 {@code changed:placeholder/block}
     * @param x       左上角横坐标
     * @param y       左上角纵坐标
     * @param w       绘制宽度
     * @param h       绘制高度
     */
    void drawImage(String imageId, double x, double y, double w, double h);
}
