package com.changedspecial.core.internal.resource;

/**
 * 归档解出的单个条目：相对路径与原始字节内容。
 *
 * <p>核心内部实现，不属于模组 API。
 *
 * @param name 归档内相对路径（未做文件系统规范化，落盘前由导入器统一校验）
 * @param data 条目原始字节
 */
public record ArchiveEntry(String name, byte[] data) {
}
