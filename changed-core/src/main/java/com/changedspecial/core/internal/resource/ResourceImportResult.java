package com.changedspecial.core.internal.resource;

import java.nio.file.Path;

/**
 * 一次资源导入完成后的结果摘要。
 *
 * @param entryCount     成功索引的资源条目数
 * @param namespace      引擎资源命名空间
 * @param targetDirectory 导入器写入的资源目录
 * @param skipped        已存在导入且未强制重导时为 {@code true}
 * @param archiveChecksum 来源归档整体 SHA-256（十六进制）；跳过时取清单内记录
 *
 * <p>核心内部实现，不属于模组 API。
 */
public record ResourceImportResult(int entryCount, String namespace, Path targetDirectory,
                                   boolean skipped, String archiveChecksum) {
}
