package com.changedspecial.api;

/**
 * 模组 API 的版本常量与兼容规则。
 *
 * <p>{@link #CURRENT} 是当前运行时提供的 API 版本（语义版本中的主版本号）。模组在元数据里声明
 * 自己编译所针对的 {@code apiVersion}，运行时只接受 {@link #MIN_SUPPORTED} 到 {@link #CURRENT}
 * 闭区间内的声明，其余一律判定为不兼容并拒绝加载。
 *
 * <p>升级约定：删改既有公开 API 必须递增 {@link #CURRENT}；只新增方法视为兼容，可不递增。
 */
public final class ApiVersion {

    /** 当前运行时提供的模组 API 版本，与项目的 {@code apiVersion = 1} 保持一致。 */
    public static final int CURRENT = 1;

    /** 运行时仍然接受的最低模组 API 版本。 */
    public static final int MIN_SUPPORTED = 1;

    private ApiVersion() {
    }

    /**
     * 判断模组声明的 {@code apiVersion} 是否被当前运行时接受。
     *
     * @param declared 模组元数据中声明的 API 版本
     * @return 处于 {@link #MIN_SUPPORTED} 到 {@link #CURRENT} 闭区间时返回 {@code true}
     */
    public static boolean isCompatible(int declared) {
        return declared >= MIN_SUPPORTED && declared <= CURRENT;
    }
}
