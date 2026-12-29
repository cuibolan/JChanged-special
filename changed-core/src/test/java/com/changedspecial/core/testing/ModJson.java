package com.changedspecial.core.testing;

/**
 * 测试用 {@code mod.json} 文本生成器。
 *
 * <p>用文本拼装而不是引入序列化库，保证测试断言的是真实的 JSON 解析路径。
 */
public final class ModJson {

    private ModJson() {
    }

    /**
     * 生成最小可用的 {@code mod.json}。
     *
     * @param id         模组标识
     * @param version    版本文本
     * @param apiVersion API 版本
     * @param entrypoint 入口类全限定名，可为空串
     * @return JSON 文本
     */
    public static String minimal(String id, String version, int apiVersion, String entrypoint) {
        return """
                {"id":"%s","version":"%s","apiVersion":%d,"entrypoint":"%s"}
                """.formatted(id, version, apiVersion, entrypoint);
    }

    /**
     * 生成带依赖列表的 {@code mod.json}。
     *
     * @param id         模组标识
     * @param version    版本文本
     * @param apiVersion API 版本
     * @param entrypoint 入口类全限定名
     * @param deps       JSON 形式的依赖数组内容，例如 {@code {"id":"a"}}
     * @return JSON 文本
     */
    public static String withDependencies(String id, String version, int apiVersion, String entrypoint,
                                          String... deps) {
        StringBuilder builder = new StringBuilder();
        builder.append("{\"id\":\"").append(id)
                .append("\",\"version\":\"").append(version)
                .append("\",\"apiVersion\":").append(apiVersion)
                .append(",\"entrypoint\":\"").append(entrypoint)
                .append("\",\"dependencies\":[");
        for (int i = 0; i < deps.length; i++) {
            if (i > 0) {
                builder.append(',');
            }
            builder.append(deps[i]);
        }
        builder.append("]}");
        return builder.toString();
    }
}
