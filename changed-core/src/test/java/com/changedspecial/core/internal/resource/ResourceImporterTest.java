package com.changedspecial.core.internal.resource;

import com.changedspecial.api.ResourceLocation;
import com.changedspecial.api.ResourceNotFoundException;
import com.changedspecial.platform.Storage;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ResourceImporterTest {

    @TempDir
    Path root;

    @Test
    @DisplayName("占位归档导入后可经管理器只读访问，清单记录来源/计数/校验和")
    void importsArchiveAndReadsBackThroughManager() throws Exception {
        Storage storage = new TempFsStorage(root);
        ResourceImporter importer = new ResourceImporter(storage);

        // 未导入：管理器为空，不存在任何资源。
        StorageResourceManager engine = new StorageResourceManager(storage.assetDirectory());
        assertTrue(engine.list("changed").isEmpty());
        assertFalse(engine.exists(new ResourceLocation("changed", "textures/a.png")));
        assertThrows(ResourceNotFoundException.class,
                () -> engine.open(new ResourceLocation("changed", "textures/a.png")));
        assertFalse(importer.isImported());

        Path installDir = Files.createTempDirectory(root, "install");
        Path archive = installDir.resolve(ResourceImporter.archiveFileName());
        writeArchive(archive, Map.of(
                "textures/a.png", new byte[]{1, 2, 3},
                "Audio/SE/Beep.wav", new byte[]{4, 5, 6, 7}));
        String expectedArchiveChecksum = sha256Hex(Files.readAllBytes(archive));

        ResourceImportResult result = importer.importFrom(installDir, false);
        assertEquals(2, result.entryCount());
        assertEquals(ResourceImporter.ENGINE_NAMESPACE, result.namespace());
        assertFalse(result.skipped());
        assertTrue(importer.isImported());

        ImportManifest manifest = importer.readManifest().orElseThrow();
        assertEquals(ResourceImporter.archiveFileName(), manifest.sourceArchive());
        assertEquals(installDir.toString(), manifest.installDirectory());
        assertEquals("unknown", manifest.gameVersion());
        assertFalse(manifest.importedAt().isBlank());
        assertEquals(2, manifest.fileCount());
        assertEquals(expectedArchiveChecksum, manifest.archiveChecksum());
        assertEquals(2, manifest.files().size());
        for (ImportManifest.FileEntry entry : manifest.files()) {
            assertNotNull(entry.checksum());
            assertEquals(64, entry.checksum().length());
        }

        StorageResourceManager indexed = new StorageResourceManager(storage.assetDirectory());
        assertTrue(indexed.exists(new ResourceLocation("changed", "textures/a.png")));
        List<ResourceLocation> listed = indexed.list("changed");
        assertEquals(2, listed.size());

        try (InputStream in = indexed.open(new ResourceLocation("changed", "textures/a.png"))) {
            assertArrayEquals(new byte[]{1, 2, 3}, in.readAllBytes());
        }
        try (InputStream in = indexed.open(new ResourceLocation("changed", "audio/se/beep.wav"))) {
            assertArrayEquals(new byte[]{4, 5, 6, 7}, in.readAllBytes());
        }
    }

    @Test
    @DisplayName("已导入且未强制重导时跳过解包，复用清单")
    void skipsWhenAlreadyImported() throws Exception {
        Storage storage = new TempFsStorage(root);
        ResourceImporter importer = new ResourceImporter(storage);
        Path installDir = Files.createTempDirectory(root, "install");
        writeArchive(installDir.resolve(ResourceImporter.archiveFileName()), Map.of(
                "textures/a.png", new byte[]{1, 2, 3}));

        ResourceImportResult first = importer.importFrom(installDir, false);
        assertFalse(first.skipped());
        String firstChecksum = importer.readManifest().orElseThrow().archiveChecksum();

        ResourceImportResult second = importer.importFrom(installDir, false);
        assertTrue(second.skipped());
        assertEquals(1, second.entryCount());
        assertEquals(firstChecksum, importer.readManifest().orElseThrow().archiveChecksum());

        StorageResourceManager engine = new StorageResourceManager(storage.assetDirectory());
        assertTrue(engine.exists(new ResourceLocation("changed", "textures/a.png")));
    }

    @Test
    @DisplayName("强制重导清空旧资源并重建，清单校验和更新")
    void forceReimports() throws Exception {
        Storage storage = new TempFsStorage(root);
        ResourceImporter importer = new ResourceImporter(storage);
        Path installDir = Files.createTempDirectory(root, "install");
        Path archive = installDir.resolve(ResourceImporter.archiveFileName());
        writeArchive(archive, Map.of("textures/a.png", new byte[]{1, 2, 3}));
        importer.importFrom(installDir, false);
        String oldChecksum = importer.readManifest().orElseThrow().archiveChecksum();

        // 替换归档内容后强制重导。
        writeArchive(archive, Map.of("textures/b.png", new byte[]{9, 8}));
        String newArchiveChecksum = sha256Hex(Files.readAllBytes(archive));
        ResourceImportResult forced = importer.importFrom(installDir, true);
        assertFalse(forced.skipped());
        assertEquals(1, forced.entryCount());
        assertEquals(newArchiveChecksum, importer.readManifest().orElseThrow().archiveChecksum());
        assertFalse(oldChecksum.equals(newArchiveChecksum));

        StorageResourceManager engine = new StorageResourceManager(storage.assetDirectory());
        assertFalse(engine.exists(new ResourceLocation("changed", "textures/a.png")));
        assertTrue(engine.exists(new ResourceLocation("changed", "textures/b.png")));
    }

    @Test
    @DisplayName("安装目录不存在时抛出清晰错误，不崩溃")
    void rejectsMissingInstallDirectory() {
        Storage storage = new TempFsStorage(root);
        ResourceImporter importer = new ResourceImporter(storage);

        ResourceImportException e = assertThrows(ResourceImportException.class,
                () -> importer.importFrom(Path.of("does-not-exist-changed-install"), false));
        assertTrue(e.getMessage().contains("安装目录"));
        assertFalse(importer.isImported());
    }

    @Test
    @DisplayName("目录内缺少 Game.rgss2a 时抛出清晰错误")
    void rejectsArchiveMissing(@TempDir Path installDir) {
        Storage storage = new TempFsStorage(root);
        ResourceImporter importer = new ResourceImporter(storage);

        ResourceImportException e = assertThrows(ResourceImportException.class,
                () -> importer.importFrom(installDir, false));
        assertTrue(e.getMessage().contains(ResourceImporter.archiveFileName()));
        assertFalse(importer.isImported());
    }

    @Test
    @DisplayName("归档损坏时导入失败，标记不落盘，管理器保持空")
    void rejectsCorruptedArchive(@TempDir Path installDir) throws IOException {
        Storage storage = new TempFsStorage(root);
        ResourceImporter importer = new ResourceImporter(storage);
        Files.write(installDir.resolve(ResourceImporter.archiveFileName()),
                new byte[]{0, 0, 0, 0, 1, 2, 3});

        assertThrows(ResourceImportException.class, () -> importer.importFrom(installDir, false));
        assertFalse(importer.isImported());

        StorageResourceManager engine = new StorageResourceManager(storage.assetDirectory());
        assertTrue(engine.list("changed").isEmpty());
    }

    @Test
    @DisplayName("RGSSAD 归档在缺少原生库时给出清晰错误，标记不落盘")
    void rejectsRgssArchiveWithoutNativeLibrary(@TempDir Path installDir) throws IOException {
        Storage storage = new TempFsStorage(root);
        ResourceImporter importer = new ResourceImporter(storage);

        byte[] header = "RGSSAD".getBytes(StandardCharsets.UTF_8);
        byte[] blob = Arrays.copyOf(header, 32);
        Files.write(installDir.resolve(ResourceImporter.archiveFileName()), blob);

        assertThrows(ResourceImportException.class, () -> importer.importFrom(installDir, false));
        assertFalse(importer.isImported());

        StorageResourceManager engine = new StorageResourceManager(storage.assetDirectory());
        assertTrue(engine.list("changed").isEmpty());
    }

    @Test
    @DisplayName("归档条目携带 .. 穿越段时拒绝导入")
    void rejectsTraversalEntry(@TempDir Path installDir) throws IOException {
        Storage storage = new TempFsStorage(root);
        ResourceImporter importer = new ResourceImporter(storage);
        Map<String, byte[]> entries = new LinkedHashMap<>();
        entries.put("../evil.png", new byte[]{9});
        writeArchive(installDir.resolve(ResourceImporter.archiveFileName()), entries);

        assertThrows(ResourceImportException.class, () -> importer.importFrom(installDir, false));
        assertFalse(importer.isImported());
    }

    /** 把占位条目写成 ZIP 归档。 */
    private static void writeArchive(Path archive, Map<String, byte[]> entries) throws IOException {
        try (ZipOutputStream zip = new ZipOutputStream(Files.newOutputStream(archive))) {
            for (Map.Entry<String, byte[]> entry : entries.entrySet()) {
                zip.putNextEntry(new ZipEntry(entry.getKey()));
                zip.write(entry.getValue());
                zip.closeEntry();
            }
        }
    }

    private static String sha256Hex(byte[] bytes) throws Exception {
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        return HexFormat.of().formatHex(digest.digest(bytes));
    }

    /** 不落盘到真实用户目录的存储实现。 */
    private static final class TempFsStorage implements Storage {

        private final Path root;

        private TempFsStorage(Path root) {
            this.root = root;
        }

        @Override
        public Path saveDirectory() {
            return root.resolve("saves");
        }

        @Override
        public Path configDirectory() {
            return root.resolve("config");
        }

        @Override
        public Path modDirectory() {
            return root.resolve("mods");
        }

        @Override
        public Path assetDirectory() {
            return root.resolve("assets");
        }

        @Override
        public void ensureDirectories() throws IOException {
            Files.createDirectories(assetDirectory());
        }
    }
}
