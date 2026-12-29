package com.changedspecial.api;

import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 语义化版本号（major.minor.patch）。
 *
 * <p>只比较三段数字，不支持预发布/构建元数据标记：原型阶段模组版本只用于依赖最低版本、
 * 日志展示和冲突提示，不参与复杂的版本区间求解。
 *
 * <p>允许省略次要或修订号，{@code "1"} 等价于 {@code 1.0.0}，{@code "1.2"} 等价于 {@code 1.2.0}。
 */
public final class Version implements Comparable<Version> {

    private static final Pattern PATTERN = Pattern.compile("^(\\d+)(?:\\.(\\d+))?(?:\\.(\\d+))?$");

    /** 版本 0.0.0，用于占位或“无最低版本要求”。 */
    public static final Version ZERO = new Version(0, 0, 0);

    private final int major;
    private final int minor;
    private final int patch;

    private Version(int major, int minor, int patch) {
        this.major = major;
        this.minor = minor;
        this.patch = patch;
    }

    /**
     * 解析版本文本。
     *
     * @param text 形如 {@code "1"}、{@code "1.2"}、{@code "1.2.3"} 的文本，前后空白会被忽略
     * @return 解析后的版本对象
     * @throws IllegalArgumentException 文本为空、含非数字字符或段数为 0 或超过 3 时抛出
     */
    public static Version parse(String text) {
        if (text == null) {
            throw new IllegalArgumentException("version text must not be null");
        }
        String trimmed = text.trim();
        Matcher matcher = PATTERN.matcher(trimmed);
        if (!matcher.matches()) {
            throw new IllegalArgumentException("invalid version: '" + text + "'");
        }
        int major = Integer.parseInt(matcher.group(1));
        int minor = matcher.group(2) == null ? 0 : Integer.parseInt(matcher.group(2));
        int patch = matcher.group(3) == null ? 0 : Integer.parseInt(matcher.group(3));
        return new Version(major, minor, patch);
    }

    /**
     * 直接构造版本号。
     *
     * @param major 主版本号，不得为负
     * @param minor 次版本号，不得为负
     * @param patch 修订号，不得为负
     * @return 版本对象
     * @throws IllegalArgumentException 任一段为负数时抛出
     */
    public static Version of(int major, int minor, int patch) {
        if (major < 0 || minor < 0 || patch < 0) {
            throw new IllegalArgumentException("version segments must not be negative");
        }
        return new Version(major, minor, patch);
    }

    /**
     * 主版本号。
     *
     * @return 主版本号
     */
    public int major() {
        return major;
    }

    /**
     * 次版本号。
     *
     * @return 次版本号
     */
    public int minor() {
        return minor;
    }

    /**
     * 修订号。
     *
     * @return 修订号
     */
    public int patch() {
        return patch;
    }

    /**
     * 判断当前版本是否不低于给定版本，常用于“依赖最低版本”校验。
     *
     * @param other 需要满足的最低版本，不得为 {@code null}
     * @return 当前版本 {@code >= other} 时返回 {@code true}
     */
    public boolean isAtLeast(Version other) {
        Objects.requireNonNull(other, "other");
        return compareTo(other) >= 0;
    }

    @Override
    public int compareTo(Version other) {
        Objects.requireNonNull(other, "other");
        int result = Integer.compare(major, other.major);
        if (result != 0) {
            return result;
        }
        result = Integer.compare(minor, other.minor);
        if (result != 0) {
            return result;
        }
        return Integer.compare(patch, other.patch);
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (!(obj instanceof Version other)) {
            return false;
        }
        return major == other.major && minor == other.minor && patch == other.patch;
    }

    @Override
    public int hashCode() {
        return Objects.hash(major, minor, patch);
    }

    @Override
    public String toString() {
        return major + "." + minor + "." + patch;
    }
}
