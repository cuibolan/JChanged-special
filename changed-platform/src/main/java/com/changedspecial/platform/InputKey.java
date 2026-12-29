package com.changedspecial.platform;

/**
 * 与具体键盘布局解耦的输入键。
 *
 * <p>这是引擎内部的语义键，不是键盘扫描码：后端负责把物理按键映射到这些语义键，
 * 这样以后对接 RGSS2 的 {@code Input} 常量时只需要改一张映射表。
 */
public enum InputKey {

    /** 上。 */
    UP,
    /** 下。 */
    DOWN,
    /** 左。 */
    LEFT,
    /** 右。 */
    RIGHT,
    /** 确认键（RGSS 的 C 键）。 */
    CONFIRM,
    /** 取消键（RGSS 的 B 键）。 */
    CANCEL,
    /** 疾跑键（VX 中是 Shift，踩坑清单里的重点项）。 */
    DASH,
    /** 菜单键。 */
    MENU
}
