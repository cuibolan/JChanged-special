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
     * 推进一帧：清空上一帧的按下 / 松开边沿，按住状态跨帧保留。
     *
     * <p>由运行时在帧末调用；本帧内产生的边沿在本帧广播期间仍可读取。
     */
    void poll();
}
