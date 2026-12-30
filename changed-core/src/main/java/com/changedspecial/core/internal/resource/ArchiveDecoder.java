package com.changedspecial.core.internal.resource;

import java.util.List;

/**
 * 归档解码器：把一段归档字节解成有序条目列表。
 *
 * <p>不同归档格式（占位 ZIP、真实 RGSSAD 加密归档）各提供一个实现；导入器按归档头部
 * 选择对应解码器。核心内部实现，不属于模组 API。
 */
public interface ArchiveDecoder {

    /**
     * 判断本解码器是否匹配给定归档头部。
     *
     * @param header 归档开头若干字节，长度可能小于 6
     * @return 匹配时返回 {@code true}
     */
    boolean matches(byte[] header);

    /**
     * 解包整段归档字节。
     *
     * @param archive 归档完整字节
     * @return 有序条目列表（非空）
     * @throws ResourceImportException 归档损坏、格式不支持或条目不可信时抛出
     */
    List<ArchiveEntry> decode(byte[] archive) throws ResourceImportException;
}
