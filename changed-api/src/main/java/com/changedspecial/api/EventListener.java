package com.changedspecial.api;

/**
 * 事件监听器。
 *
 * <p>监听器抛出的异常会被事件总线捕获并记录，不会中断同一次广播中的其他监听器。
 *
 * @param <T> 监听的事件类型
 */
@FunctionalInterface
public interface EventListener<T> {

    /**
     * 处理事件。
     *
     * @param event 事件对象
     * @throws Exception 处理失败原因，由总线记录
     */
    void onEvent(T event) throws Exception;
}
