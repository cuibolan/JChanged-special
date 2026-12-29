package com.changedspecial.api;

import java.util.Objects;

/**
 * 一条模组依赖声明。
 *
 * <p>原型阶段只做“存在性 + 最低版本”校验，不处理版本区间、互斥依赖与冲突自动求解。
 *
 * @param id         被依赖模组的标识
 * @param minVersion 允许的最低版本，未知时使用 {@link Version#ZERO}
 * @param optional   为 {@code true} 表示缺失该模组时只记录告警，不阻止加载
 */
public record ModDependency(String id, Version minVersion, boolean optional) {

    /**
     * 校验并规范化依赖声明的各字段。
     *
     * @param id         被依赖模组的标识
     * @param minVersion 允许的最低版本
     * @param optional   为 {@code true} 表示缺失时不阻止加载
     * @throws IllegalArgumentException 标识为空或格式非法时抛出
     * @throws NullPointerException     标识或最低版本为 {@code null} 时抛出
     */
    public ModDependency {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(minVersion, "minVersion");
        if (!ModMetadata.isValidId(id)) {
            throw new IllegalArgumentException("invalid dependency id: '" + id + "'");
        }
    }

    /**
     * 创建“任意版本均可”的必需依赖。
     *
     * @param id 被依赖模组标识
     * @return 依赖声明
     */
    public static ModDependency required(String id) {
        return new ModDependency(id, Version.ZERO, false);
    }

    /**
     * 创建带最低版本要求的必需依赖。
     *
     * @param id         被依赖模组标识
     * @param minVersion 最低版本
     * @return 依赖声明
     */
    public static ModDependency required(String id, Version minVersion) {
        return new ModDependency(id, minVersion, false);
    }

    /**
     * 创建可选依赖。
     *
     * @param id 被依赖模组标识
     * @return 依赖声明
     */
    public static ModDependency optional(String id) {
        return new ModDependency(id, Version.ZERO, true);
    }
}
