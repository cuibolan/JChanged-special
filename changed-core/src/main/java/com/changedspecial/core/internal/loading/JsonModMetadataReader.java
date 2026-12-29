package com.changedspecial.core.internal.loading;

import com.changedspecial.api.ModDependency;
import com.changedspecial.api.ModMetadata;
import com.changedspecial.api.Version;
import com.changedspecial.core.internal.json.Json;
import com.changedspecial.loader.spi.ModLoadException;
import com.changedspecial.loader.spi.ModMetadataReader;
import com.changedspecial.loader.spi.ModSource;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 从 {@code mod.json} 解析模组元数据。
 *
 * <p>必需字段只有 {@code id}、{@code version}、{@code apiVersion}；其余字段缺省时使用安全默认值。
 * 所有格式错误都转换成 {@link ModLoadException}，并尽量带上模组标识，方便日志定位。
 *
 * <p>核心内部实现，不属于模组 API。
 */
public final class JsonModMetadataReader implements ModMetadataReader {

    private static final int MAX_METADATA_BYTES = 64 * 1024;

    @Override
    public ModMetadata read(ModSource source) throws ModLoadException {
        String text = readText(source);
        Map<String, Object> root;
        try {
            root = Json.parseObject(text);
        } catch (Json.JsonException e) {
            throw new ModLoadException(null, "invalid " + ModSource.METADATA_FILE + " in " + source.displayName()
                    + ": " + e.getMessage(), e);
        }

        String id = optionalString(root, "id");
        String versionText = optionalString(root, "version");
        if (id == null) {
            throw new ModLoadException(null, "missing 'id' in " + source.displayName());
        }
        if (versionText == null) {
            throw new ModLoadException(id, "missing 'version'");
        }

        int apiVersion = requiredApiVersion(root, id, source);

        try {
            Version version = Version.parse(versionText);
            List<ModDependency> dependencies = parseDependencies(root, id);
            return new ModMetadata(
                    id,
                    optionalString(root, "name"),
                    version,
                    apiVersion,
                    optionalString(root, "description"),
                    optionalString(root, "author"),
                    dependencies,
                    optionalString(root, "entrypoint"));
        } catch (IllegalArgumentException e) {
            throw new ModLoadException(id, "invalid metadata in " + source.displayName() + ": " + e.getMessage(), e);
        }
    }

    private static String readText(ModSource source) throws ModLoadException {
        try (InputStream stream = source.openFile(ModSource.METADATA_FILE)) {
            byte[] bytes = stream.readNBytes(MAX_METADATA_BYTES);
            if (bytes.length == MAX_METADATA_BYTES) {
                throw new ModLoadException(null, "metadata file too large in " + source.displayName());
            }
            return new String(bytes, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new ModLoadException(null, "cannot read " + ModSource.METADATA_FILE + " from "
                    + source.displayName(), e);
        }
    }

    private static int requiredApiVersion(Map<String, Object> root, String id, ModSource source)
            throws ModLoadException {
        Object raw = root.get("apiVersion");
        if (!(raw instanceof Number number)) {
            throw new ModLoadException(id, "missing or non-numeric 'apiVersion' in " + source.displayName());
        }
        double value = number.doubleValue();
        if (value != Math.rint(value)) {
            throw new ModLoadException(id, "'apiVersion' must be an integer, got " + value);
        }
        return (int) value;
    }

    private static String optionalString(Map<String, Object> root, String key) throws ModLoadException {
        Object raw = root.get(key);
        if (raw == null) {
            return null;
        }
        if (!(raw instanceof String text)) {
            throw new ModLoadException(optionalString(root, "id"), "'" + key + "' must be a string");
        }
        return text;
    }

    private static List<ModDependency> parseDependencies(Map<String, Object> root, String id)
            throws ModLoadException {
        Object raw = root.get("dependencies");
        if (raw == null) {
            return List.of();
        }
        if (!(raw instanceof List<?> list)) {
            throw new ModLoadException(id, "'dependencies' must be an array");
        }
        List<ModDependency> dependencies = new ArrayList<>();
        for (Object element : list) {
            if (!(element instanceof Map<?, ?> entry)) {
                throw new ModLoadException(id, "'dependencies' entries must be objects");
            }
            String dependencyId = asString(entry.get("id"));
            if (dependencyId == null) {
                throw new ModLoadException(id, "dependency entry is missing 'id'");
            }
            String minVersionText = asString(entry.get("minVersion"));
            Version minVersion = minVersionText == null ? Version.ZERO : Version.parse(minVersionText);
            boolean optional = Boolean.TRUE.equals(entry.get("optional"));
            dependencies.add(new ModDependency(dependencyId, minVersion, optional));
        }
        return dependencies;
    }

    private static String asString(Object value) {
        return value instanceof String text ? text : null;
    }
}
