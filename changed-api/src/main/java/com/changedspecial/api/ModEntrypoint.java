package com.changedspecial.api;

/**
 * 模组入口点。
 *
 * <p>加载器按依赖顺序实例化并调用 {@link #onLoad(ModContext)}；调用成功才把该模组标记为
 * {@link ModState#INITIALIZED}，失败则标记为 {@link ModState#FAILED} 并继续加载其余模组。
 *
 * <p>实现类建议同时标注 {@link Mod}，让加载器能交叉校验入口与 {@code mod.json} 是否匹配。
 */
public interface ModEntrypoint {

    /**
     * 模组加载回调，在此注册事件监听、资源提供者等一切模组能力。
     *
     * @param context 模组上下文，提供元数据、日志、事件总线与资源访问
     * @throws Exception 任何异常都会让该模组判定为加载失败
     */
    default void onLoad(ModContext context) throws Exception {
    }

    /**
     * 模组卸载回调，用于释放外部资源。
     *
     * <p>抛出异常只会被记录，不影响其余模组的卸载流程。
     *
     * @param context 模组上下文
     * @throws Exception 卸载失败原因
     */
    default void onUnload(ModContext context) throws Exception {
    }
}
