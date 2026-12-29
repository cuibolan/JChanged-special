package com.changedspecial.desktop;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HeadlessGraphicsTest {

    @Test
    @DisplayName("帧外绘制不计入，帧内逐次统计")
    void drawCallsOnlyCountInsideFrame() {
        HeadlessGraphics graphics = new HeadlessGraphics(640, 480);

        graphics.fillRect(0, 0, 10, 10, 0xFF000000);
        assertEquals(0, graphics.drawCalls(), "帧外绘制应被忽略");

        graphics.beginFrame();
        assertTrue(graphics.frameOpen());
        graphics.clear(0xFF000000);
        graphics.fillRect(0, 0, 10, 10, 0xFFFFFFFF);
        graphics.drawText("hi", 0, 0, 0xFF000000);
        graphics.drawImage("changed:placeholder/block", 0, 0, 32, 32);
        assertEquals(4, graphics.drawCalls());

        graphics.endFrame();
        assertFalse(graphics.frameOpen());
        assertEquals(1, graphics.frames());
        assertEquals(640, graphics.width());
        assertEquals(480, graphics.height());
    }
}
