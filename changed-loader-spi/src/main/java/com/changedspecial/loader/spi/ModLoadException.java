package com.changedspecial.loader.spi;

/**
 * 模组加载过程中的可恢复失败。
 *
 * <p>加载器捕获本异常后只把对应模组标记为失败并继续处理其他模组，不会中断整个启动流程。
 * 需要终止整个启动时使用未受检异常。
 */
public class ModLoadException extends Exception {

    private static final long serialVersionUID = 1L;

    private final transient String modId;

    /**
     * 构造异常。
     *
     * @param modId   出问题的模组标识，未知时可传 {@code null}
     * @param message 失败原因描述
     */
    public ModLoadException(String modId, String message) {
        super(modId == null ? message : "[" + modId + "] " + message);
        this.modId = modId;
    }

    /**
     * 构造异常并保留原始原因。
     *
     * @param modId   出问题的模组标识，未知时可传 {@code null}
     * @param message 失败原因描述
     * @param cause   原始异常
     */
    public ModLoadException(String modId, String message, Throwable cause) {
        super(modId == null ? message : "[" + modId + "] " + message, cause);
        this.modId = modId;
    }

    /**
     * 出问题的模组标识。
     *
     * @return 模组标识，未知时为 {@code null}
     */
    public String modId() {
        return modId;
    }
}
