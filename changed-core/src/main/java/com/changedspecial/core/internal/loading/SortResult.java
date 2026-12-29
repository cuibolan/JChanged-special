package com.changedspecial.core.internal.loading;

import com.changedspecial.api.ModMetadata;

import java.util.List;
import java.util.Map;

/**
 * 依赖排序结果。
 *
 * <p>{@link #ordered()} 只包含可以继续加载的模组，顺序满足“被依赖者在前”；
 * {@link #failures()} 里的模组不应再尝试初始化，原因按模组标识给出。
 *
 * <p>核心内部实现，不属于模组 API。
 *
 * @param ordered  按依赖顺序排列的模组
 * @param failures 模组标识到失败原因的映射
 */
public record SortResult(List<ModMetadata> ordered, Map<String, String> failures) {

    /**
     * 规范化字段，避免外部修改。
     *
     * @param ordered  按依赖顺序排列的模组
     * @param failures 模组标识到失败原因的映射
     */
    public SortResult {
        ordered = List.copyOf(ordered);
        failures = Map.copyOf(failures);
    }
}
