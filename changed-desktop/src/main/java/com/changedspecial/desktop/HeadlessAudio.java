package com.changedspecial.desktop;

import com.changedspecial.platform.Audio;

/**
 * 无头音频后端：记录调用，不产生声音。
 *
 * <p>用于自动化测试与 CI：没有音频设备也能跑完整游戏循环。
 */
public final class HeadlessAudio implements Audio {

    private volatile double volume = 1.0;
    private volatile String currentMusic = "";
    private volatile int soundCount;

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
     * 当前音量。
     *
     * @return 取值 {@code [0.0, 1.0]}
     */
    public double volume() {
        return volume;
    }
}
