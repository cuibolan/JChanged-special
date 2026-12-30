package com.changedspecial.platform;

import java.nio.file.Path;
import java.util.Optional;

/**
 * 目录选择 SPI。
 *
 * <p>宿主在引导用户指定 Changed 安装目录时调用；无头后端在无界面环境下始终返回空，
 * 桌面后端弹出系统目录选择对话框。核心与模组代码不直接依赖具体对话框库。
 */
public interface FilePicker {

    /**
     * 弹出目录选择对话框。
     *
     * @param title           对话框标题
     * @param initialDirectory 初始目录；可为 {@code null}，由后端选择默认位置
     * @return 用户确认选择的目录；取消或无界面环境下返回 {@link Optional#empty()}
     */
    Optional<Path> pickDirectory(String title, Path initialDirectory);
}
