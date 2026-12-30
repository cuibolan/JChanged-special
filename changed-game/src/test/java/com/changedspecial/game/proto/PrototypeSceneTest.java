package com.changedspecial.game.proto;

import com.changedspecial.platform.Input;
import com.changedspecial.platform.InputKey;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PrototypeSceneTest {

    @Test
    @DisplayName("玩家初始位于地图的 P 起点")
    void startsAtPlayerStart() {
        PrototypeScene scene = new PrototypeScene();

        assertEquals(4, scene.playerCol());
        assertEquals(3, scene.playerRow());
        assertFalse(scene.textboxOpen());
        assertFalse(scene.eventTriggered());
    }

    @Test
    @DisplayName("导入提示横幅可按资源导入状态开关")
    void importPromptToggleable() {
        assertFalse(new PrototypeScene().showingImportPrompt());
        assertTrue(new PrototypeScene(true).showingImportPrompt());
    }

    @Test
    @DisplayName("墙体与地图边界不可通行")
    void wallsAndBoundsBlocked() {
        PrototypeMap map = PrototypeMap.defaultMap();

        assertTrue(map.blocked(0, 0));
        assertTrue(map.blocked(-1, 3));
        assertTrue(map.blocked(17, 3));
        assertTrue(map.blocked(4, -1));
        assertTrue(map.blocked(4, 13));
        assertFalse(map.blocked(4, 3));
    }

    @Test
    @DisplayName("按住方向键朝空地移动一格")
    void movesOntoFloor() {
        PrototypeScene scene = new PrototypeScene();

        scene.update(new StubInput(InputKey.DOWN, null));

        assertEquals(4, scene.playerCol());
        assertEquals(4, scene.playerRow());
    }

    @Test
    @DisplayName("朝墙体移动时位置不变（碰撞拦截）")
    void blockedWallStaysPut() {
        PrototypeScene scene = new PrototypeScene();
        scene.placePlayer(7, 3);

        scene.update(new StubInput(InputKey.RIGHT, null));

        assertEquals(7, scene.playerCol());
        assertEquals(3, scene.playerRow());
    }

    @Test
    @DisplayName("踩到事件格打开文本框，且事件只触发一次")
    void steppingOnEventOpensTextboxOnce() {
        PrototypeScene scene = new PrototypeScene();
        scene.placePlayer(11, 3);

        scene.update(new StubInput(InputKey.RIGHT, null));

        assertTrue(scene.textboxOpen());
        assertTrue(scene.eventTriggered());

        scene.update(new StubInput(InputKey.RIGHT, null));
        assertTrue(scene.eventTriggered());
        assertTrue(scene.textboxOpen());
    }

    @Test
    @DisplayName("文本框打开时按确认键关闭")
    void confirmClosesTextbox() {
        PrototypeScene scene = new PrototypeScene();
        scene.placePlayer(11, 3);
        scene.update(new StubInput(InputKey.RIGHT, null));
        assertTrue(scene.textboxOpen());

        scene.update(new StubInput(null, InputKey.CONFIRM));

        assertFalse(scene.textboxOpen());
    }

    @Test
    @DisplayName("离开事件格后事件不会再次触发")
    void eventDoesNotRetrigger() {
        PrototypeScene scene = new PrototypeScene();
        scene.placePlayer(11, 3);
        scene.update(new StubInput(InputKey.RIGHT, null));
        assertTrue(scene.eventTriggered());
        scene.update(new StubInput(null, InputKey.CONFIRM));
        assertFalse(scene.textboxOpen());

        scene.placePlayer(12, 3);
        scene.update(new StubInput(InputKey.DOWN, null));

        assertTrue(scene.eventTriggered());
        assertFalse(scene.textboxOpen());
    }

    /** 只提供按住 / 刚按下状态的测试输入。 */
    private static final class StubInput implements Input {

        private final Set<InputKey> down;
        private final Set<InputKey> triggered;

        StubInput(InputKey downKey, InputKey triggeredKey) {
            this.down = EnumSet.noneOf(InputKey.class);
            this.triggered = EnumSet.noneOf(InputKey.class);
            if (downKey != null) {
                down.add(downKey);
            }
            if (triggeredKey != null) {
                triggered.add(triggeredKey);
            }
        }

        @Override
        public boolean isDown(InputKey key) {
            return down.contains(key);
        }

        @Override
        public boolean isTriggered(InputKey key) {
            return triggered.contains(key);
        }

        @Override
        public boolean isReleased(InputKey key) {
            return false;
        }

        @Override
        public void poll() {
            // 测试不推进边沿。
        }
    }
}
