package com.changedspecial.api;

import java.util.Objects;
import java.util.regex.Pattern;

/**
 * 资源定位符，格式为 {@code namespace:path}。
 *
 * <p>命名空间区分谁提供了这份资源（引擎资源用 {@code changed}，模组资源用模组 id），
 * 路径一律使用 {@code /} 分隔、全小写，从根开始且不含 {@code .} / {@code ..} 段，
 * 以免在大小写敏感的文件系统上出现“Windows 能跑、Linux 找不到”的问题。
 *
 * @param namespace 命名空间，匹配 {@code [a-z0-9_.-]+}
 * @param path      资源路径，匹配 {@code [a-z0-9_./-]+} 且不以 {@code /} 开头或结尾
 */
public record ResourceLocation(String namespace, String path) {

    private static final Pattern NAMESPACE_PATTERN = Pattern.compile("^[a-z0-9_.-]+$");
    private static final Pattern PATH_PATTERN = Pattern.compile("^[a-z0-9_./-]+$");

    /**
     * 校验命名空间与路径。
     *
     * @param namespace 命名空间
     * @param path      资源路径
     * @throws IllegalArgumentException 任一字段不合法时抛出
     */
    public ResourceLocation {
        Objects.requireNonNull(namespace, "namespace");
        Objects.requireNonNull(path, "path");
        if (!NAMESPACE_PATTERN.matcher(namespace).matches()) {
            throw new IllegalArgumentException("invalid resource namespace: '" + namespace + "'");
        }
        if (!PATH_PATTERN.matcher(path).matches()) {
            throw new IllegalArgumentException("invalid resource path: '" + path + "'");
        }
        if (path.startsWith("/") || path.endsWith("/") || path.contains("//")) {
            throw new IllegalArgumentException("resource path must not have empty segments: '" + path + "'");
        }
        if (path.contains("..")) {
            throw new IllegalArgumentException("resource path must not contain '..': '" + path + "'");
        }
    }

    /**
     * 解析 {@code namespace:path} 形式文本。
     *
     * @param text 资源定位符文本
     * @return 解析结果
     * @throws IllegalArgumentException 文本为空、缺少冒号或出现多个冒号时抛出
     */
    public static ResourceLocation parse(String text) {
        if (text == null) {
            throw new IllegalArgumentException("resource location text must not be null");
        }
        int separator = text.indexOf(':');
        if (separator <= 0 || separator == text.length() - 1 || text.indexOf(':', separator + 1) >= 0) {
            throw new IllegalArgumentException("resource location must be 'namespace:path', got '" + text + "'");
        }
        return new ResourceLocation(text.substring(0, separator), text.substring(separator + 1));
    }

    @Override
    public String toString() {
        return namespace + ":" + path;
    }
}
