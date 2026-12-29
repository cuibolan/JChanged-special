package com.changedspecial.api;

import java.io.IOException;
import java.io.InputStream;

/**
 * 按命名空间读取资源的入口。
 *
 * <p>实现负责把 {@code namespace:path} 映射到实际来源（模组包内、引擎资源、以后接入的授权素材），
 * 调用方不需要关心资源落在磁盘还是 jar 内。
 */
public interface ResourceManager {

    /**
     * 判断资源是否存在。
     *
     * @param location 资源定位符
     * @return 存在时返回 {@code true}；定位符非法或来源未注册时返回 {@code false}
     */
    boolean exists(ResourceLocation location);

    /**
     * 打开资源流，调用方负责关闭。
     *
     * @param location 资源定位符
     * @return 资源输入流
     * @throws ResourceNotFoundException 资源未注册或不存在时抛出
     * @throws IOException               读取失败时抛出
     */
    InputStream open(ResourceLocation location) throws IOException;
}
