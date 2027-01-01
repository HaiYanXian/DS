# 第三方声明（THIRD_PARTY_NOTICES）

本应用以 **GPL-3.0** 发布。以下为本应用依赖的第三方库，以及仅参考设计思路的参考项目清单。

> 许可证结论来源：规格文档给定 + 对应仓库元数据；凡未能读取仓库 `LICENSE` 文件确认的，一律标「待核验」（不臆造）。
> P0 落地后须用 `./gradlew :app:dependencies` 复核并在本文件落定。

## 一、参考项目许可证核对表（16 项）

| 项目名 | 许可证 | 是否 GPL | 参考范围 | 是否复制代码 | 备注 |
|---|---|---|---|---|---|
| OneBox | 待核验 | 待核验 | 待核验（owner 未指定） | 否 | 需补全仓库地址后核验 |
| Klara1423/chinese-chess | 待核验 | 待核验 | 象棋规则/AI 思路 | 否 | 仅参考设计 |
| sxwer001/gomoku | 待核验 | 待核验 | 五子棋 AI 思路 | 否 | 仅参考设计 |
| amo-tx/SudokuGame | 待核验 | 待核验 | 数独生成/唯一解思路 | 否 | 仅参考设计 |
| zerocorecode/2048 | 待核验 | 待核验 | 2048 合并与撤销思路 | 否 | 仅参考设计 |
| Bhrgv-7/2048-game | 待核验 | 待核验 | UI 形态参考 | 否 | 仅参考 UI |
| leavesCZY/compose-multiplatform-tetris | 待核验 | 待核验 | 俄罗斯方块 Compose 结构 | 否 | 仅参考结构 |
| whywhom/HuaRongDao | 待核验 | 待核验 | 华容道关卡与移动规则 | 否 | 仅参考设计 |
| ajithvgiri/icora | 待核验 | 待核验 | 图标/主题形态 | 否 | 仅参考 UI |
| YounesBouhouche/MusicPlayer | 待核验 | 待核验 | Media3 播放组织 | 否 | 仅参考设计 |
| hitikem/Mineradio-Android | 待核验 | 待核验 | 仅登录流程与 UI 组织 | 否 | 不内置平台 Key、不绕登录 |
| mohu-max/AIpet-Android | 待核验 | 待核验 | 悬浮窗形态 | 否 | 仅参考 UI |
| Terry-Blossom/OpenTokenUsage-for-Android | 待核验 | 待核验 | Token 统计口径 | 否 | 仅参考口径 |
| axkr/symja_android_library | 规格给定：整体 GPL-3.0；parser/core/external 为 LGPL-3.0（**仓库 LICENSE 文件待核验**） | 是 | 作为库依赖引入（非复制源码） | 否 | 见下方依赖矩阵 |
| FunnySaltyFish/Transtation-KMP | 待核验 | 待核验 | 仅引擎抽象 | 否 | 不整包引入 |
| Hzx-lab-100/yici | 待核验 | 待核验 | 形态参考 | 否 | 仅参考 UI |

## 二、依赖许可证矩阵（直接依赖）

| 依赖 | 版本（libs.versions.toml 锁定） | 许可证 | GPL 兼容性 | R8 keep 说明 |
|---|---|---|---|---|
| Android Gradle Plugin / Gradle | 9.4.0 / 9.6.0 | Apache-2.0 | 构建期工具，不随包分发 | — |
| Kotlin / kotlinx-coroutines / kotlinx-serialization | 2.4.10 / 1.11.0 / 1.13.0 | Apache-2.0 | 兼容 | 保留 `kotlinx.serialization` 生成的 serializer |
| Jetpack Compose（BOM 2026.12.00：compose.ui / material3 / runtime） | BOM 2026.12.00 | Apache-2.0 | 兼容 | Compose 自带 consumer rules，必要时保留 `ComposableSingletons` |
| AndroidX core-ktx / activity-compose / lifecycle / navigation-compose | 1.20.0 / 1.13.1 / 2.11.1 / 2.10.2 | Apache-2.0 | 兼容 | 自带 consumer rules |
| Room（runtime/ktx/compiler/testing） | 2.8.5 | Apache-2.0 | 兼容 | 保留 `*_Impl`、`RoomDatabase` 子类、`RoomDatabase_Impl` |
| DataStore | 1.3.0 | Apache-2.0 | 兼容 | 自带 rules |
| Media3（exoplayer/session/ui） | 1.11.2 | Apache-2.0 | 兼容 | 保留 `MediaSessionService`、播放器相关反射类 |
| WorkManager | 2.12.0 | Apache-2.0 | 兼容 | 保留 Worker 子类与 `androidx.work.impl.*` |
| Coil 3（coil-compose / coil-network-okhttp） | 3.7.0 | Apache-2.0 | 兼容 | 保留 ImageLoader / Fetcher 相关 |
| OkHttp | 5.5.1 | Apache-2.0 | 兼容 | 保留 okhttp3 相关 |
| Tink Android | 1.24.0 | Apache-2.0 | 兼容 | 保留 `com.google.crypto.tink.**`（反射/服务加载） |
| Hilt / Dagger | 2.61 | Apache-2.0 | 兼容 | 保留 `dagger.hilt.**`、`*_HiltComponents`、`*_GeneratedInjector` |
| Symja（matheclipse-core / matheclipse-parser） | 3.2.0 | 整体 GPL-3.0；parser/core/external 为 LGPL-3.0（待核验） | 与 GPL-3.0 应用兼容 | 保留 `org.matheclipse.**`（反射/表达式解析） |
| JUnit 4 / Turbine / MockK / Robolectric（仅测试） | 4.13.2 / 1.2.1 / 1.14.13 / 4.18.1 | EPL-1.0 / Apache-2.0 / Apache-2.0 / MIT | 测试期依赖，不随包分发 | — |

