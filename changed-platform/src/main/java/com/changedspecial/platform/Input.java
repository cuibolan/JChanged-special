package com.changedspecial.platform;

/**
 * 输入子系统。
 *
 * <p>语义约定：{@link #isDown(InputKey)} 表示“按住”，{@link #isTriggered(InputKey)}
 * 表示“本帧刚按下”，{@link #isReleased(InputKey)} 表示“本帧刚松开”。
 * 后端必须保证同一帧内的边沿检测只生效一次。
 */
public interface Input {

    /**
     * 按键是否处于按住状态。
     *
     * @param key 语义键
     * @return 按住时返回 {@code true}
     */
    boolean isDown(InputKey key);

    /**
     * 按键是否在本帧刚按下。
     *
     * @param key 语义键
     * @return 本帧按下时返回 {@code true}
     */
    boolean isTriggered(InputKey key);

    /**
     * 按键是否在本帧刚松开。
     *
     * @param key 语义键
     * @return 本帧松开时返回 {@code true}
     */
    boolean isReleased(InputKey key);

    /**
     * 推进一帧，更新边沿状态。
     *
     * <p>由宿主在每帧开始时调用；无头后端不需要真实输入时也必须调用，以保证触发布尔值不会常驻。
     */
    void poll();
}
