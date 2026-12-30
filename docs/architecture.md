# 架构说明

本文件描述 `JChanged-special` 当前原型的模块划分、可见性边界、加载流水线与关键运行时模型。
描述以仓库内实际代码为准；标注“预留/后续”的部分尚未实现，不要当成现有能力。

## 1. 定位与非目标

**定位**：Java 17 + Gradle 多模块的可模组化运行时基座，提供模组发现、元数据校验、依赖排序、
生命周期调度、事件总线、资源命名空间、帧循环与平台抽象。

**非目标（当前阶段明确不做）**：

- 不实现完整游戏玩法，不还原剧情、角色、地图与战斗；
- 不包含、不解析任何原版图片、音频、脚本、地图或数据文件；
- 不做模组热重载，不做沙盒/权限隔离；
- 不直跑 RGSS2 脚本（预留桥接路线见 [兼容性清单](rgss2-compatibility-checklist.md)）。

## 2. 模块与依赖

```
                         changed-api  ── 模组唯一可见的公共契约
                              ▲
              ┌───────────────┼────────────────┐
      changed-loader-spi    │           changed-platform
              ▲              │                  ▲
              └──────┬─────┴───────┬──────────┘
                          changed-core
                       ┌────────┴────────┐
                    changed-desktop（headless + libgdx）
                                       changed-game
                                       ▲
                            mods/example-mod ── 只依赖 changed-api
```

| 模块 | 编译依赖 | 职责 | 可见性 |
| --- | --- | --- | --- |
| `changed-api` | 无 | 模组入口、上下文、事件、资源定位、语义版本、日志 | 模组、core、game |
| `changed-loader-spi` | `changed-api` | 来源、发现器、元数据解析器、实例化器的 SPI 契约 | core、game |
| `changed-platform` | 无 | 图形、输入、窗口、音频、存储路径抽象，不绑定任何后端 | core、desktop、game |
| `changed-core` | `api`、`platform`、`loader-spi`、`jna`（可选原生桥接） | 加载流水线、排序、事件总线、资源管理、运行时门面 | 仅 game 组装使用 |
| `changed-desktop` | `platform` | 桌面后端集合：`headless`（无窗口/无音频，CI 与自动化测试）与 `libgdx`（LWJGL3 窗口后端：占位色块/文本渲染、按键映射） | game（运行时） |
| `changed-game` | `core`、`platform`、`api`、`loader-spi`、`changed-desktop` | 宿主入口、后端选择、占位场景更新与绘制、退出清理 | — |
| `mods/example-mod` | `changed-api` | 示例模组，演示 API 用法 | — |

## 3. 可见性边界（红线）

1. **模组编译期只看到 `changed-api`**。示例模组的构建脚本只声明对 `changed-api` 的依赖，
   不引入 `changed-core`。
2. `changed-core` 的内部实现位于 `com.changedspecial.core.internal.*` 包下；
   对外只暴露 `ChangedRuntime` 门面与 `changed-api` 中的只读视图（`ModContainer`）。
3. 模组之间只能通过 `ModContainer` 视图看到标识、元数据、状态与失败原因，
   **拿不到对方的类加载器、入口实例或来源对象**。
4. 核心代码不引用 AWT/Swing/JavaFX，也不直接调用窗口、GL、音频库；
   一切平台能力经由 `changed-platform` 接口注入。

## 4. 模组加载流水线

对应实现：`changed-core` 的 `internal.loading` 包与 `internal.mod.ModManager`。

```
locate → 解析 mod.json → apiVersion 门禁 → 依赖排序（Kahn，含环检测）
→ 依赖健康检查 → 实例化入口 → @Mod id 一致性校验 → 注册资源命名空间
→ onLoad → 广播 ModLoadedEvent / ModFailedEvent
```

| 步骤 | 实现类 | 失败处理 |
| --- | --- | --- |
| 发现候选 | `DirectoryModLocator` | 目录不存在视为空；含 `mod.json` 的子目录识别为目录来源，`*.jar` 识别为 jar 来源，其余忽略 |
| 读取元数据 | `JsonModMetadataReader` | 损坏来源只记录日志并跳过，不中断启动 |
| API 版本门禁 | `ApiVersion.isCompatible` | 版本不兼容的模组标记 `FAILED`，其余继续 |
| 依赖排序 | `DependencySorter` | 缺必需依赖、版本不足、环内成员计入失败；可选依赖缺失忽略 |
| 依赖健康检查 | `ModManager` | 必需依赖未初始化成功的模组连带失败 |
| 实例化 | `ServiceLoaderModInstantiator` | 优先用元数据 `entrypoint` 类名；未声明时按 `ModEntrypoint` 做 `ServiceLoader` 查找 |
| 声明校验 | `ModManager` | 入口类标注了 `@Mod` 但 id 与元数据不一致时拒绝加载 |
| 资源注册 | `ClasspathResourceManager` | 按模组标识把其类加载器注册为该命名空间 |
| 生命周期 | `ModManager` | `onLoad` 成功标记 `INITIALIZED`；异常标记 `FAILED` 并广播失败事件 |

