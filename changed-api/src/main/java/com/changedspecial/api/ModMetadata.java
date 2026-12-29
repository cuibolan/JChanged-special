package com.changedspecial.api;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * 模组元数据，来自模组包内的 {@code mod.json}。
 *
 * <p>字段取值在构造时一次性校验并规范化：{@code name}、{@code description}、{@code author}
 * 缺省时回退为 {@code id} 与空串，{@code dependencies} 复制为不可变列表。
 *
 * @param id           模组唯一标识，正则 {@code [a-z][a-z0-9_-]*}
 * @param name         展示名，缺省回退为 {@code id}
 * @param version      模组自身版本
 * @param apiVersion   模组编译所针对的模组 API 版本，见 {@link ApiVersion}
 * @param description  描述文本，缺省为空串
 * @param author       作者文本，缺省为空串
 * @param dependencies 依赖声明列表，缺省为空列表
 * @param entrypoint   入口类全限定名；为空表示按 {@code ServiceLoader} 查找
 */
public record ModMetadata(
        String id,
        String name,
        Version version,
        int apiVersion,
        String description,
        String author,
        List<ModDependency> dependencies,
        String entrypoint) {

    private static final Pattern ID_PATTERN = Pattern.compile("^[a-z][a-z0-9_-]*$");

    /**
     * 校验并规范化元数据字段。
     *
     * @param id           模组唯一标识
     * @param name         展示名，缺省回退为 {@code id}
     * @param version      模组自身版本
     * @param apiVersion   模组编译所针对的模组 API 版本
     * @param description  描述文本
     * @param author       作者文本
     * @param dependencies 依赖声明列表
     * @param entrypoint   入口类全限定名
     * @throws IllegalArgumentException 标识非法、版本为空或 API 版本小于 1 时抛出
     */
    public ModMetadata {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(version, "version");
        if (!isValidId(id)) {
            throw new IllegalArgumentException("invalid mod id: '" + id + "'");
        }
        if (apiVersion < 1) {
            throw new IllegalArgumentException("apiVersion must be >= 1, got " + apiVersion);
        }
        name = (name == null || name.isBlank()) ? id : name;
        description = description == null ? "" : description;
        author = author == null ? "" : author;
        entrypoint = entrypoint == null ? "" : entrypoint;
        dependencies = dependencies == null ? List.of() : List.copyOf(dependencies);
    }

    /**
     * 判断模组标识是否合法。
     *
     * @param id 待判断的标识
     * @return 匹配 {@code [a-z][a-z0-9_-]*} 时返回 {@code true}
     */
    public static boolean isValidId(String id) {
        return id != null && ID_PATTERN.matcher(id).matches();
    }

    /**
     * 创建只带最小字段的元数据，便于测试与示例。
     *
     * @param id         模组标识
     * @param version    模组版本
     * @param apiVersion API 版本
     * @return 元数据对象
     */
    public static ModMetadata of(String id, Version version, int apiVersion) {
        return new ModMetadata(id, id, version, apiVersion, "", "", List.of(), "");
    }

    /**
     * 返回所有必需依赖（过滤掉可选依赖）。
     *
     * @return 必需依赖列表，可能为空
     */
    public List<ModDependency> requiredDependencies() {
        List<ModDependency> required = new ArrayList<>();
        for (ModDependency dependency : dependencies) {
            if (!dependency.optional()) {
                required.add(dependency);
            }
        }
        return List.copyOf(required);
    }
}
