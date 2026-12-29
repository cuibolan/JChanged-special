package com.changedspecial.core.internal.log;

import com.changedspecial.api.ModLogger;

import java.util.Objects;
import java.util.function.Consumer;

/**
 * 带模组前缀的日志器。
 *
 * <p>输出目标由宿主注入（控制台、文件、界面日志面板均可），本类只负责拼前缀与级别标签。
 * 核心不做日志落盘策略，避免模组依赖某一种输出实现。
 *
 * <p>核心内部实现，不属于模组 API。
 */
public final class PrefixedModLogger implements ModLogger {

    private final String modId;
    private final Consumer<String> sink;

    /**
     * 构造日志器。
     *
     * @param modId 模组标识
     * @param sink  输出目标
     */
    public PrefixedModLogger(String modId, Consumer<String> sink) {
        this.modId = Objects.requireNonNull(modId, "modId");
        this.sink = Objects.requireNonNull(sink, "sink");
    }

    @Override
    public void debug(String message) {
        emit("DEBUG", message);
    }

    @Override
    public void info(String message) {
        emit("INFO", message);
    }

    @Override
    public void warn(String message) {
        emit("WARN", message);
    }

    @Override
    public void error(String message) {
        emit("ERROR", message);
    }

    @Override
    public void error(String message, Throwable cause) {
        String detail = cause == null ? "" : " | " + cause.getClass().getSimpleName()
                + (cause.getMessage() == null ? "" : ": " + cause.getMessage());
        emit("ERROR", message + detail);
    }

    private void emit(String level, String message) {
        sink.accept("[" + modId + "] " + level + " " + message);
    }
}