### 模组状态机

`changed-api` 的 `ModState`：

```
DISCOVERED ──onLoad 成功──▶ INITIALIZED ──unloadAll──▶ UNLOADED
     │                         │
     └── 任一阶段失败 ──▶ FAILED ◀──────┘
```

- 状态只前进不后退；`FAILED` 模组不会再次尝试初始化。
- 卸载按加载逆序执行：调用 `onUnload`、注销资源命名空间、关闭模组类加载器，状态置 `UNLOADED`。
- 加载与卸载都幂等：重复调用不重复触发回调。

## 5. 事件模型

实现：`internal.event.SimpleEventBus`，契约在 `changed-api`。

- **精确类型分发**：监听器按事件的运行时类精确匹配，不做父类型向上查找；
  订阅 `GameEvent` 不会收到 `GameTickEvent`。
- **快照分发**：广播前拷贝监听器列表，广播期间新增或取消的订阅不影响本次分发。
- **异常隔离**：单个监听器抛异常只记录，不中断同一次广播中的其他监听器。
- **订阅凭据**：`Subscription.close()` 幂等；模组卸载时应关闭自己创建的订阅。
- 内置事件：

  | 事件 | 时机 |
  | --- | --- |
  | `GameTickEvent` | 每帧广播一次，携带帧序号与间隔秒数 |
  | `ModLoadedEvent` | 模组 `onLoad` 成功后广播 |
  | `ModFailedEvent` | 模组加载或初始化失败后广播 |

## 6. 资源模型

- 定位符格式：`namespace:path`，见 `ResourceLocation`。
  - 命名空间匹配 `[a-z0-9_.-]+`；路径匹配 `[a-z0-9_./-]+`，全小写；
  - 禁止 `..`、空段（连续 `/`、首尾 `/`），避免跨目录与大小写敏感文件系统上的兼容问题。
- 命名空间到类加载器的映射在模组初始化成功后注册；
  模组读取自己包内资源时使用 `metadata.id()` 作为命名空间。
- 引擎资源命名空间固定为 `changed`，由资源导入器从用户指定的安装目录解包到用户数据目录；
  模组与宿主都只能经由 `ResourceManager` 读资源，接口不暴露磁盘路径，也拿不到文件句柄之外的文件系统能力。
- 资源不存在抛 `ResourceNotFoundException`；`ResourceManager` 只暴露流与只读索引视图。

### 资源导入链路

`changed-core.internal.resource` 包（内部实现，不属于模组 API）：

| 组件 | 职责 |
| --- | --- |
| `ResourceImporter` | 接收用户指定的 Changed 安装目录，读取 `Game.rgss2a` 并解包到 `Storage.assetDirectory()`；不联网、不下载；导入失败抛 `ResourceImportException`，宿主回退占位场景 |
| `ArchiveDecoder` | 归档解码器 SPI：按归档魔数分发，占位 ZIP 与原生 RGSSAD 两种实现可替换 |
| `ZipArchiveDecoder` | 占位 ZIP 解码器；原型阶段跑通「读取归档 → 解包 → 索引」骨架 |
| `RpgmardDecoder` | 经 JNA 对接 rpgmard C 库解码 RGSSAD 归档；**当前仅 Windows**，原生库外置、不入库、不进 Release |
| `StorageResourceManager` | 以用户数据资源目录为后端的只读资源管理器；目录缺失或未导入时所有查询返回空 |
| `ClasspathResourceManager` | 模组类加载器侧资源管理器，按模组标识注册命名空间 |
| `CompositeResourceManager` | 合并模组侧与引擎侧资源：先查模组命名空间，未命中再回退引擎资源，列表去重 |

- 导入清单写入资源目录下的 `import.json`：来源归档、安装目录、游戏版本（探测不到记 `unknown`）、
  导入时间（ISO-8601）、文件数、归档整体 SHA-256 校验和与逐条目校验和。
- 已存在导入且未强制重导时跳过解包；`--force-import` 清空旧资源后重建。
- 归档解码两条路径：非 RGSSAD 头部走占位 ZIP；`RGSSAD` 魔数走 `RpgmardDecoder`。原生解码器在
  非 Windows 平台、或 Windows 下缺少 `rpgmard.dll` 时判为不可用，匹配到加密归档会抛出清晰错误并
  回退占位场景，不崩溃。`rpgmard.dll` 经环境变量 `CHANGED_RPGMARD_DLL`、系统属性 `changed.rpgmard.dll`
  或工作目录 `tools/rpgmard/` 定位；该目录已被 `.gitignore` 排除。
