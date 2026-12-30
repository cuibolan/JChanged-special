# changed-special-runtime（Java 17 原型）

用 Java 重写《Changed - Special》模组运行时的**可模组化原型**。当前阶段包含两部分：

- **运行时基座**：模组发现、元数据、依赖排序、生命周期、事件总线、资源命名空间、帧循环与平台抽象；
- **占位原型场景**：固定 640×480 逻辑画面，17×13 瓦片网格地图、四向移动、墙体碰撞、踩事件格弹出文本框，全部用色块与占位文本绘制。

**不含任何原版素材**：仓库里没有 Changed Special 的图片、音频、脚本、地图或数据文件；
示例模组只带一个占位文本资源。拿到授权后，才通过资源层接入真实素材。

## 模块

| 模块 | 职责 | 谁能依赖它 |
| --- | --- | --- |
| `changed-api` | 模组面向的稳定 API：`@Mod`、`ModEntrypoint`、`ModContext`、事件、资源定位、语义版本 | 模组、loader-spi、core、game |
| `changed-loader-spi` | 加载器 SPI：`ModSource`、`ModLocator`、`ModMetadataReader`、`ModInstantiator` | core、game |
| `changed-platform` | 平台抽象：`Graphics`、`Input`、`Window`、`Audio`、`Storage`、`FilePicker`、`PlatformBackend` | core、desktop、game |
| `changed-core` | 私有运行时：JSON 元数据解析、依赖排序、加载流水线、事件总线、资源管理、帧循环 | game（模组不可见） |
| `changed-desktop` | 桌面后端：`headless` 无窗口/无音频设备（CI 与自动化测试），以及 `libgdx`（libGDX 1.12.1 / LWJGL3）窗口后端，二者实现同一套平台 SPI | game（运行时） |
| `changed-game` | 宿主入口：后端选择、模组加载、占位场景更新与绘制、按后端驱动帧循环、干净退出 | — |
| `mods/example-mod` | 示例模组，只依赖 `changed-api` | — |

## 硬性约束

- Java 17，Gradle 多模块（wrapper 8.11.1）
- 模组只能看到 `changed-api`；`changed-core` 的内部实现（`com.changedspecial.core.internal.*`）不对模组开放
- API 语义版本 `apiVersion = 1`，运行时只接受 `[1, 1]` 区间的声明
- 所有公共 API 带 Javadoc，`gradlew javadoc` 在严格 doclint（含缺失检查）下零警告
- 不做热重载、不做沙盒隔离
- 先写测试再实现，`./gradlew build` 必须全绿

## 常用命令

需要 JDK 17；Gradle 由 wrapper 提供，无需本地安装 Gradle。

- **Windows（cmd / PowerShell）**：用 `gradlew.bat`，不要写 `./gradlew`（`./` 是 bash 写法，cmd 不识别）。
- **macOS / Linux（bash / zsh）**：用 `./gradlew`。

```bash
# Windows
gradlew.bat build                     # 编译 + 全部单元测试 + 打包
gradlew.bat javadoc                   # 严格 doclint 校验公共 API 注释
gradlew.bat :changed-game:installMods # 把示例模组 jar 放进 changed-game/build/mods
gradlew.bat :changed-game:run --args="--backend=headless --ticks=120"
gradlew.bat :changed-game:run --args="--backend=gdx"

# macOS / Linux
./gradlew build
./gradlew :changed-game:run --args="--backend=headless --ticks=120"
```

宿主参数：`--backend=<headless|gdx>` 选择后端（默认 `headless`）；`--mods=<dir>` 指定模组目录；
`--install-dir=<dir>` 从指定 Changed 安装目录导入授权资源，未提供时检查是否已导入；
`--force-import` 忽略已有导入强制重新解包；
`--ticks=<n>` 无头后端运行帧数（默认 60，gdx 后端运行到关闭窗口为止）；`--help` 查看用法。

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
- 授权素材由资源导入器从用户本机安装目录解包到用户数据目录 `assets/`，清单记为 `import.json`；仓库与 Release 不打包任何原版素材；模组只能经 `ResourceManager` 只读访问，不接触文件系统
- RGSSAD 归档经 JNA 对接 rpgmard 原生库解码（当前仅 Windows），`rpgmard.dll` 外置定位、不入库不打包；非 Windows 或缺原生库时回退占位场景并给出清晰错误
- 后端实现同一套 SPI：`headless`（无窗口、无音频设备，可在 CI 跑完整流程）与 `libgdx`（libGDX 1.12.1 / LWJGL3 窗口、占位渲染，Windows/Linux/macOS 三端由 LWJGL3 原生库按平台选择）

## 文档

- [架构说明](docs/architecture.md)：模块依赖、可见性边界、加载流水线、事件/资源/平台模型。
- [RGSS2 兼容性检查清单](docs/rgss2-compatibility-checklist.md)：参考实现边界、已知坑点、桥接路线与待观测行为。

## 后续

1. gdx 后端补真实音频、位图纹理与文本排版；占位场景补存档、NPC 与更多事件类型
2. 按 [兼容性清单](docs/rgss2-compatibility-checklist.md) 持续回填行为观察记录
3. 授权到位后再接资源解码与真实素材，替换占位实现

## 许可与免责

- 本仓库以 **MIT** 许可证发布，见 [LICENSE](LICENSE)。
- 仓库仅包含自研原型代码、占位文本与测试用例，**不包含** Changed Special 及其任何第三方游戏的原始图片、音频、脚本、地图或数据文件。
- 本项目是非官方的技术研究原型，与游戏原作及其发行方没有关联；真实素材接入须在取得相应授权后进行。
