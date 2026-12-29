# changed-special-runtime（Java 17 原型）

用 Java 重写《Changed - Special》模组运行时的**可模组化原型**。当前阶段只做运行时基座：
模组发现、元数据、依赖排序、生命周期、事件总线、资源命名空间、帧循环与平台抽象。

**不含任何原版素材**：仓库里没有 Changed Special 的图片、音频、脚本、地图或数据文件；
示例模组只带一段占位文本。拿到授权后，才通过资源层接入真实素材。

## 模块

| 模块 | 职责 | 谁能依赖它 |
| --- | --- | --- |
| `changed-api` | 模组面向的稳定 API：`@Mod`、`ModEntrypoint`、`ModContext`、事件、资源定位、语义版本 | 模组、core、game |
| `changed-loader-spi` | 加载器 SPI：`ModSource`、`ModLocator`、`ModMetadataReader`、`ModInstantiator` | core、game |
| `changed-platform` | 平台抽象：`Graphics`、`Input`、`Audio`、`Storage`、`PlatformBackend` | core、desktop、game |
| `changed-core` | 私有运行时：JSON 元数据解析、依赖排序、加载流水线、事件总线、资源管理、帧循环 | game（模组不可见） |
| `changed-desktop` | 桌面后端。当前为无头实现，libGDX / LWJGL3 后端后续接入同一套 SPI | game（运行时） |
| `changed-game` | 宿主入口：后端发现、模组加载、固定帧数运行、干净退出 | — |
| `mods/example-mod` | 示例模组，只依赖 `changed-api` | — |

## 硬性约束

- Java 17，Gradle 多模块（wrapper 8.11.1）
- 模组只能看到 `changed-api`；`changed-core` 的内部实现（`com.changedspecial.core.internal.*`）不对模组开放
- API 语义版本 `apiVersion = 1`，运行时只接受 `[1, 1]` 区间的声明
- 所有公共 API 带 Javadoc，`gradlew javadoc` 在严格 doclint（含缺失检查）下零警告
- 不做热重载、不做沙盒隔离
- 先写测试再实现，`./gradlew build` 必须全绿

## 常用命令

```bash
./gradlew build                     # 编译 + 全部单元测试 + 打包
./gradlew javadoc                   # 严格 doclint 校验公共 API 注释
./gradlew :changed-game:installMods # 把示例模组 jar 放进 changed-game/build/mods
./gradlew :changed-game:run --args="--mods=<dir> --ticks=120"
```

宿主参数：`--mods=<dir>` 指定模组目录，`--ticks=<n>` 指定运行帧数（默认 60），`--help` 查看用法。

## 加载流水线

```
locate → 解析 mod.json → apiVersion 门禁 → 依赖排序（Kahn，含环检测）
→ 依赖健康检查 → 实例化入口 → @Mod id 一致性校验 → 注册资源命名空间
→ onLoad → 广播 ModLoadedEvent / ModFailedEvent
```

失败隔离：任一模组失败只标记该模组，依赖它的模组因“依赖未初始化”连带失败，整机启动继续。
卸载按加载逆序执行，调用 `onUnload` 并释放类加载器。

## 平台与三端约定

- 路径全部来自 `Storage`，不在业务代码里拼 `%APPDATA%` / `~/.local/share`：
  Windows `%APPDATA%\ChangedJava`，macOS `~/Library/Application Support/ChangedJava`，
  Linux `${XDG_DATA_HOME:-~/.local/share}/ChangedJava`
- 资源统一 `namespace:path`，路径全小写、禁用 `..` 与空段，避免大小写敏感文件系统上的“Windows 能跑、Linux 找不到”
- 平台后端通过 `META-INF/services` 发现，当前提供 `headless`（无窗口、无音频设备，可在 CI 跑完整流程）

## 文档

- [架构说明](docs/architecture.md)：模块依赖、可见性边界、加载流水线、事件/资源/平台模型。
- [RGSS2 兼容性检查清单](docs/rgss2-compatibility-checklist.md)：参考实现边界、已知坑点、桥接路线与待观测行为。

## 后续

1. `changed-desktop` 接入 libGDX（或 LWJGL3），实现真实图形/输入/音频
2. 占位素材驱动的原型玩法：瓦片地图、实体移动、碰撞、事件触发、文本框 UI、存档
3. 按 [兼容性清单](docs/rgss2-compatibility-checklist.md) 持续回填行为观察记录
4. 授权到位后再接资源解码与真实素材，替换占位实现

## 许可与免责

- 本仓库以 **MIT** 许可证发布，见 [LICENSE](LICENSE)。
- 仓库仅包含自研原型代码、占位文本与测试用例，**不包含** Changed Special 及其任何第三方游戏的原始图片、音频、脚本、地图或数据文件。
- 本项目是非官方的技术研究原型，与游戏原作及其发行方没有关联；真实素材接入须在取得相应授权后进行。
