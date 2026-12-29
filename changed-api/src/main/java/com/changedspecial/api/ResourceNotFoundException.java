package com.changedspecial.api;

import java.io.IOException;

/**
 * 请求的资源不存在时抛出。
 *
 * <p>与 {@link IOException} 区分开，方便宿主区分“文件读失败”和“资源确实没注册”。
 */
public class ResourceNotFoundException extends IOException {

    private static final long serialVersionUID = 1L;

    private final transient ResourceLocation location;

    /**
     * 构造异常。
     *
     * @param location 未找到的资源定位符
     */
    public ResourceNotFoundException(ResourceLocation location) {
        super("resource not found: " + location);
        this.location = location;
    }

    /**
     * 未找到的资源定位符。
     *
     * @return 资源定位符
     */
    public ResourceLocation location() {
        return location;
    }
}
