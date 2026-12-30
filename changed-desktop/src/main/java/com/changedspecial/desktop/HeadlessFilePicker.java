package com.changedspecial.desktop;

import com.changedspecial.platform.FilePicker;

import java.nio.file.Path;
import java.util.Optional;

/**
 * 无头目录选择器：无界面环境下不弹窗，始终返回空。
 */
public final class HeadlessFilePicker implements FilePicker {

    @Override
    public Optional<Path> pickDirectory(String title, Path initialDirectory) {
        return Optional.empty();
    }
}
