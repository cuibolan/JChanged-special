package com.changedspecial.desktop;

import com.changedspecial.platform.Input;
import com.changedspecial.platform.InputKey;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;

/**
 * 无头输入后端：由测试或脚本手动注入按键状态。
 *
 * <p>边沿检测语义与真实后端一致：{@link #poll()} 表示新一帧开始，
 * 在两次 {@code poll()} 之间重复注入同一按键只会在第一次产生 {@code triggered}。
 */
public final class HeadlessInput implements Input {

    private final EnumSet<InputKey> down = EnumSet.noneOf(InputKey.class);
    private final EnumSet<InputKey> pressed = EnumSet.noneOf(InputKey.class);
    private final EnumSet<InputKey> released = EnumSet.noneOf(InputKey.class);
    private final Map<InputKey, Integer> triggerCount = new EnumMap<>(InputKey.class);

    /**
     * 模拟按下某个键。
     *
     * @param key 语义键
     */
    public void press(InputKey key) {
        if (down.add(key)) {
            pressed.add(key);
            triggerCount.merge(key, 1, Integer::sum);
        }
    }

    /**
     * 模拟松开某个键。
     *
     * @param key 语义键
     */
    public void release(InputKey key) {
        if (down.remove(key)) {
            released.add(key);
        }
    }

    @Override
    public boolean isDown(InputKey key) {
        return down.contains(key);
    }

    @Override
    public boolean isTriggered(InputKey key) {
        return pressed.contains(key);
    }

    @Override
    public boolean isReleased(InputKey key) {
        return released.contains(key);
    }

    @Override
    public void poll() {
        pressed.clear();
        released.clear();
    }

    /**
     * 某个键累计被触发的次数，便于测试长按/连发逻辑。
     *
     * @param key 语义键
     * @return 累计触发次数
     */
    public int triggerCount(InputKey key) {
        return triggerCount.getOrDefault(key, 0);
    }
}
