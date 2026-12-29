package com.changedspecial.core.internal.event;

import com.changedspecial.api.EventBus;
import com.changedspecial.api.EventListener;
import com.changedspecial.api.Subscription;
import com.changedspecial.api.event.GameEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * 事件总线实现。
 *
 * <p>三个刻意的设计取舍：
 * <ul>
 *   <li>按运行时类精确分发，不做父类型匹配——模组必须显式订阅自己关心的事件类型，
 *       避免一个宽泛订阅悄悄吞掉全部事件</li>
 *   <li>广播前对监听器列表做快照，广播过程中新增或取消不影响本次分发</li>
 *   <li>监听器抛异常只记录，不打断同一次广播中的其他监听器</li>
 * </ul>
 *
 * <p>核心内部实现，不属于模组 API。
 */
public final class SimpleEventBus implements EventBus {

    private final Map<Class<?>, List<Subscriber<?>>> subscribers = new HashMap<>();
    private final Consumer<String> errorSink;

    /**
     * 构造总线，监听器异常只做静默丢弃。
     */
    public SimpleEventBus() {
        this(ignored -> {
        });
    }

    /**
     * 构造总线。
     *
     * @param errorSink 监听器异常的输出目标
     */
    public SimpleEventBus(Consumer<String> errorSink) {
        this.errorSink = Objects.requireNonNull(errorSink, "errorSink");
    }

    @Override
    public <T extends GameEvent> Subscription subscribe(Class<T> type, EventListener<T> listener) {
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(listener, "listener");
        Subscriber<T> subscriber = new Subscriber<>(type, listener, this);
        synchronized (subscribers) {
            subscribers.computeIfAbsent(type, key -> new ArrayList<>()).add(subscriber);
        }
        return subscriber;
    }

    @Override
    public void publish(GameEvent event) {
        Objects.requireNonNull(event, "event");
        List<Subscriber<?>> snapshot;
        synchronized (subscribers) {
            List<Subscriber<?>> current = subscribers.get(event.getClass());
            if (current == null || current.isEmpty()) {
                return;
            }
            snapshot = List.copyOf(current);
        }
        for (Subscriber<?> subscriber : snapshot) {
            if (!subscriber.isActive()) {
                continue;
            }
            subscriber.dispatch(event);
        }
    }

    /**
     * 当前某个事件类型的活跃订阅数。
     *
     * @param type 事件类型
     * @return 活跃订阅数
     */
    public int subscriberCount(Class<? extends GameEvent> type) {
        synchronized (subscribers) {
            List<Subscriber<?>> current = subscribers.get(type);
            if (current == null) {
                return 0;
            }
            int active = 0;
            for (Subscriber<?> subscriber : current) {
                if (subscriber.isActive()) {
                    active++;
                }
            }
            return active;
        }
    }

    private void remove(Subscriber<?> subscriber) {
        synchronized (subscribers) {
            List<Subscriber<?>> current = subscribers.get(subscriber.type);
            if (current != null) {
                current.remove(subscriber);
            }
        }
    }

    private void reportFailure(Class<?> type, Exception cause) {
        errorSink.accept("event listener failed for " + type.getSimpleName() + ": " + cause);
    }

    private static final class Subscriber<T extends GameEvent> implements Subscription {

        private final Class<T> type;
        private final EventListener<T> listener;
        private final SimpleEventBus owner;
        private volatile boolean active = true;

        private Subscriber(Class<T> type, EventListener<T> listener, SimpleEventBus owner) {
            this.type = type;
            this.listener = listener;
            this.owner = owner;
        }

        private void dispatch(GameEvent event) {
            try {
                listener.onEvent(type.cast(event));
            } catch (Exception e) {
                owner.reportFailure(type, e);
            }
        }

        @Override
        public void close() {
            if (active) {
                active = false;
                owner.remove(this);
            }
        }

        @Override
        public boolean isActive() {
            return active;
        }
    }
}
