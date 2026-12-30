package com.changedspecial.core.internal.resource;

import com.changedspecial.core.internal.json.Json;
import com.changedspecial.core.internal.resource.rpgmard.RpgmardDecoder;
import com.changedspecial.platform.Storage;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.BasicFileAttributes;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * 从用户指定的 Changed 安装目录导入授权资源，并解包到 {@link Storage} 的用户数据目录。
 *
 * <p>导入边界：
 * <ul>
 *   <li>不联网、不下载任何素材；只读取本机安装目录下的归档；</li>
 *   <li>原版素材只落在本机用户数据目录，不打包进仓库或 Release；</li>
 *   <li>导入失败抛出 {@link ResourceImportException}，消息清晰可读，宿主回退到占位场景，不崩溃；</li>
 *   <li>模组不接触本类与资源目录，只能经由 {@code ResourceManager} 读取。</li>
 * </ul>
 *
 * <p>归档解码分两条路径：占位 ZIP 由 {@link ZipArchiveDecoder} 读取；RGSSAD 加密归档由
 * {@link RpgmardDecoder} 经 JNA 在 Windows 上对接 rpgmard 原生库（原生库不入库、不打包）。
 * 取得授权前不接入真实素材，原型链路以占位归档跑通骨架。
 *
 * <p>核心内部实现，不属于模组 API。
 */
public final class ResourceImporter {

    /** 引擎资源在 ResourceLocation 中使用的命名空间。 */
    public static final String ENGINE_NAMESPACE = "changed";

    private static final String ARCHIVE_FILE_NAME = "Game.rgss2a";
    private static final String MANIFEST_NAME = "import.json";
    private static final Pattern RESOURCE_PATH = Pattern.compile("^[a-z0-9_./-]+$");
    private static final String UNKNOWN_VERSION = "unknown";

    private final Storage storage;
    private final ArchiveDecoder nativeDecoder;
    private final ArchiveDecoder zipDecoder;

    /**
     * 构造导入器。
     *
     * @param storage 用户数据存储
     */
    public ResourceImporter(Storage storage) {
        this(storage, new RpgmardDecoder(), new ZipArchiveDecoder());
    }

    /**
     * 注入解码器的构造入口（测试可替换解码器实现）。
     *
     * @param storage       用户数据存储
     * @param nativeDecoder 原生 RGSSAD 解码器
     * @param zipDecoder    占位 ZIP 解码器
     */
    ResourceImporter(Storage storage, ArchiveDecoder nativeDecoder, ArchiveDecoder zipDecoder) {
        this.storage = Objects.requireNonNull(storage, "storage");
        this.nativeDecoder = Objects.requireNonNull(nativeDecoder, "nativeDecoder");
        this.zipDecoder = Objects.requireNonNull(zipDecoder, "zipDecoder");
    }

    /**
     * 用户数据目录中是否已有成功导入的资源。
     *
     * @return 存在导入清单时返回 {@code true}
     */
    public boolean isImported() {
        return Files.isRegularFile(manifestPath());
    }

    /**
     * 从指定安装目录导入资源。
     *
     * <p>已存在导入且 {@code force} 为 {@code false} 时跳过解包，直接复用清单；
     * {@code force} 为 {@code true} 时清空旧资源后重建。
     *
     * @param installDir 用户选择的 Changed 安装目录
     * @param force      是否强制重新导入
     * @return 导入结果摘要
     * @throws ResourceImportException 目录无效、归档缺失或损坏时抛出
     */
    public ResourceImportResult importFrom(Path installDir, boolean force) throws ResourceImportException {
        if (installDir == null) {
            throw new ResourceImportException("安装目录不能为空");
        }
        if (!Files.isDirectory(installDir)) {
            throw new ResourceImportException("安装目录不存在或不是目录: " + installDir);
        }
        Path archive = installDir.resolve(ARCHIVE_FILE_NAME);
        if (!Files.isRegularFile(archive)) {
            throw new ResourceImportException("未在 " + installDir + " 找到 " + ARCHIVE_FILE_NAME
                    + "；请确认选择的是 Changed 安装目录");
        }

        Optional<ImportManifest> existing = readManifest();
        if (existing.isPresent() && !force) {
            ImportManifest manifest = existing.orElseThrow();
            return new ResourceImportResult(manifest.fileCount(), ENGINE_NAMESPACE, assetDirectory(),
                    true, manifest.archiveChecksum());
        }

        Path target = assetDirectory();
        clearDirectory(target);
        List<ImportManifest.FileEntry> files;
        String archiveChecksum;
        try {
            byte[] archiveBytes = Files.readAllBytes(archive);
            archiveChecksum = sha256Hex(archiveBytes);
            files = readArchive(target, archiveBytes);
        } catch (ResourceImportException e) {
            clearDirectory(target);
            throw e;
        } catch (IOException e) {
            clearDirectory(target);
            throw new ResourceImportException("读取 " + ARCHIVE_FILE_NAME + " 失败: " + e.getMessage(), e);
        }

        ImportManifest manifest = new ImportManifest(archive.getFileName().toString(),
                installDir.toString(), detectGameVersion(installDir), Instant.now().toString(),
                files.size(), archiveChecksum, files);
        writeManifest(manifest);
        return new ResourceImportResult(files.size(), ENGINE_NAMESPACE, target, false, archiveChecksum);
    }

