package com.changedspecial.core.internal.event;

import com.changedspecial.api.EventBus;
import com.changedspecial.api.Subscription;
import com.changedspecial.api.event.GameEvent;
import com.changedspecial.api.event.GameTickEvent;
import com.changedspecial.api.event.ModFailedEvent;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SimpleEventBusTest {

    @Test
    @DisplayName("按订阅顺序分发，且只分发精确类型")
    void dispatchesInOrderForExactType() {
        List<String> order = new ArrayList<>();
        SimpleEventBus bus = new SimpleEventBus();

        bus.subscribe(GameTickEvent.class, event -> order.add("first:" + event.tick()));
        bus.subscribe(GameTickEvent.class, event -> order.add("second:" + event.tick()));
        bus.subscribe(GameEvent.class, event -> order.add("root:" + event.eventName()));

        bus.publish(new GameTickEvent(0, 0.016));

        assertEquals(List.of("first:0", "second:0"), order, "父类型订阅不应收到子类型事件");
    }

    @Test
    @DisplayName("监听器异常被隔离，其他监听器照常执行")
    void isolatesListenerFailure() {
        List<String> order = new ArrayList<>();
        List<String> errors = new ArrayList<>();
        SimpleEventBus bus = new SimpleEventBus(errors::add);

        bus.subscribe(GameTickEvent.class, event -> {
            throw new IllegalStateException("boom");
        });
        bus.subscribe(GameTickEvent.class, event -> order.add("survived"));

        bus.publish(new GameTickEvent(1, 0.016));

        assertEquals(List.of("survived"), order);
        assertEquals(1, errors.size());
        assertTrue(errors.get(0).contains("IllegalStateException"));
    }

    @Test
    @DisplayName("关闭订阅后不再收到事件，且可重复关闭")
    void closeRemovesSubscriber() {
        SimpleEventBus bus = new SimpleEventBus();
        List<Long> ticks = new ArrayList<>();
        Subscription subscription = bus.subscribe(GameTickEvent.class, event -> ticks.add(event.tick()));

        assertEquals(1, bus.subscriberCount(GameTickEvent.class));
        bus.publish(new GameTickEvent(0, 0));
        subscription.close();
        subscription.close();

        assertFalse(subscription.isActive());
        assertEquals(0, bus.subscriberCount(GameTickEvent.class));
        bus.publish(new GameTickEvent(1, 0));
        assertEquals(1, ticks.size());
    }

    @Test
    @DisplayName("广播期间新增订阅不参与本次分发")
    void subscriptionAddedDuringPublishIsNotCalled() {
        SimpleEventBus bus = new SimpleEventBus();
        List<String> order = new ArrayList<>();
        bus.subscribe(GameTickEvent.class, event -> {
            order.add("first");
            bus.subscribe(GameTickEvent.class, later -> order.add("added-during-publish"));
        });

        bus.publish(new GameTickEvent(0, 0));

        assertEquals(List.of("first"), order);
    }

    @Test
    @DisplayName("没有订阅者时广播是空操作")
    void publishWithoutSubscribers() {
        SimpleEventBus bus = new SimpleEventBus();
        bus.publish(new GameTickEvent(3, 0.1));
        assertEquals(0, bus.subscriberCount(ModFailedEvent.class));
    }
}
