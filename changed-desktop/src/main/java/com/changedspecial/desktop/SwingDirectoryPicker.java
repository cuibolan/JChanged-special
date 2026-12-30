package com.changedspecial.desktop;

import com.changedspecial.platform.FilePicker;

import javax.swing.JFileChooser;
import java.nio.file.Path;
import java.util.Optional;

/**
 * 基于 Swing 的目录选择器，Windows / Linux / macOS 三端共用 {@link JFileChooser}。
 *
 * <p>仅由桌面图形后端持有；无头后端使用 {@link HeadlessFilePicker}，避免在无显示环境
 * 实例化 Swing 组件。
 */
public final class SwingDirectoryPicker implements FilePicker {

    @Override
    public Optional<Path> pickDirectory(String title, Path initialDirectory) {
        JFileChooser chooser = new JFileChooser(initialDirectory != null ? initialDirectory.toFile() : null);
        chooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
        chooser.setDialogTitle(title == null || title.isBlank() ? "选择目录" : title);
        int result = chooser.showDialog(null, "选择");
        if (result != JFileChooser.APPROVE_OPTION || chooser.getSelectedFile() == null) {
            return Optional.empty();
        }
        return Optional.of(chooser.getSelectedFile().toPath());
    }
}
