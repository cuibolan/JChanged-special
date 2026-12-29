package com.changedspecial.desktop.gdx;

import com.changedspecial.platform.Audio;

/**
 * libGDX 音频占位后端：记录调用次数，不播放真实音效或音乐。
 *
 * <p>原型阶段没有音频素材；接入真实素材时由后端解码，核心与模组不感知格式。
 */
public final class GdxAudio implements Audio {

    private int soundCount;
    private double volume = 1.0;
    private String currentMusic = "";

    @Override
    public void playSound(String soundId) {
        soundCount++;
    }

    @Override
    public void playMusic(String musicId, boolean loop) {
        currentMusic = musicId == null ? "" : musicId;
    }

    @Override
    public void stopMusic() {
        currentMusic = "";
    }

    @Override
    public void setVolume(double volume) {
        this.volume = Math.max(0.0, Math.min(1.0, volume));
    }

    /**
     * 已播放的音效次数。
     *
     * @return 播放计数
     */
    public int soundCount() {
        return soundCount;
    }

    /**
     * 当前背景音乐标识。
     *
     * @return 音乐标识，未播放时为空串
     */
    public String currentMusic() {
        return currentMusic;
    }

    /**
     * 当前音量，取值 {@code [0.0, 1.0]}。
     *
     * @return 音量
     */
    public double volume() {
        return volume;
    }
}
