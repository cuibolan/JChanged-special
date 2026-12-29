package com.changedspecial.loader.spi;

import com.changedspecial.api.ModEntrypoint;
import com.changedspecial.api.ModMetadata;

/**
 * 把已解析的模组实例化出入口点对象。
 *
 * <p>运行时默认实现优先使用元数据里的 {@code entrypoint} 类名，其次按
 * {@link ModEntrypoint} 做 {@code ServiceLoader} 查找；测试可以注入自己的实现，
 * 从而在不构造真实 jar 的情况下覆盖完整加载流水线。
 */
@FunctionalInterface
public interface ModInstantiator {

    /**
     * 实例化入口点。
     *
     * @param source   模组来源
     * @param metadata 已解析并校验过的元数据
     * @return 入口点实例
     * @throws ModLoadException 找不到入口、类型不匹配或构造失败时抛出
     */
    ModEntrypoint instantiate(ModSource source, ModMetadata metadata) throws ModLoadException;
}
