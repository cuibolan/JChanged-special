package com.changedspecial.core.internal.resource.rpgmard;

import com.sun.jna.Library;
import com.sun.jna.NativeLong;
import com.sun.jna.Pointer;
import com.sun.jna.Structure;

/**
 * rpgmard C 库（rpgm-archive-decrypter，WTFPL）的 JNA 映射。
 *
 * <p>仅映射本机解包所需的原地解密接口；加密 / 流式回调接口暂未暴露。函数签名与字段顺序
 * 严格对应上游 `rpgmard/rpgmard.h`，结构体内存布局改动需同步核对头文件。
 *
 * <p>核心内部实现，不属于模组 API。
 */
interface RpgmardLibrary extends Library {

    /** 成功状态码，对应 `RPGMARD_STATUS_OK`。 */
    int STATUS_OK = 0;

    /**
     * 归档条目 FFI 结构：`path`/`data` 分别指向 `path_len`/`data_len` 字节，
     * 指针指向解密归档缓冲，条目取出后须立即复制到 Java 侧。
     */
    @Structure.FieldOrder({"path", "pathLen", "data", "dataLen"})
    final class ArchiveEntry extends Structure {

        /** 条目路径字节指针（指向归档缓冲）。 */
        public Pointer path;

        /** 路径字节数。 */
        public NativeLong pathLen;

        /** 条目内容字节指针（指向归档缓冲）。 */
        public Pointer data;

        /** 内容字节数。 */
        public NativeLong dataLen;
    }

    /**
     * 取状态码的可读描述。
     *
     * @param status 状态码
     * @return 静态 NUL 结尾字符串
     */
    String rpgmard_status_message(int status);

    /**
     * 校验归档条目路径语法是否安全。
     *
     * @param path 路径字节
     * @param len  路径字节数
     * @return 安全返回 {@code true}
     */
    boolean rpgmard_entry_path_is_safe(Pointer path, NativeLong len);

    /**
     * 初始化解密器存储（调用方持有 64 字节状态，无堆分配、无释放函数）。
     *
     * @param out 解密器状态指针
     * @return 状态码
     */
    int rpgmard_decrypter_init(Pointer out);

    /**
     * 校验归档并在原地开始解密；缓冲须在解密器使用期间保持有效、不被别名改写。
     *
     * @param decrypter 解密器状态
     * @param data      归档可写缓冲
     * @param dataLen   缓冲长度
     * @return 状态码
     */
    int rpgmard_decrypter_start(Pointer decrypter, Pointer data, NativeLong dataLen);

    /**
     * 剩余可取条目数。
     *
     * @param decrypter 解密器状态
     * @return 剩余条目数
     */
    NativeLong rpgmard_decrypter_entries_left(Pointer decrypter);

    /**
     * 取下一条解密条目；耗尽时返回 {@code false}，条目指针仍指向归档缓冲。
     *
     * @param decrypter 解密器状态
     * @param outEntry  输出条目结构
     * @return 取到条目返回 {@code true}
     */
    boolean rpgmard_decrypter_next_entry(Pointer decrypter, ArchiveEntry outEntry);
}
