package com.changedspecial.api;

/**
 * 传给模组的运行时上下文。
 *
 * <p>这是模组能触碰到的全部运行时能力入口：元数据、日志、事件总线、资源访问。
 * 模组拿不到核心内部实现类，只能通过这里的接口工作。
 */
public interface ModContext {

    /**
     * 当前模组的元数据。
     *
     * @return 元数据，永不返回 {@code null}
     */
    ModMetadata metadata();

    /**
     * 带模组标识前缀的日志器。
     *
     * @return 日志器，永不返回 {@code null}
     */
    ModLogger logger();

    /**
     * 全局事件总线，模组在此订阅和发布事件。
     *
     * @return 事件总线，永不返回 {@code null}
     */
    EventBus events();

    /**
     * 资源访问入口，用于按命名空间读取已注册资源。
     *
     * @return 资源管理器，永不返回 {@code null}
     */
    ResourceManager resources();
}
