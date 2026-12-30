package com.changedspecial.core.internal.resource;

/**
 * 资源导入失败时抛出的受检异常。
 *
 * <p>消息面向宿主与用户，明确说明失败原因（目录不存在、归档缺失、归档损坏等）；
 * 导入器本身不吞掉异常，也不让进程崩溃，由宿主决定回退到占位场景。
 *
 * <p>核心内部实现，不属于模组 API。
 */
public class ResourceImportException extends Exception {

    private static final long serialVersionUID = 1L;

    /**
     * 构造异常。
     *
     * @param message 清晰的失败说明，可直接展示给用户
     */
    public ResourceImportException(String message) {
        super(message);
    }

    /**
     * 构造异常。
     *
     * @param message 清晰的失败说明，可直接展示给用户
     * @param cause   底层读取或写入失败原因
     */
    public ResourceImportException(String message, Throwable cause) {
        super(message, cause);
    }
}
