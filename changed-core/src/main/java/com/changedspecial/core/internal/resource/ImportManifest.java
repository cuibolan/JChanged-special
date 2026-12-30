package com.changedspecial.core.internal.resource;

import java.util.List;

/**
 * 资源导入清单，序列化为用户数据目录下的 {@code import.json}。
 *
 * @param sourceArchive    来源归档文件名（不含目录）
 * @param installDirectory 导入时用户选择的安装目录
 * @param gameVersion      探测到的游戏版本；无法探测时为 {@code unknown}
 * @param importedAt       导入时间，ISO-8601 时间戳
 * @param fileCount        已解包条目数
 * @param archiveChecksum   来源归档整体 SHA-256（十六进制）
 * @param files            每个解包条目的相对路径与校验和
 *
 * <p>核心内部实现，不属于模组 API。
 */
public record ImportManifest(String sourceArchive, String installDirectory, String gameVersion,
                             String importedAt, int fileCount, String archiveChecksum,
                             List<FileEntry> files) {

    /**
     * 单个已解包条目的校验和记录。
     *
     * @param path      相对资源目录的小写路径
     * @param checksum 该文件 SHA-256（十六进制）
     */
    public record FileEntry(String path, String checksum) {
    }
}
