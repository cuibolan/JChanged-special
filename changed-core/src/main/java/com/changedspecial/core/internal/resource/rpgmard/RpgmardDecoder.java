package com.changedspecial.core.internal.resource.rpgmard;

import com.changedspecial.core.internal.resource.ArchiveDecoder;
import com.changedspecial.core.internal.resource.ArchiveEntry;
import com.changedspecial.core.internal.resource.ResourceImportException;
import com.sun.jna.Native;
import com.sun.jna.NativeLong;
import com.sun.jna.Pointer;
import com.sun.jna.Memory;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * 基于 JNA 对接 rpgmard C 库的 RGSSAD 归档解码器（当前仅 Windows）。
 *
 * <p>可用性规则：
 * <ul>
 *   <li>非 Windows 平台不加载原生库，直接判为不可用；</li>
 *   <li>Windows 下按「环境变量 {@code CHANGED_RPGMARD_DLL} → 系统属性 {@code changed.rpgmard.dll}
 *       → 工作目录 {@code tools/rpgmard/rpgmard.dll} → 库路径默认名」顺序定位 {@code rpgmard.dll}；</li>
 *   <li>原生库缺失或链接失败时判为不可用，匹配到 RGSSAD 归档会抛出清晰错误，不崩溃。</li>
 * </ul>
 *
 * <p>合规：原生库与原版素材都不入库、不进 Release；解码只在用户本机发生。
 * 核心内部实现，不属于模组 API。
 */
public final class RpgmardDecoder implements ArchiveDecoder {

    /** RGSSAD 归档魔数，对应头 6 字节 `RGSSAD`。 */
    private static final byte[] MAGIC = {'R', 'G', 'S', 'S', 'A', 'D'};

    /** 解密器状态存储大小：`uint64_t storage[8]`，x86_64 下 64 字节。 */
    private static final int STATE_BYTES = 64;

    private final Path explicitDll;
    private RpgmardLibrary library;
    private boolean libraryResolved;

    /** 用默认定位规则构造解码器。 */
    public RpgmardDecoder() {
        this(resolveDefaultDll());
    }

    /**
     * 指定原生库路径构造（测试或自定义部署使用）。
     *
     * @param dll 原生库绝对路径；为 {@code null} 时走默认定位
     */
    public RpgmardDecoder(Path dll) {
        this.explicitDll = dll;
    }

    /**
     * 判断头部是否为 RGSSAD 归档魔数。
     *
     * @param header 归档开头字节
     * @return 匹配返回 {@code true}
     */
    public static boolean looksLikeRgssArchive(byte[] header) {
        if (header == null || header.length < MAGIC.length) {
            return false;
        }
        for (int i = 0; i < MAGIC.length; i++) {
            if (header[i] != MAGIC[i]) {
                return false;
            }
        }
        return true;
    }

    /**
     * 当前平台是否可能加载原生库（仅判断操作系统，不触碰 JNA）。
     *
     * @return Windows 返回 {@code true}
     */
    public static boolean isWindows() {
        String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
        return os.contains("windows");
    }

    /**
     * 原生库是否已就绪可用。
     *
     * @return 可加载并链接成功返回 {@code true}
     */
    public boolean isAvailable() {
        if (!isWindows()) {
            return false;
        }
        return loadLibrary() != null;
    }

    @Override
    public boolean matches(byte[] header) {
        return looksLikeRgssArchive(header);
    }

