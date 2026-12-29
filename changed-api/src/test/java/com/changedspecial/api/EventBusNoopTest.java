package com.changedspecial.api;

import com.changedspecial.api.event.GameTickEvent;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EventBusNoopTest {

    @Test
    @DisplayName("空总线接受订阅并返回可关闭的凭据")
    void noopBusReturnsClosableSubscription() {
        EventBus bus = EventBus.noop();
        AtomicInteger received = new AtomicInteger();
        Subscription subscription = bus.subscribe(GameTickEvent.class, event -> received.incrementAndGet());

        assertTrue(subscription.isActive());
        bus.publish(new GameTickEvent(0, 0.0));
        assertEquals(0, received.get(), "空总线不应分发事件");

        subscription.close();
        subscription.close();
        assertFalse(subscription.isActive());
    }

    @Test
    @DisplayName("依赖工厂方法产出的字段符合预期")
    void dependencyFactories() {
        ModDependency required = ModDependency.required("core-lib", Version.parse("2.1.0"));
        assertEquals("core-lib", required.id());
        assertEquals(Version.parse("2.1.0"), required.minVersion());
        assertFalse(required.optional());

        ModDependency optional = ModDependency.optional("nice-to-have");
        assertTrue(optional.optional());
        assertEquals(Version.ZERO, optional.minVersion());
    }
}
