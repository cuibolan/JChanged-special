package com.changedspecial.api.event;

/**
 * 所有运行时事件的根标记接口。
 *
 * <p>事件对象约定为不可变值：需要携带状态时用 {@code record} 实现本接口，
 * 避免监听器之间互相影响。
 */
public interface GameEvent {

    /**
     * 事件的可读名称，默认取实现类的简单类名。
     *
     * @return 事件名称
     */
    default String eventName() {
        String simpleName = getClass().getSimpleName();
        return simpleName.isEmpty() ? getClass().getName() : simpleName;
    }
}
