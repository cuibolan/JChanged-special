package com.changedspecial.loader.spi;

import java.io.IOException;
import java.io.InputStream;

/**
 * 一个待加载的模组来源（目录或 jar 包）。
 *
 * <p>来源只负责“打开自己的能力”：读取包内文件、提供类加载器、关闭释放句柄。
 * 元数据解析、版本校验、实例化策略分别由 {@link ModMetadataReader}、
 * {@link ModInstantiator} 与运行时负责，便于替换实现而不动调用方。
 */
public interface ModSource extends AutoCloseable {

    /** 模组包内元数据文件名，固定在包的根目录。 */
    String METADATA_FILE = "mod.json";

    /**
     * 人类可读的来源描述，用于日志与错误信息。
     *
     * @return 描述文本，例如目录名或 jar 文件名
     */
    String displayName();

    /**
     * 打开模组包内的相对路径文件。
     *
     * @param relativePath 相对包根的路径，使用 {@code /} 分隔
     * @return 输入流，调用方负责关闭
     * @throws IOException 文件不存在或读取失败时抛出；实现应把“不存在”也表现为 {@link IOException}
     */
    InputStream openFile(String relativePath) throws IOException;

    /**
     * 返回该模组专属的类加载器，同一来源重复调用应返回同一实例。
     *
     * @return 类加载器
     * @throws ModLoadException 无法构建类加载器时抛出
     */
    ClassLoader classLoader() throws ModLoadException;

    /**
     * 释放底层句柄，幂等。
     */
    @Override
    void close();
}
