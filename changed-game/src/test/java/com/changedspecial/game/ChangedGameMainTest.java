package com.changedspecial.game;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ChangedGameMainTest {

    @Test
    @DisplayName("空模组目录可完整跑通启动—跑帧—关闭")
    void runsWithEmptyModDirectory(@TempDir Path modsDir) {
        List<String> logs = new ArrayList<>();

        int exitCode = ChangedGameMain.run(new String[]{
                "--mods=" + modsDir,
                "--ticks=3"
        }, logs::add);

        assertEquals(0, exitCode);
        assertTrue(logs.stream().anyMatch(line -> line.contains("platform backend: headless")));
        assertTrue(logs.stream().anyMatch(line -> line.contains("runtime headless starting")));
        assertTrue(logs.stream().anyMatch(line -> line.contains("discovered 0 mod(s)")));
        assertTrue(logs.stream().anyMatch(line -> line.contains("stopped after 3 ticks")));
    }

    @Test
    @DisplayName("非法的 --ticks 与未知参数返回 2 并打印用法")
    void rejectsBadArguments() {
        List<String> logs = new ArrayList<>();

        assertEquals(2, ChangedGameMain.run(new String[]{"--ticks=abc"}, logs::add));
        assertTrue(logs.stream().anyMatch(line -> line.contains("--ticks expects an integer")));
        assertTrue(logs.stream().anyMatch(line -> line.contains("changed-game (prototype host)")));

        logs.clear();
        assertEquals(2, ChangedGameMain.run(new String[]{"--nope"}, logs::add));
        assertTrue(logs.stream().anyMatch(line -> line.contains("unknown argument")));
    }

    @Test
    @DisplayName("--help 打印用法并以 0 退出")
    void helpExitsZero() {
        List<String> logs = new ArrayList<>();

        assertEquals(0, ChangedGameMain.run(new String[]{"--help"}, logs::add));
        assertTrue(logs.stream().anyMatch(line -> line.contains("--mods=<dir>")));
    }

    @Test
    @DisplayName("--ticks=0 不跑帧但仍完成启停")
    void zeroTicksStillShutsDown(@TempDir Path modsDir) {
        List<String> logs = new ArrayList<>();

        assertEquals(0, ChangedGameMain.run(new String[]{"--mods=" + modsDir, "--ticks=0"}, logs::add));
        assertTrue(logs.stream().anyMatch(line -> line.contains("stopped after 0 ticks")));
    }

    @Test
    @DisplayName("损坏的模组目录条目不会让宿主崩溃")
    void brokenModEntryDoesNotCrash(@TempDir Path modsDir) throws IOException {
        Path broken = Files.createDirectory(modsDir.resolve("broken-mod"));
        Files.writeString(broken.resolve("mod.json"), "{ oops }");
        List<String> logs = new ArrayList<>();

        int exitCode = ChangedGameMain.run(new String[]{"--mods=" + modsDir, "--ticks=1"}, logs::add);

        assertEquals(0, exitCode);
        assertTrue(logs.stream().anyMatch(line -> line.contains("skipping mod source")));
    }

    @Test
    @DisplayName("未导入资源时进入占位场景并提示指定安装目录")
    void placeholderPromptWhenNotImported(@TempDir Path modsDir) {
        List<String> logs = new ArrayList<>();

        int exitCode = ChangedGameMain.run(new String[]{
                "--mods=" + modsDir, "--ticks=1"
        }, logs::add);

        assertEquals(0, exitCode);
        assertTrue(logs.stream().anyMatch(line -> line.contains("no imported original resources found")));
        assertTrue(logs.stream().anyMatch(line -> line.contains("--install-dir")));
    }

    @Test
    @DisplayName("导入失败只记录清晰错误并回退占位场景，不崩溃")
    void importFailureFallsBackToPlaceholder(@TempDir Path modsDir, @TempDir Path installDir) {
        List<String> logs = new ArrayList<>();

        int exitCode = ChangedGameMain.run(new String[]{
                "--mods=" + modsDir, "--install-dir=" + installDir, "--ticks=1"
        }, logs::add);

        assertEquals(0, exitCode);
        assertTrue(logs.stream().anyMatch(line -> line.contains("resource import failed")));
        assertTrue(logs.stream().anyMatch(line -> line.contains("no imported original resources found")));
    }
}
