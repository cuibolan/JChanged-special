package com.changedspecial.api.event;

import com.changedspecial.api.ModContainer;

import java.util.Objects;

/**
 * 某个模组加载或初始化失败后广播一次。
 *
 * @param mod   失败的模组容器，状态为 {@code FAILED}
 * @param cause 失败原因
 */
public record ModFailedEvent(ModContainer mod, Throwable cause) implements GameEvent {

    /**
     * 校验模组容器与失败原因非空。
     *
     * @param mod   失败的模组容器
     * @param cause 失败原因
     */
    public ModFailedEvent {
        Objects.requireNonNull(mod, "mod");
        Objects.requireNonNull(cause, "cause");
    }
}
