package com.changedspecial.api;

import java.util.Optional;

/**
 * 已加载模组的只读视图，供宿主界面或其他模组查询加载结果。
 *
 * <p>不暴露模组的类加载器与入口类实例细节：其他模组只能看到标识、元数据和状态。
 */
public interface ModContainer {

    /**
     * 模组标识。
     *
     * @return 与 {@link #metadata()} 中 {@code id} 相同
     */
    String id();

    /**
     * 模组元数据。
     *
     * @return 元数据
     */
    ModMetadata metadata();

    /**
     * 当前状态。
     *
     * @return 状态
     */
    ModState state();

    /**
     * 入口类实例，仅在实例化成功后存在。
     *
     * @return 已实例化的入口点；失败或尚未实例化时为空
     */
    Optional<ModEntrypoint> entrypoint();

    /**
     * 加载失败时的原因。
     *
     * @return 失败原因；未失败时为空
     */
    Optional<Throwable> failure();
}
