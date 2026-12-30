package com.changedspecial.api;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;

/**
 * 按命名空间读取资源的入口。
 *
 * <p>实现负责把 {@code namespace:path} 映射到实际来源（模组包内、引擎资源、以后接入的授权素材），
 * 调用方不需要关心资源落在磁盘还是 jar 内。
 *
 * <p>本接口是模组读取资源的唯一通道：只暴露流与索引视图，不暴露文件系统路径，
 * 模组无法绕过它直接访问磁盘。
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

    /**
     * 列出某命名空间下已索引的全部资源定位符。
     *
     * <p>命名空间未注册、不存在或资源尚未导入时返回空列表；返回的列表是不可变视图。
     *
     * @param namespace 资源命名空间，通常是模组标识或 {@code changed}（引擎资源）
     * @return 该命名空间下已索引资源的不可变列表，永不返回 {@code null}
     */
    List<ResourceLocation> list(String namespace);
}
