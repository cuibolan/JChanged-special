package com.changedspecial.loader.spi;

import java.util.List;

/**
 * 模组发现器：把一个 mods 目录（或任何外部位置）展开成待加载的来源列表。
 *
 * <p>发现阶段不读取元数据、不校验版本、不实例化任何模组类，只做“找到候选”。
 */
@FunctionalInterface
public interface ModLocator {

    /**
     * 列为候选来源。
     *
     * @return 候选来源列表；没有发现任何模组时返回空列表
     * @throws ModLoadException 目录不可访问等整体性失败时抛出
     */
    List<ModSource> locate() throws ModLoadException;
}
