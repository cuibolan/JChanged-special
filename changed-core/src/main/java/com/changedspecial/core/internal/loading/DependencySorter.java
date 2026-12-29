package com.changedspecial.core.internal.loading;

import com.changedspecial.api.ModDependency;
import com.changedspecial.api.ModMetadata;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 模组依赖排序（原型级）。
 *
 * <p>规则：
 * <ul>
 *   <li>重复 id：保留先出现者，后者计入失败，避免同名模组覆盖彼此</li>
 *   <li>必需依赖缺失、依赖已判定失败、依赖版本低于要求：该模组计入失败</li>
 *   <li>可选依赖缺失或版本不足：忽略，不影响加载</li>
 *   <li>存在环：环内所有模组计入失败，并给出具体环成员</li>
 * </ul>
 *
 * <p>排序使用稳定的 Kahn 算法：入度为 0 的候选按发现顺序取用，因此同样的输入永远得到同样的顺序。
 *
 * <p>核心内部实现，不属于模组 API。
 */
public final class DependencySorter {

    private DependencySorter() {
    }

    /**
     * 对候选模组做依赖排序。
     *
     * @param candidates 已解析元数据的候选模组，顺序即发现顺序
     * @return 排序结果
     */
    public static SortResult sort(List<ModMetadata> candidates) {
        Map<String, ModMetadata> byId = new LinkedHashMap<>();
        Map<String, String> failures = new LinkedHashMap<>();
        for (ModMetadata metadata : candidates) {
            if (byId.containsKey(metadata.id())) {
                // 重复 id 由加载器单独标记失败（第二个来源被忽略），排序阶段只保留先出现者。
                continue;
            }
            byId.put(metadata.id(), metadata);
        }

        Set<String> valid = new LinkedHashSet<>();
        for (ModMetadata metadata : byId.values()) {
            String problem = validateDependencies(metadata, byId, failures);
            if (problem == null) {
                valid.add(metadata.id());
            } else {
                failures.putIfAbsent(metadata.id(), problem);
            }
        }

        Map<String, Integer> indegree = new LinkedHashMap<>();
        Map<String, List<String>> dependents = new LinkedHashMap<>();
        for (String id : valid) {
            indegree.put(id, 0);
            dependents.put(id, new ArrayList<>());
        }
        for (String id : valid) {
            for (ModDependency dependency : byId.get(id).requiredDependencies()) {
                if (!valid.contains(dependency.id())) {
                    continue;
                }
                indegree.merge(id, 1, Integer::sum);
                dependents.get(dependency.id()).add(id);
            }
        }

        Deque<String> ready = new ArrayDeque<>();
        for (String id : valid) {
            if (indegree.get(id) == 0) {
                ready.add(id);
            }
        }

        List<ModMetadata> ordered = new ArrayList<>();
        while (!ready.isEmpty()) {
            String id = ready.poll();
            ordered.add(byId.get(id));
            for (String dependent : dependents.get(id)) {
                int remaining = indegree.merge(dependent, -1, Integer::sum);
                if (remaining == 0) {
                    ready.add(dependent);
                }
            }
        }

        if (ordered.size() < valid.size()) {
            List<String> cycle = new ArrayList<>();
            for (String id : valid) {
                if (indegree.get(id) > 0) {
                    cycle.add(id);
                }
            }
            String message = "dependency cycle involving " + cycle;
            for (String id : cycle) {
                failures.put(id, message);
            }
        }

        return new SortResult(ordered, failures);
    }

    private static String validateDependencies(ModMetadata metadata, Map<String, ModMetadata> byId,
                                               Map<String, String> failures) {
        for (ModDependency dependency : metadata.requiredDependencies()) {
            ModMetadata target = byId.get(dependency.id());
            if (target == null) {
                return "missing required dependency '" + dependency.id() + "'";
            }
            if (failures.containsKey(dependency.id())) {
                return "required dependency '" + dependency.id() + "' failed to resolve";
            }
            if (!target.version().isAtLeast(dependency.minVersion())) {
                return "dependency '" + dependency.id() + "' version " + target.version()
                        + " is below required " + dependency.minVersion();
            }
        }
        return null;
    }
}
