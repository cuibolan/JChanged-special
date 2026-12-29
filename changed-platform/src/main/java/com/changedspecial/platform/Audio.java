package com.changedspecial.platform;

/**
 * 音频子系统。
 *
 * <p>原型阶段只要求能播放占位音效，因此接口刻意保持最小：资源标识 + 播放/停止 + 音量。
 * 真实素材接入后由后端决定解码方式，核心不感知音频格式。
 */
public interface Audio {

    /**
     * 播放一次短音效。
     *
     * @param soundId 资源标识，例如 {@code changed:placeholder/beep}
     */
    void playSound(String soundId);

    /**
     * 播放背景音乐。
     *
     * @param musicId 资源标识
     * @param loop    是否循环
     */
    void playMusic(String musicId, boolean loop);

    /**
     * 停止背景音乐。
     */
    void stopMusic();

    /**
     * 设置总音量。
     *
     * @param volume 音量，取值区间 {@code [0.0, 1.0]}，越界由后端截断
     */
    void setVolume(double volume);
}
