package com.changedspecial.api;

/**
 * 模组在运行时的状态。
 *
 * <p>状态只前进不后退，唯一例外是 {@link #FAILED}：加载或初始化失败后该模组立即进入失败态，
 * 不会再次尝试（原型不做热重载）。
 */
public enum ModState {

    /** 已发现元数据，尚未实例化入口类。 */
    DISCOVERED,

    /** 入口类已实例化且 {@code onLoad} 执行成功。 */
    INITIALIZED,

    /** 加载或初始化过程中失败，已记录原因。 */
    FAILED,

    /** 已执行 {@code onUnload}，不再接收事件。 */
    UNLOADED
}
