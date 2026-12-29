package com.changedspecial.api;

/**
 * 模组可用的日志器。
 *
 * <p>实现会自动加上 {@code [modId]} 前缀，模组不需要自己拼接。日志输出目标由宿主决定，
 * 模组不应依赖日志落盘位置。
 */
public interface ModLogger {

    /**
     * 调试级日志，默认只在开发模式下输出。
     *
     * @param message 日志文本
     */
    void debug(String message);

    /**
     * 信息级日志。
     *
     * @param message 日志文本
     */
    void info(String message);

    /**
     * 告警级日志。
     *
     * @param message 日志文本
     */
    void warn(String message);

    /**
     * 错误级日志。
     *
     * @param message 日志文本
     */
    void error(String message);

    /**
     * 带异常栈的错误级日志。
     *
     * @param message 日志文本
     * @param cause   关联异常
     */
    void error(String message, Throwable cause);

    /**
     * 创建丢弃全部输出的日志器，便于在脱离运行时的情况下做单元测试。
     *
     * @return 不做任何输出的日志器
     */
    static ModLogger noop() {
        return new ModLogger() {
            @Override
            public void debug(String message) {
            }

            @Override
            public void info(String message) {
            }

            @Override
            public void warn(String message) {
            }

            @Override
            public void error(String message) {
            }

            @Override
            public void error(String message, Throwable cause) {
            }
        };
    }
}
