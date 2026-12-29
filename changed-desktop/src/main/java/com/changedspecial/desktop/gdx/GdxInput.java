package com.changedspecial.desktop.gdx;

import com.badlogic.gdx.InputProcessor;
import com.changedspecial.platform.Input;
import com.changedspecial.platform.InputKey;

import java.util.EnumSet;
import java.util.Set;

/**
 * libGDX 输入后端：同时作为 {@link InputProcessor} 接收按键事件，
 * 并实现平台 {@link Input} 的按住 / 刚按下 / 刚松开边沿语义。
 *
 * <p>边沿状态在每帧 {@link #poll()} 时清空；同一帧内重复按下不会二次触发。
 */
public final class GdxInput implements Input, InputProcessor {

    private final Set<InputKey> down = EnumSet.noneOf(InputKey.class);
    private final Set<InputKey> pressed = EnumSet.noneOf(InputKey.class);
    private final Set<InputKey> released = EnumSet.noneOf(InputKey.class);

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

    @Override
    public boolean keyDown(int keycode) {
        InputKey key = KeyMapping.map(keycode);
        if (key != null && down.add(key)) {
            pressed.add(key);
        }
        return key != null;
    }

    @Override
    public boolean keyUp(int keycode) {
        InputKey key = KeyMapping.map(keycode);
        if (key != null && down.remove(key)) {
            released.add(key);
        }
        return key != null;
    }

    @Override
    public boolean keyTyped(char character) {
        return false;
    }

    @Override
    public boolean touchDown(int screenX, int screenY, int pointer, int button) {
        return false;
    }

    @Override
    public boolean touchUp(int screenX, int screenY, int pointer, int button) {
        return false;
    }

    @Override
    public boolean touchCancelled(int screenX, int screenY, int pointer, int button) {
        return false;
    }

    @Override
    public boolean touchDragged(int screenX, int screenY, int pointer) {
        return false;
    }

    @Override
    public boolean mouseMoved(int screenX, int screenY) {
        return false;
    }

    @Override
    public boolean scrolled(float amountX, float amountY) {
        return false;
    }
}
