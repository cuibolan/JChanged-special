package com.changedspecial.api;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 标记模组入口类。
 *
 * <p>被标注的类必须实现 {@link ModEntrypoint}，且 {@link #id()} 必须与该模组
 * {@code mod.json} 中声明的 {@code id} 完全一致；不一致时加载器会直接判定该模组加载失败，
 * 避免“jar 被复制错位”这类静默问题。
 *
 * <p>标注只是声明，不是发现机制：加载器优先使用元数据里的 {@code entrypoint} 类名，
 * 未声明时才按 {@link ModEntrypoint} 做 {@code ServiceLoader} 查找。
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
public @interface Mod {

    /**
     * 模组唯一标识，必须与 {@code mod.json} 的 {@code id} 一致。
     *
     * @return 模组标识
     */
    String id();
}
