package com.changedspecial.core.internal.resource;

import com.changedspecial.core.internal.resource.rpgmard.RpgmardDecoder;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipException;
import java.util.zip.ZipInputStream;

/**
 * 占位 ZIP 归档解码器：原型阶段用于跑通「读取归档 → 解包 → 索引」骨架。
 *
 * <p>真实 RGSS2a 加密归档由 {@code rpgmard.RpgmardDecoder} 经 JNA 对接原生库解码。
 * 核心内部实现，不属于模组 API。
 */
public final class ZipArchiveDecoder implements ArchiveDecoder {

    @Override
    public boolean matches(byte[] header) {
        return !RpgmardDecoder.looksLikeRgssArchive(header);
    }

    @Override
    public List<ArchiveEntry> decode(byte[] archive) throws ResourceImportException {
        List<ArchiveEntry> entries = new ArrayList<>();
        try (ZipInputStream zip = new ZipInputStream(new ByteArrayInputStream(archive))) {
            ZipEntry entry;
            while ((entry = zip.getNextEntry()) != null) {
                if (entry.isDirectory()) {
                    continue;
                }
                ByteArrayOutputStream bytes = new ByteArrayOutputStream();
                zip.transferTo(bytes);
                entries.add(new ArchiveEntry(entry.getName(), bytes.toByteArray()));
            }
        } catch (ZipException e) {
            throw new ResourceImportException("归档损坏或不是支持的占位归档格式: " + e.getMessage(), e);
        } catch (IOException e) {
            throw new ResourceImportException("读取归档失败: " + e.getMessage(), e);
        }
        if (entries.isEmpty()) {
            throw new ResourceImportException("归档为空或已损坏，未找到可导入的条目");
        }
        return entries;
    }
}
