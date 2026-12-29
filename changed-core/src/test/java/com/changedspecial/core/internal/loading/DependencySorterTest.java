package com.changedspecial.core.internal.loading;

import com.changedspecial.api.ModDependency;
import com.changedspecial.api.ModMetadata;
import com.changedspecial.api.Version;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DependencySorterTest {

    private static ModMetadata mod(String id, String version, ModDependency... dependencies) {
        return new ModMetadata(id, id, Version.parse(version), 1, "", "", List.of(dependencies), "");
    }

    @Test
    @DisplayName("无依赖时保持发现顺序")
    void keepsDiscoveryOrderWithoutDependencies() {
        SortResult result = DependencySorter.sort(List.of(mod("a", "1.0.0"), mod("b", "1.0.0")));

        assertEquals(List.of("a", "b"), result.ordered().stream().map(ModMetadata::id).toList());
        assertTrue(result.failures().isEmpty());
    }

    @Test
    @DisplayName("被依赖者排在前，即使声明顺序相反")
    void placesDependenciesFirst() {
        SortResult result = DependencySorter.sort(List.of(
                mod("consumer", "1.0.0", ModDependency.required("base")),
                mod("base", "1.0.0")));

        assertEquals(List.of("base", "consumer"), result.ordered().stream().map(ModMetadata::id).toList());
    }

    @Test
    @DisplayName("三层依赖链正确排序")
    void sortsDeepChain() {
        SortResult result = DependencySorter.sort(List.of(
                mod("c", "1.0.0", ModDependency.required("b")),
                mod("b", "1.0.0", ModDependency.required("a")),
                mod("a", "1.0.0")));

        assertEquals(List.of("a", "b", "c"), result.ordered().stream().map(ModMetadata::id).toList());
    }

    @Test
    @DisplayName("必需依赖缺失时该模组失败，其余模组不受影响")
    void missingRequiredDependencyFailsOnlyThatMod() {
        SortResult result = DependencySorter.sort(List.of(
                mod("needy", "1.0.0", ModDependency.required("absent")),
                mod("independent", "1.0.0")));

        assertEquals(List.of("independent"), result.ordered().stream().map(ModMetadata::id).toList());
        assertTrue(result.failures().get("needy").contains("absent"));
    }

    @Test
    @DisplayName("依赖版本不足时失败并说明版本关系")
    void tooLowDependencyVersionFails() {
        SortResult result = DependencySorter.sort(List.of(
                mod("consumer", "1.0.0", ModDependency.required("base", Version.parse("2.0.0"))),
                mod("base", "1.5.0")));

        assertEquals(List.of("base"), result.ordered().stream().map(ModMetadata::id).toList());
        assertTrue(result.failures().get("consumer").contains("1.5.0"));
    }

    @Test
    @DisplayName("可选依赖缺失不阻止加载")
    void optionalDependencyMissingIsIgnored() {
        SortResult result = DependencySorter.sort(List.of(
                mod("solo", "1.0.0", ModDependency.optional("absent"))));

        assertEquals(1, result.ordered().size());
        assertTrue(result.failures().isEmpty());
    }

    @Test
    @DisplayName("循环依赖时环内模组全部失败")
    void cycleFailsAllParticipants() {
        SortResult result = DependencySorter.sort(List.of(
                mod("x", "1.0.0", ModDependency.required("y")),
                mod("y", "1.0.0", ModDependency.required("x"))));

        assertTrue(result.ordered().isEmpty());
        assertTrue(result.failures().containsKey("x"));
        assertTrue(result.failures().containsKey("y"));
        assertTrue(result.failures().get("x").contains("cycle"));
    }

    @Test
    @DisplayName("重复 id 只保留先出现者，排序阶段不额外标记失败")
    void duplicateIdsKeepFirstOnly() {
        SortResult result = DependencySorter.sort(List.of(
                mod("dup", "1.0.0"),
                mod("dup", "2.0.0")));

        assertEquals(1, result.ordered().size());
        assertEquals("1.0.0", result.ordered().get(0).version().toString());
        assertFalse(result.failures().containsKey("dup"));
    }
}
