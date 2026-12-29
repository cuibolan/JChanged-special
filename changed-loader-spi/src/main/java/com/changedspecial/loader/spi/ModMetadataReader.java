package com.changedspecial.loader.spi;

import com.changedspecial.api.ModMetadata;

/**
 * 从模组来源解析元数据。
 *
 * <p>实现只负责“字节 → {@link ModMetadata}”，不做版本兼容判断和依赖检查，
 * 以便不同包格式（目录、jar、以后可能的打包清单）共用同一套校验逻辑。
 */
@FunctionalInterface
public interface ModMetadataReader {

    /**
     * 读取元数据。
     *
     * @param source 模组来源
     * @return 解析后的元数据
     * @throws ModLoadException 元数据缺失、格式错误或字段非法时抛出
     */
    ModMetadata read(ModSource source) throws ModLoadException;
}