- 原型阶段不接入真实素材；真实 RGSS2a 归档的条目名编码（Shift-JIS / GBK）解码、PE 版本资源解析待取得授权后补齐。
- 合规边界：原版素材与原生库都只落在本机，不打包进仓库或 Release；仓库内不附带任何原版图片、音频、脚本、地图或数据。

## 7. 平台抽象

`changed-platform` 子系统：

| 接口 | 职责 | 预留说明 |
| --- | --- | --- |
| `Graphics` | 逻辑分辨率下的清屏、填充矩形、文本、位图绘制 | 原型固定逻辑分辨率 640×480；缩放与 HiDPI 由后端处理 |
| `Input` | 按住 / 刚按下 / 刚松开三类边沿状态，每帧 `poll()` | 语义键见 `InputKey`，物理按键到语义键的映射表属于后端 |
| `Window` | 标题、逻辑宽高、打开状态、改标题与关闭请求 | 标题在创建时写入后端配置；关闭经后端生命周期回收 |
| `Audio` | 短音效、背景音乐、停止、音量 | 解码方式由后端决定 |
| `Storage` | 存档、配置、模组、资源目录路径的解析与创建 | 业务代码不拼接平台路径 |
| `FilePicker` | 目录选择对话框 SPI | 无头后端返回空；桌面图形后端用 Swing 目录选择器，三端共用 |
| `PlatformBackend` | 聚合上述子系统的后端入口 | 宿主按 `--backend` 显式选择 |

**后端现状**：

- `changed-desktop` 的 `HeadlessBackend`：无窗口、无音频设备，用于 CI 与自动化测试跑完整流程。
- `changed-desktop` 的 `GdxBackend`（libGDX/LWJGL3）：窗口内按 640×480 逻辑分辨率绘制占位色块与文本；
  输入经 `KeyMapping` 映射到语义键；音频暂为占位记录。libGDX 拥有自己的渲染循环，
  宿主通过 `attachFrameDriver` 注入每帧回调，由后端监听器在 `render()` 中驱动运行时 tick。
  Windows/Linux/macOS 三端由 LWJGL3 原生库按平台选择。

**后端替换路径**：新增一个实现 `PlatformBackend` 的后端，核心与模组代码不需要改动。

## 8. 存储路径约定

路径一律来自 `Storage`，业务代码不拼 `%APPDATA%` 或 `~/.local/share`：

| 平台 | 数据根目录 |
| --- | --- |
| Windows | `%APPDATA%\ChangedJava` |
| macOS | `~/Library/Application Support/ChangedJava` |
| Linux | `${XDG_DATA_HOME:-~/.local/share}/ChangedJava` |

存档、配置、模组分别位于根目录下的 `saves`、`config`、`mods`；已导入的授权资源在 `assets` 子目录，
由 `ResourceImporter` 写入，模组不直接访问该目录。

## 9. 版本与兼容规则

- **模组 API 版本**：`ApiVersion.CURRENT = 1`，`MIN_SUPPORTED = 1`；
  只接受闭区间 `[1, 1]` 内的 `apiVersion` 声明。
- **模组自身版本**：`Version` 为 `major.minor.patch` 语义版本，允许省略次要/修订号；
  依赖校验只做“存在性 + 最低版本”，不做区间求解与互斥处理。
- 依赖分必需与可选：可选依赖缺失或版本不足只忽略，不阻止加载。

## 10. 测试基线

- 测试分层：
  - `changed-api`：版本解析、元数据校验、定位符合法性、空实现总线；
  - `changed-loader-spi` / `changed-core`：元数据解析、排序规则、加载流水线、事件总线、资源管理；
  - `changed-core` 的资源导入：占位归档模拟导入与回读、清单读写、已导入跳过、强制重导、校验和核对，未导入时 API 返回空，目录缺失 / 归档缺失 / 损坏 / 路径穿越的失败隔离；RGSSAD 魔数在缺少原生库时给出清晰错误；原生解码器单测在非 Windows 或缺少 `rpgmard.dll` 时自动跳过实际加载；
  - `changed-desktop`：无头后端的输入边沿、帧统计、三端路径规则，以及 Window SPI 的标题/尺寸/打开状态与关闭幂等；
  - `changed-desktop` 的 `GdxBackend`：窗口行为绑定 GL 上下文，不在自动化测试内实例化；映射表与占位逻辑随后端编译校验。
  - `changed-game`：宿主参数解析、空模组目录启停、损坏来源隔离，以及占位场景的地图碰撞、移动、事件触发与文本框开合。
- 命令：

  ```bash
  ./gradlew build       # 编译 + 全部测试 + 打包
  ./gradlew javadoc     # 严格 doclint（含缺失检查）下校验公共 API 注释
  ```

- 约定：新行为先写测试再实现；公共 API 必须带 Javadoc；`./gradlew build` 必须全绿。
