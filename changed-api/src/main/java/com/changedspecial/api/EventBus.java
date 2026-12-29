package com.changedspecial.api;

import com.changedspecial.api.event.GameEvent;

import java.util.Objects;

/**
 * 事件总线。
 *
 * <p>按事件类型精确匹配分发（不做父类型向上查找），同一类型内的监听器按订阅顺序执行。
 * 广播过程中新增或取消的订阅不改变本次广播的监听器快照。
 */
public interface EventBus {

    /**
     * 订阅指定类型的事件。
     *
     * @param type     事件类型，不能为 {@code null}
     * @param listener 监听器
     * @param <T>      事件类型参数
     * @return 订阅凭据，关闭后不再收到事件
     */
    <T extends GameEvent> Subscription subscribe(Class<T> type, EventListener<T> listener);

    /**
     * 向所有订阅者广播事件。
     *
     * @param event 事件对象，按其运行时类型分发
     */
    void publish(GameEvent event);

    /**
     * 创建一个空实现的总线，便于模组在脱离运行时的情况下做单元测试。
     *
     * @return 不保存任何订阅、广播时不做任何事的总线
     */
    static EventBus noop() {
        return new EventBus() {
            @Override
            public <T extends GameEvent> Subscription subscribe(Class<T> type, EventListener<T> listener) {
                Objects.requireNonNull(type, "type");
                Objects.requireNonNull(listener, "listener");
                return new Subscription() {
                    private volatile boolean active = true;

                    @Override
                    public void close() {
                        active = false;
                    }

                    @Override
                    public boolean isActive() {
                        return active;
                    }
                };
            }

            @Override
            public void publish(GameEvent event) {
                Objects.requireNonNull(event, "event");
            }
        };
    }
}
