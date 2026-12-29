package com.changedspecial.api.event;

import com.changedspecial.api.ModContainer;

import java.util.Objects;

/**
 * 某个模组完成 {@code onLoad} 后广播一次。
 *
 * @param mod 已初始化的模组
 */
public record ModLoadedEvent(ModContainer mod) implements GameEvent {

    /**
     * 校验模组容器非空。
     *
     * @param mod 已初始化的模组
     */
    public ModLoadedEvent {
        Objects.requireNonNull(mod, "mod");
    }
}