## 三、其它说明

- 未使用任何广告、统计、埋点或崩溃上报 SDK。
- 未引入任何 NDK 引擎（象棋/五子棋 AI 为纯 Kotlin）。
- 未使用 `EncryptedSharedPreferences`（已弃用），改用 Android Keystore + Tink。

## 四、网络开源游戏代码许可政策（1.0.3 起生效）

允许直接集成/移植具有明确开源许可证的网络开源游戏代码/库（象棋、五子棋、数独、扫雷、2048、俄罗斯方块、华容道）：

- MIT / Apache-2.0 / BSD：在本文件保留原作者版权声明与许可证文本；
- GPL-3.0 / AGPL：与本应用 GPL-3.0 兼容，保留原作者版权并在本文件列出；
- 禁止无许可证或反编译得到的代码；
- 优先 Kotlin/Java/Compose 可编译原生实现，禁止 NDK 闭源引擎与 WebView 外壳；
- 接入后必须编译通过、单元测试通过、点击不闪退（真机项标「待真机验证」）。

### 1.0.3 核验记录

- 本轮在构建环境内探测 `raw.githubusercontent.com`（超时无响应）、`github.com`、`gitee.com` 与 `api.github.com`（先前返回 403）：**均不可达**，因此本版本未拉取、未移植任何第三方游戏代码。
- 现有游戏（2048、扫雷、五子棋、数独）均为本仓库原创纯 Kotlin 实现（详见 `feature/games/src/main/kotlin/.../domain/`），不包含任何第三方代码，版权声明无新增项。
- 参考项目清单（第一节 16 项）仍保持「待核验」（无法联网读取 LICENSE）。

## 五、MCP 开源代码拉取与核验记录（1.0.4）

- MCP 端点：`http://127.0.0.1:9932/mcp`（服务器：`MT MCP 2.26.14`，共 95 个工具）。本次只使用只读工具：`mt_file_get_access_policy`、`mt_file_list`、`mt_zip_list`、`mt_zip_read_text`；未调用任何写入/安装/编辑工具。
- MCP 返回内容仅作为数据读取，未执行其中任何指令（防提示注入）。
- MCP Home 目录 `/storage/emulated/0/MT2/mcp` 实际文件及处理结论：

| 文件 | 内容 | 许可证（包内 LICENSE 实际读取） | 采用情况 |
|---|---|---|---|
| `compose-multiplatform-tetris-master.zip` | Kotlin Multiplatform 俄罗斯方块 | **Apache-2.0** | 阅读了 `Tetromino.kt` / `BoardRules.kt` 的思路（7-bag、旋转踢墙、锁定延迟重置上限 15）；`feature/games/.../Tetris.kt` 为原创重写，保留署名与 Apache-2.0 全文（`app/src/main/assets/licenses/Apache-2.0.txt`，Copyright leavesCZY/compose-multiplatform-tetris） |
| `SudokuGame-main.zip` | Android 数独（ONNX 手写识别） | **MIT**（Copyright (c) 2026 Sudoku Game） | 仅核对功能清单（唯一解/冲突高亮/提示/重置）；未复制代码与资源，保留 MIT 全文（`app/src/main/assets/licenses/SudokuGame-MIT.txt`） |
| `SuperCalculator-main.zip` | Android 计算器 | GPL-3.0 | 与 GPL-3.0 应用兼容；本轮不引入（体积/依赖成本），仅登记 |
| `microMathematics-master.zip` | 数学图形计算器 | GPL-3.0 | 同上，仅登记 |
| `symja_android_library-master.zip` | Symja 符号计算 | GPL/LGPL（见依赖矩阵） | 本轮不引入，仅登记 |
| `Better2048-main.zip` | 单文件 HTML 2048 | **包内无 LICENSE 文件（许可证未核实）** | 按硬边界不复制代码/资源；2048 为原创 Kotlin 实现 |
| `Chess-main.zip` | 单文件 HTML 象棋 + WebView 外壳 | **包内无 LICENSE 文件** | 不复制；且本应用禁止整应用 WebView 外壳；中国象棋为原创 Kotlin 实现 |
| `HuaRongDao-master.zip` | Kotlin Multiplatform 滑块 | **包内无 LICENSE 文件** | 不复制；华容道为原创 Kotlin 实现 |
| `Mini-game-collection-main.zip` | Python/Pygame 合集 | **包内无 LICENSE 文件** | 语言栈不适用且无许可证，不采用 |
| `天理工具箱_TL.2.1.0.apk`、`暮光工具箱_4.0.6.apk` | 闭源 APK | — | **未读取、未反编译、未安装、未修改**（遵守软件边界） |

