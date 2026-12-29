package com.changedspecial.desktop;

import com.changedspecial.platform.InputKey;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HeadlessInputTest {

    @Test
    @DisplayName("按住与触发的边沿语义")
    void pressSetsDownAndTriggeredOnce() {
        HeadlessInput input = new HeadlessInput();

        input.press(InputKey.DASH);
        assertTrue(input.isDown(InputKey.DASH));
        assertTrue(input.isTriggered(InputKey.DASH));

        input.poll();
        assertTrue(input.isDown(InputKey.DASH), "按住状态应跨帧保持");
        assertFalse(input.isTriggered(InputKey.DASH), "重复 poll 后触发态应清除");

        input.press(InputKey.DASH);
        assertEquals(1, input.triggerCount(InputKey.DASH), "未松开时重复按下不算新的触发");
    }

    @Test
    @DisplayName("松开只在本帧生效一次")
    void releaseIsEdgeTriggered() {
        HeadlessInput input = new HeadlessInput();
        input.press(InputKey.CONFIRM);
        input.poll();

        input.release(InputKey.CONFIRM);
        assertFalse(input.isDown(InputKey.CONFIRM));
        assertTrue(input.isReleased(InputKey.CONFIRM));

        input.poll();
        assertFalse(input.isReleased(InputKey.CONFIRM));

        input.release(InputKey.CONFIRM);
        input.poll();
        assertFalse(input.isReleased(InputKey.CONFIRM), "已松开的键重复松手不产生新的边沿");
    }

    @Test
    @DisplayName("松开后可再次触发")
    void pressAfterReleaseTriggersAgain() {
        HeadlessInput input = new HeadlessInput();
        input.press(InputKey.UP);
        input.poll();
        input.release(InputKey.UP);
        input.poll();
        input.press(InputKey.UP);

        assertTrue(input.isTriggered(InputKey.UP));
        assertEquals(2, input.triggerCount(InputKey.UP));
    }
}
