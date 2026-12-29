package com.changedspecial.api;

/**
 * 事件订阅凭据。
 *
 * <p>{@link #close()} 是幂等的：重复关闭不会抛异常，也不会影响其他订阅。
 * 模组卸载时应当关闭自己创建的订阅。
 */
public interface Subscription extends AutoCloseable {

    /**
     * 取消订阅，幂等。
     */
    @Override
    void close();

    /**
     * 订阅是否仍然有效。
     *
     * @return 尚未关闭且未被总线回收时返回 {@code true}
     */
    boolean isActive();
}
