package com.changedspecial.platform;

import java.io.IOException;
import java.nio.file.Path;

/**
 * 存储路径子系统。
 *
 * <p>所有路径都必须来自本接口，禁止核心代码自己拼 {@code %APPDATA%} 或 {@code ~/.local/share}：
 * 这样三端目录规范集中在一处，存档迁移与打包后的行为一致。
 */
public interface Storage {

    /**
     * 存档目录，按平台规范放在用户数据区。
     *
     * @return 存档目录路径，可能尚不存在
     */
    Path saveDirectory();

    /**
     * 配置目录，用于存放 {@code config.json} 等本机设置。
     *
     * @return 配置目录路径，可能尚不存在
     */
    Path configDirectory();

    /**
     * 模组目录。
     *
     * @return 模组目录路径，可能尚不存在
     */
    Path modDirectory();

    /**
     * 已导入的授权资源目录。
     *
     * <p>由资源导入器从用户指定的安装目录解包写入；模组不直接访问本目录，
     * 只能经由 {@code ResourceManager} 读取其中已索引的资源。
     *
     * @return 资源目录路径，可能尚不存在
     */
    Path assetDirectory();

    /**
     * 确保上述目录存在。
     *
     * @throws IOException 创建失败时抛出
     */
    void ensureDirectories() throws IOException;
}