    /**
     * 读取已落盘的导入清单。
     *
     * @return 清单不存在或损坏时返回 {@link Optional#empty()}
     */
    public Optional<ImportManifest> readManifest() {
        Path manifest = manifestPath();
        if (!Files.isRegularFile(manifest)) {
            return Optional.empty();
        }
        try {
            Map<String, Object> root = Json.parseObject(Files.readString(manifest));
            List<ImportManifest.FileEntry> files = new ArrayList<>();
            Object rawFiles = root.get("files");
            if (rawFiles instanceof List<?> list) {
                for (Object item : list) {
                    if (item instanceof Map<?, ?> entry) {
                        files.add(new ImportManifest.FileEntry(
                                String.valueOf(entry.get("path")), String.valueOf(entry.get("checksum"))));
                    }
                }
            }
            ImportManifest result = new ImportManifest(
                    String.valueOf(root.get("sourceArchive")),
                    String.valueOf(root.get("installDirectory")),
                    String.valueOf(root.get("gameVersion")),
                    String.valueOf(root.get("importedAt")),
                    ((Number) root.getOrDefault("fileCount", 0)).intValue(),
                    String.valueOf(root.get("archiveChecksum")),
                    files);
            return Optional.of(result);
        } catch (RuntimeException | IOException e) {
            return Optional.empty();
        }
    }

    /**
     * 按归档头部选择解码器解包，把条目写入资源目录并计算每条目的校验和。
     *
     * @param target       资源目录
     * @param archiveBytes 归档完整字节
     * @return 条目校验和记录
     * @throws ResourceImportException 条目名不可信或解码失败时抛出
     * @throws IOException             条目写入失败
     */
    private List<ImportManifest.FileEntry> readArchive(Path target, byte[] archiveBytes)
            throws ResourceImportException, IOException {
        ArchiveDecoder decoder = selectDecoder(archiveBytes);
        List<ArchiveEntry> decoded = decoder.decode(archiveBytes);
        List<ImportManifest.FileEntry> files = new ArrayList<>();
        for (ArchiveEntry entry : decoded) {
            String safeName = sanitizeEntryName(entry.name());
            Path output = target.resolve(ENGINE_NAMESPACE).resolve(safeName);
            Files.createDirectories(output.getParent());
            Files.write(output, entry.data());
            files.add(new ImportManifest.FileEntry(safeName, sha256Hex(entry.data())));
        }
        return files;
    }

    /**
     * 按归档魔数选择解码器：RGSSAD 走原生解码器，其余回退占位 ZIP 解码器。
     *
     * @param header 归档开头字节
     * @return 匹配的解码器
     */
    private ArchiveDecoder selectDecoder(byte[] header) {
        if (RpgmardDecoder.looksLikeRgssArchive(header)) {
            return nativeDecoder;
        }
        return zipDecoder;
    }

    /**
     * 校验归档条目名，拒绝绝对路径与 {@code ..} 穿越段。
     *
     * @param rawName 归档内条目名
     * @return 规范化后的相对路径
     * @throws ResourceImportException 条目名不可信时抛出
     */
    private static String sanitizeEntryName(String rawName) throws ResourceImportException {
        if (rawName == null || rawName.isBlank()) {
            throw new ResourceImportException("归档包含空路径条目，已中止导入");
        }
        String normalized = rawName.replace('\\', '/').trim().toLowerCase(Locale.ROOT);
        if (normalized.startsWith("/") || normalized.contains("//")) {
            throw new ResourceImportException("归档条目路径非法: " + rawName);
        }
        Path relative = Path.of(normalized).normalize();
        String relativeText = relative.toString().replace('\\', '/');
        if (relativeText.startsWith("..") || !RESOURCE_PATH.matcher(relativeText).matches()) {
            throw new ResourceImportException("归档条目路径不可信或含非法字符: " + rawName);
        }
        return relativeText;
    }

