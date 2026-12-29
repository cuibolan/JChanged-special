package com.changedspecial.core.internal.loading;

import com.changedspecial.api.ModEntrypoint;
import com.changedspecial.api.ModMetadata;
import com.changedspecial.loader.spi.ModInstantiator;
import com.changedspecial.loader.spi.ModLoadException;
import com.changedspecial.loader.spi.ModSource;

import java.lang.reflect.InvocationTargetException;
import java.util.ArrayList;
import java.util.List;
import java.util.ServiceConfigurationError;
import java.util.ServiceLoader;

/**
 * 默认入口点实例化策略。
 *
 * <p>优先级：
 * <ol>
 *   <li>元数据声明了 {@code entrypoint}：按全限定名在模组类加载器里查找并调用无参构造</li>
 *   <li>未声明：按 {@link ModEntrypoint} 做 {@code ServiceLoader} 查找，必须有且仅有一个实现</li>
 * </ol>
 *
 * <p>核心内部实现，不属于模组 API。
 */
public final class ServiceLoaderModInstantiator implements ModInstantiator {

    @Override
    public ModEntrypoint instantiate(ModSource source, ModMetadata metadata) throws ModLoadException {
        ClassLoader loader = source.classLoader();
        if (!metadata.entrypoint().isBlank()) {
            return instantiateNamed(source, metadata, loader);
        }
        return instantiateFromServices(source, metadata, loader);
    }

    private static ModEntrypoint instantiateNamed(ModSource source, ModMetadata metadata, ClassLoader loader)
            throws ModLoadException {
        Class<?> type;
        try {
            type = Class.forName(metadata.entrypoint(), true, loader);
        } catch (ClassNotFoundException e) {
            throw new ModLoadException(metadata.id(), "entrypoint class not found: " + metadata.entrypoint(), e);
        }
        if (!ModEntrypoint.class.isAssignableFrom(type)) {
            throw new ModLoadException(metadata.id(), "entrypoint does not implement ModEntrypoint: "
                    + metadata.entrypoint());
        }
        return newInstance(source, metadata, type);
    }

    private static ModEntrypoint instantiateFromServices(ModSource source, ModMetadata metadata, ClassLoader loader)
            throws ModLoadException {
        List<ModEntrypoint> found = new ArrayList<>();
        try {
            for (ModEntrypoint entrypoint : ServiceLoader.load(ModEntrypoint.class, loader)) {
                found.add(entrypoint);
            }
        } catch (ServiceConfigurationError e) {
            throw new ModLoadException(metadata.id(), "invalid META-INF/services declaration in "
                    + source.displayName(), e);
        } catch (RuntimeException e) {
            throw new ModLoadException(metadata.id(), "service loader failed for " + source.displayName(), e);
        }
        if (found.isEmpty()) {
            throw new ModLoadException(metadata.id(), "no ModEntrypoint declared in " + source.displayName()
                    + " (neither 'entrypoint' metadata nor META-INF/services)");
        }
        if (found.size() > 1) {
            throw new ModLoadException(metadata.id(), "multiple ModEntrypoint declared in " + source.displayName()
                    + "; declare 'entrypoint' in mod.json to pick one");
        }
        return found.get(0);
    }

    private static ModEntrypoint newInstance(ModSource source, ModMetadata metadata, Class<?> type)
            throws ModLoadException {
        try {
            Object instance = type.getDeclaredConstructor().newInstance();
            return (ModEntrypoint) instance;
        } catch (NoSuchMethodException e) {
            throw new ModLoadException(metadata.id(), "entrypoint has no public no-arg constructor: "
                    + type.getName(), e);
        } catch (InvocationTargetException e) {
            throw new ModLoadException(metadata.id(), "entrypoint constructor threw: " + type.getName(),
                    e.getCause() == null ? e : e.getCause());
        } catch (InstantiationException | IllegalAccessException e) {
            throw new ModLoadException(metadata.id(), "cannot instantiate entrypoint: " + type.getName(), e);
        } catch (RuntimeException e) {
            throw new ModLoadException(metadata.id(), "cannot instantiate entrypoint: " + type.getName(), e);
        } catch (LinkageError e) {
            throw new ModLoadException(metadata.id(), "entrypoint failed to link: " + type.getName(), e);
        }
    }

    /** 占位类型：{@code ServiceLoader} 抛出的配置错误继承自 {@link Error}，此处只用于统一捕获签名。 */
    private static final class ServiceConfigurationErrorWrapper extends RuntimeException {
        private static final long serialVersionUID = 1L;
    }
}