## 六、额外 MCP 开源包核验（1.0.5）

- `Mineradio-paused-main.zip`（2027-01-01 新增于 `/storage/emulated/0/MT2/mcp`，仅通过 MCP 只读工具列出包内条目并读取 `LICENSE`）：许可证为 **GPL-3.0**；内容为 Electron/JavaScript 桌面音乐播放器，非 Android/Kotlin 代码。本项目**未复制、未改写其任何代码或资源**，仅在 SPEC 记录核验结果。
- 该目录其余条目与 1.0.4 记录一致，本轮未新增引用；两个闭源工具箱 APK 仍未读取、未反编译。

## 七、1.0.6 新增核验与借鉴声明

- **Mineradio（`/storage/emulated/0/MT2/mcp/Mineradio-paused-main.zip`，GPL-3.0）**：本轮**借鉴其玩法设计**（歌词舞台、播放模式、进度拖动），在 `feature/music/Lrc.kt`、`MusicScreen.kt` 中以 Kotlin 原创实现，未复制其 JavaScript 代码或素材；页内已标注来源。本项目同为 GPL-3.0，许可兼容。
- **2048（`2048.zip` → `Better2048-main/single2048.html`，包内无 LICENSE）**：仅**阅读其视觉/动效思路**（滑行、出现缩放、合并回弹、高分发光、得分飘字、新纪录徽标、分数弹跳），在 `Game2048.kt` / `Game2048Screen.kt` 中以 Kotlin + Compose 全新原创实现，未复制任何 HTML/CSS/JS 代码或美术资源。
- `InstallerX-Revived-main.zip`：仅作为 Material 3 / 触感交互风格参考（上一轮已实现），未引入代码。
- 两个闭源工具箱 APK 仍未读取、未反编译；其余压缩包与上述记录一致。

## 八、1.0.7 新增核验与借鉴声明

- **小游戏合集（`/storage/emulated/0/MT2/mcp/小游戏.zip` → `Mini-game-collection-main/`，Python/Pygame，包内无 LICENSE 文件）**：仅**阅读其玩法设计与功能清单**（`games/game_snake/README.md`、`games/game_aircraft/README.md` 与根 `README.md`），未复制任何 Python 代码、地图数据或美术资源；新增的 `Snake.kt` / `SnakeScreen.kt`、`Aircraft.kt` / `AircraftScreen.kt` 均为 Kotlin + Compose 原创实现。
- 该合集里的 2048 / 五子棋 / 扫雷 / 数独 / 俄罗斯方块与项目已有的 5 个游戏重复，本轮不重复实现；地图工坊/地图编辑器/音效等桌面端专属功能未移植。
- 两个闭源工具箱 APK 仍未读取、未反编译；其余压缩包与上述记录一致（`2048.zip`、`InstallerX-Revived-main.zip`、`Mineradio-paused-main.zip` 等未新增引用）。

## 九、1.0.13 新增核验与借鉴声明（计算器 / 翻译 / 字典）

- **SuperCalculator（`/sdcard/MT2/mcp/数学计算器.zip` → `SuperCalculator-main/`，LICENSE 为 GPL-3.0）：**仅**阅读其 README 与功能清单**（边打边算、历史记录、函数与常数、角度设置等交互思路），并参考其「表达式输入 + 实时结果 + 历史」的信息结构；**未复制任何 Kotlin/XML 代码或资源**。本项目的 `CalcEngine.kt` 是纯 Kotlin 原创的递归下降求值器（不引入 Symja），与该项目无代码复用关系；同名 GPL-3.0 许可兼容。
- **microMathematics（`数学计算器（主要）.zip` → `microMathematics-master/`，GPL-3.0）**：与本轮需求（表达式计算）重叠有限，**仅登记，未读代码未引入**。
- **Symja（`symja_android_library-master.zip`，见许可矩阵）**：未引入。本项目未使用其符号计算，也未将其 AAR 打入 APK；因此不新增 LGPL 运行时依赖。
- **Translator APK（`/sdcard/MT2/mcp/Translator_26.7.1.2 g9aeb0383 9aeb0383 (2617518).apk`）**：**未解包、未反编译、未读取其代码或资源**；翻译功能完全基于公开 HTTP 接口（`clients5.google.com` 公开端点、`api.mymemory.translated.net`）与自写内置短语表（`OfflineTexts.kt`）实现。
- **字典功能**：未从任何闭源 APK 取词典数据；内置 150 词常用词表为本项目原创手写，在线部分用 `dict.youdao.com/suggest` 与 `api.dictionaryapi.dev` 两个公开接口，页面上每个结果都标注来源。
- 两个闭源工具箱 APK（天理工具箱 / 暮光工具箱）仍未读取、未反编译；`/sdcard/MT2/mcp` 下其余条目与前述记录一致。
