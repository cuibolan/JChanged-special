package com.changedspecial.api.event;

/**
 * 每个逻辑帧广播一次的 tick 事件。
 *
 * @param tick         自运行时启动以来的帧序号，从 0 开始
 * @param deltaSeconds 与上一帧的间隔秒数，首帧为 0
 */
public record GameTickEvent(long tick, double deltaSeconds) implements GameEvent {

    /**
     * 校验帧序号非负。
     *
     * @param tick         自运行时启动以来的帧序号
     * @param deltaSeconds 与上一帧的间隔秒数
     * @throws IllegalArgumentException 帧序号为负或间隔为 NaN 时抛出
     */
    public GameTickEvent {
        if (tick < 0) {
            throw new IllegalArgumentException("tick must be >= 0");
        }
        if (Double.isNaN(deltaSeconds)) {
            throw new IllegalArgumentException("deltaSeconds must not be NaN");
        }
    }
}