    /**
     * 探测游戏版本；PE 版本资源解析待后续实现，当前返回 {@code unknown}。
     *
     * @param installDir 安装目录
     * @return 版本字符串，无法探测时为 {@code unknown}
     */
    private static String detectGameVersion(Path installDir) {
        Path exe = installDir.resolve("Game.exe");
        if (!Files.isRegularFile(exe)) {
            return UNKNOWN_VERSION;
        }
        try {
            BasicFileAttributes attributes = Files.readAttributes(exe, BasicFileAttributes.class);
            if (attributes.size() > 0) {
                // TODO(授权后): 解析 PE VS_VERSIONINFO 取产品/文件版本；原型阶段不做版本资源解析。
                return UNKNOWN_VERSION;
            }
        } catch (IOException ignored) {
            // 版本探测失败不阻断导入
        }
        return UNKNOWN_VERSION;
    }

    /**
     * 写入导入清单。
     *
     * @param manifest 清单内容
     * @throws ResourceImportException 清单写入失败时抛出
     */
    private void writeManifest(ImportManifest manifest) throws ResourceImportException {
        try {
            Files.createDirectories(assetDirectory());
            StringBuilder filesJson = new StringBuilder("[");
            for (int i = 0; i < manifest.files().size(); i++) {
                ImportManifest.FileEntry entry = manifest.files().get(i);
                if (i > 0) {
                    filesJson.append(',');
                }
                filesJson.append("{\"path\":\"").append(escape(entry.path()))
                        .append("\",\"checksum\":\"").append(escape(entry.checksum())).append("\"}");
            }
            filesJson.append(']');
            String body = "{"
                    + "\"sourceArchive\":\"" + escape(manifest.sourceArchive()) + "\","
                    + "\"installDirectory\":\"" + escape(manifest.installDirectory()) + "\","
                    + "\"gameVersion\":\"" + escape(manifest.gameVersion()) + "\","
                    + "\"importedAt\":\"" + escape(manifest.importedAt()) + "\","
                    + "\"fileCount\":" + manifest.fileCount() + ','
                    + "\"archiveChecksum\":\"" + escape(manifest.archiveChecksum()) + "\","
                    + "\"files\":" + filesJson
                    + "}\n";
            Files.writeString(manifestPath(), body);
        } catch (IOException e) {
            throw new ResourceImportException("写入导入清单失败: " + e.getMessage(), e);
        }
    }

    private Path assetDirectory() {
        return storage.assetDirectory();
    }

    private Path manifestPath() {
        return assetDirectory().resolve(MANIFEST_NAME);
    }

    /**
     * 清空资源目录（含子目录），目录不存在时直接返回。
     *
     * @param dir 待清空目录
     * @throws ResourceImportException 目录遍历或删除失败时抛出
     */
    private static void clearDirectory(Path dir) throws ResourceImportException {
        if (!Files.isDirectory(dir)) {
            return;
        }
        try (var walk = Files.walk(dir)) {
            walk.sorted((a, b) -> b.compareTo(a)).forEach(path -> {
                try {
                    Files.deleteIfExists(path);
                } catch (IOException ignored) {
                    // 单条删除失败保留到下一轮导入再清理
                }
            });
        } catch (IOException e) {
            throw new ResourceImportException("清空旧资源失败: " + e.getMessage(), e);
        }
    }

    /**
     * 计算字节数组的 SHA-256 十六进制摘要。
     *
     * @param bytes 原始字节
     * @return 十六进制校验和
     */
    private static String sha256Hex(byte[] bytes) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(bytes));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 unavailable", e);
        }
    }

    /**
     * JSON 字符串转义。
     *
     * @param value 原始文本
     * @return 可安全放入双引号字符串的文本
     */
    private static String escape(String value) {
        return value == null ? "" : value.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    /**
     * 归档文件名（供宿主日志与提示使用）。
     *
     * @return 归档文件名，不含路径
     */
    public static String archiveFileName() {
        return ARCHIVE_FILE_NAME;
    }
}