    @Override
    public List<ArchiveEntry> decode(byte[] archive) throws ResourceImportException {
        if (!isAvailable()) {
            throw new ResourceImportException(
                    "检测到 RGSSAD 加密归档，但本机缺少 rpgmard 原生解码库；当前仅支持 Windows。"
                    + "请通过 CHANGED_RPGMARD_DLL 指定 rpgmard.dll，或将其放入 tools/rpgmard/ 后重试。");
        }
        RpgmardLibrary lib = loadLibrary();
        if (lib == null) {
            throw new ResourceImportException("rpgmard 原生库链接失败，无法解码 RGSSAD 归档。");
        }
        if (archive == null || archive.length == 0) {
            throw new ResourceImportException("RGSSAD 归档为空或已损坏。");
        }

        Memory state = new Memory(STATE_BYTES);
        int initStatus = lib.rpgmard_decrypter_init(state);
        if (initStatus != RpgmardLibrary.STATUS_OK) {
            throw statusError(lib, initStatus, "初始化解密器失败");
        }

        Memory buffer = new Memory(archive.length);
        buffer.write(0, archive, 0, archive.length);
        int startStatus = lib.rpgmard_decrypter_start(state, buffer, new NativeLong(archive.length));
        if (startStatus != RpgmardLibrary.STATUS_OK) {
            throw statusError(lib, startStatus, "校验或解密归档失败");
        }

        RpgmardLibrary.ArchiveEntry entry = new RpgmardLibrary.ArchiveEntry();
        List<ArchiveEntry> entries = new ArrayList<>();
        while (lib.rpgmard_decrypter_next_entry(state, entry)) {
            entry.read();
            if (entry.path == null) {
                continue;
            }
            if (!lib.rpgmard_entry_path_is_safe(entry.path, entry.pathLen)) {
                throw new ResourceImportException("归档包含不可信（路径穿越或非法字符）条目，已中止导入。");
            }
            if (entry.pathLen.longValue() > Integer.MAX_VALUE
                    || (entry.dataLen != null && entry.dataLen.longValue() > Integer.MAX_VALUE)) {
                throw new ResourceImportException("归档条目过大，超出原型可处理的单条目上限。");
            }
            byte[] pathBytes = entry.path.getByteArray(0, entry.pathLen.intValue());
            byte[] data = entry.data == null
                    ? new byte[0]
                    : entry.data.getByteArray(0, entry.dataLen.intValue());
            // TODO(授权后): VX 条目名多为 Shift-JIS，中文环境可能为 GBK；按上游归档实际编码解码。
            String name = new String(pathBytes, StandardCharsets.UTF_8);
            entries.add(new ArchiveEntry(name, data));
        }
        if (entries.isEmpty()) {
            throw new ResourceImportException("RGSSAD 归档为空或已损坏，未找到可导入的条目。");
        }
        return entries;
    }

    private synchronized RpgmardLibrary loadLibrary() {
        if (libraryResolved) {
            return library;
        }
        libraryResolved = true;
        try {
            if (explicitDll != null) {
                if (!Files.isRegularFile(explicitDll)) {
                    return null;
                }
                library = Native.load(explicitDll.toString(), RpgmardLibrary.class);
            } else {
                library = Native.load("rpgmard", RpgmardLibrary.class);
            }
        } catch (UnsatisfiedLinkError | RuntimeException e) {
            library = null;
        }
        return library;
    }

    private static ResourceImportException statusError(RpgmardLibrary lib, int status, String fallback) {
        String detail = lib.rpgmard_status_message(status);
        String message = fallback + "（状态码 " + status + "）";
        if (detail != null && !detail.isBlank()) {
            message += ": " + detail;
        }
        return new ResourceImportException(message);
    }

    private static Path resolveDefaultDll() {
        String property = System.getProperty("changed.rpgmard.dll");
        if (property != null && !property.isBlank()) {
            return Path.of(property);
        }
        String env = System.getenv("CHANGED_RPGMARD_DLL");
        if (env != null && !env.isBlank()) {
            return Path.of(env);
        }
        Path local = Path.of("tools", "rpgmard", "rpgmard.dll");
        return Files.isRegularFile(local) ? local : null;
    }

    /** 供宿主日志判断当前是否为原生解码路径。 */
    @Override
    public String toString() {
        return "RpgmardDecoder{windows=" + isWindows() + ", available=" + isAvailable() + '}';
    }
}
