package com.changedspecial.desktop.gdx;

import com.badlogic.gdx.Input.Keys;
import com.changedspecial.platform.InputKey;

/**
 * 物理按键到语义键的映射表。
 *
 * <p>这是兼容 RGSS2 输入约定的第一层：物理键先映射到平台语义键，
 * 未来再由兼容层把语义键映射到 RGSS2 的 {@code Input} 常量。
 * 疾跑键对应 VX 的 Shift，踩坑清单中的重点项。
 */
final class KeyMapping {

    private KeyMapping() {
    }

    /**
     * 把 libGDX 按键码映射为语义键。
     *
     * @param keycode {@link Keys} 常量
     * @return 对应语义键；未识别返回 {@code null}
     */
    static InputKey map(int keycode) {
        return switch (keycode) {
            case Keys.W, Keys.UP -> InputKey.UP;
            case Keys.S, Keys.DOWN -> InputKey.DOWN;
            case Keys.A, Keys.LEFT -> InputKey.LEFT;
            case Keys.D, Keys.RIGHT -> InputKey.RIGHT;
            case Keys.Z, Keys.ENTER, Keys.NUMPAD_ENTER -> InputKey.CONFIRM;
            case Keys.X, Keys.ESCAPE -> InputKey.CANCEL;
            case Keys.SHIFT_LEFT, Keys.SHIFT_RIGHT -> InputKey.DASH;
            case Keys.CONTROL_LEFT, Keys.M -> InputKey.MENU;
            default -> null;
        };
    }
}
