# DS 工具箱

学生开发的免费开源 Android 工具箱（Kotlin + Jetpack Compose + Material 3，多模块 MVVM）。
协议：**GPL-3.0** ｜ 开源地址：https://github.com/HaiYanXian/DS

> 说明：本项目为独立新工程（包名 `com.wdsdgjx1.ds`），初始版本 `1.0.0`（versionCode 1）。
> 当前版本：**1.0.16 / versionCode 17**（`./gradlew assembleDebug testDebugUnitTest` 与 `:app:lintDebug` 均通过，真机覆盖安装验证；完整迭代记录见 [`docs/SPEC.md`](docs/SPEC.md)）。

## 截图

> `docs/screenshots/` 下 9 个目录：**3 张已补真机截图**（主页 / 自定义页 / 设置页，用本机 UI 自动化实际截屏），其余 6 个仍为占位目录（补齐 PNG 后删对应 README）。

| 文件 | 场景 |
|---|---|
| `docs/screenshots/01_splash_edxui/`（占位） | EDXUI 启动加载页 |
| `docs/screenshots/02_home_default/02_home_default.png` | 主页默认主题 |
| `docs/screenshots/03_home_themes/`（占位） | 8 套预设主题切换 |
| `docs/screenshots/04_customization/04_customization.png` | 自定义分区（8×8 色盘 + 背景纯色 + 随机照片） |
| `docs/screenshots/05_games/`（占位） | 游戏列表 |
| `docs/screenshots/06_tools_math/`（占位） | 数学计算机（含步骤） |
| `docs/screenshots/07_music_mini/`（占位） | 底部迷你播放条 |
| `docs/screenshots/08_overlay/`（占位） | 桌面悬浮窗 |
| `docs/screenshots/09_settings/09_settings.png` | 设置页（含「自定义」入口卡） |

## 当前进度（1.0.16 / versionCode 17）

- **模块**：10 个（`app`、`core:common`、`core:data`、`core:designsystem`、`feature:home`、`feature:games`、`feature:tools`、`feature:music`、`feature:overlay`、`feature:ai`）。
- **自定义入口（1.0.16）**：设置页新增「自定义」卡片（当前主题 / 主色 / 背景色 / 随机照片状态 + 「打开自定义」按钮），和主页「换背景」进的是同一个 `Route.CUSTOMIZATION` 页；自定义页顶部加了「← 返回」（这页没有底部导航），返回默认回到上一个页面。
- **自定义分区（1.0.15）**：主页副标题（可恢复默认）、8 套主题预设 + **自定义主色**（64 色**色盘**点选，只覆盖主色，可取消）、背景纯色（7 个预设 + 色盘点选自定义色，不再输颜色代码）、背景图（PickVisualMedia 持久化 URI）、**随机照片（默认关闭）**：可多选最多 30 张自定义随机照片（Photo Picker，不需图片权限），没指定时从相册最近 400 张随机（需图片权限），每次回到前台重抽，抽不到自动回退、**自定义每日一言管理**（添加/删除，只存本机）、桌面图标切换（默认图标 = MT 目录里那张像素图，备选图标 = 原图标）。
- **桌宠**：悬浮窗页新增桌宠（独立 `specialUse` 前台服务）：Canvas 自绘、可拖动，单击抚摸 / 双击喂食，等级 / 饱食 / 心情按小时衰减（离线也衰减，最多 24 小时），状态存 `filesDir/pet_state.txt`；关闭后立即移除窗口并停止服务。
- **AI 助手（MCP）**：1.0.13 起从首页与工具页移入**悬浮窗功能区**（首页卡片与工具页入口已移除），在悬浮窗页点「打开 AI 助手（MCP）」进入。自己填 OpenAI 兼容接口（Base URL / API Key / 模型），添加并连接 MCP 服务器（Streamable HTTP，JSON 或 SSE 响应，可选 Bearer 令牌）；对话时把已连接服务器的工具当 function 交给模型，模型要调工具就由应用调 `tools/call` 并回填结果（最多 4 轮）；每次 API 调用的用量写入本机 `token_usage` 表，悬浮窗 Token 卡片与 AI 页都读它。
- **启动状态机**：免责声明 → 门禁 → 更新公告 → EDXUI 加载 → 主页；页面入栈/出栈与标签切换带过渡动画。
- **游戏（9 个）**：2048、中国象棋、五子棋、数独、扫雷、俄罗斯方块、华容道、贪吃蛇、飞机大战；每个游戏都有「开始门」（选难度 / 继续存档），支持随时存档、多存档位与最高分。
- **工具**：应用缓存数据清理、倒数日（Room 表已建，提醒调度尚未接入）；**数学计算机**（纯本地表达式引擎：+-×÷^、括号、隐式乘法、`sin/cos/tan/asin/ln/log/log2/sqrt/cbrt/abs/exp/pow/mod/gcd/lcm/max/min/ncr/npr`、π/e 常数、百分号与阶乘、角度/弧度切换、边敲边算 + 历史）；**翻译**（自动检测 + 中/英/日/韩/法/德/西/俄，Google 公开端点 → MyMemory → 内置 40 句常用短语兜底，结果标注来源）；**字典**（内置 150 词常用词表离线可查 + 有道 suggest 英汉简释 + Free Dictionary API 英英释义/音标/例句）。
- **音乐**：Media3 本地播放 + MediaSessionService + 通知栏控制，应用专属目录与 SAF 选文件，歌词读取同名 `.lrc`。
- **悬浮窗**：用户主动开启的桌面悬浮面板，可拖拽、贴边、位置记忆，可收起为小胶囊、展开为完整面板（含音乐控制与 Token 卡片；Token 卡片读 `token_usage` 表，在 AI 助手页对话后累加）。
- **存储**：Room schema **v3**（9 张表，`MIGRATION_1_2`、`MIGRATION_2_3`，不使用 destructive migration）、DataStore 集中管理偏好。
- **存档写入**：所有小游戏的存档 / 最高分统一走 `GameSaveWriter`（进程级单协程 FIFO 队列，节流 3s，退出/暂停强制写），不再出现「退出丢存档」「清档后又被写回」。
- **本地日志**：设置里的「本地日志写入」开关现在真的生效——写入 `files/logs/ds.log`（单文件 512 KB 轮转，写前脱敏）。
- **测试与检查**：`testDebugUnitTest` **95 个用例通过**（1.0.15 新增/扩充 `feature:home` 的 `CustomizationTest` 8 例：十六进制解析、自定义主色覆盖与回退、色盘 64 色合法去重、相册抽签下标、自定义随机照片编码/解码/封顶/抽签、设置键；1.0.13 的 `ToolsFeatureTest` 9 例与 `PetStateTest` 5 例沿用）；`:app:lintDebug` 5 warning / 0 error。
- **尚未实现 / 已知限制**：倒数日提醒调度、在线音乐账号源；计算器只做数值求值（无符号求导/解方程/画图）；翻译的在线源是公开非官方端点（可能限流），离线只能查 40 句短语；字典离线词表只有 150 词；AI 对话不流式输出（一次请求一次返回）、不保存工具中间消息。

## 功能

- **主页**：8 套预设主题 + 自定义主色/背景（纯色含色盘自定义色、本地图片 PickVisualMedia 持久化 URI、随机照片：默认关，可自定义最多 30 张参与随机的照片，没指定则从相册抽）、深色三态、底部三页（首页/悬浮窗/设置）、底部迷你音乐播放条、汉堡菜单（更多软件 / 更换背景 / 建议箱）。
- **每日一言**：本地 20 条兜底 + Room 自定义条目表（自定义页可添加/删除自己的句子），同日缓存、可「换一句」；跨零点回到前台自动换新一天。本功能完全本地运行（联网只发生在 AI 助手页，见下）。
- **AI 助手（MCP）**：页面内填 OpenAI 兼容接口（Base URL / API Key / 模型）与 MCP 服务器列表（名称 / 地址 / 可选 Bearer 令牌，可启用停用、删除、一键连接测试并显示工具数）；对话走 function calling，工具结果回填后再问模型，最多 4 轮；用量写 `token_usage`，对话记录保留最近 40 条（只存对话文本）。
- **游戏**：2048（完整撤销 + 最高分 + 4096+ 继续合并 + 滑行动画）、中国象棋与五子棋（各三档 AI + 双人，纯 Kotlin Minimax + Alpha-Beta + 简单评估）、数独（唯一解生成）、扫雷、俄罗斯方块、华容道、贪吃蛇、飞机大战。
- **工具**：应用缓存数据清理（只清应用专属缓存，不动系统 Download 与数据库）、倒数日（Room 存事件，提醒调度未接入）、数学计算机（见上）、翻译（见上）、字典（见上）。
- **音乐**：Media3 本地播放 + MediaSessionService + 通知栏控制，应用专属目录与 SAF 选文件，歌词读取同名 `.lrc`；在线音乐账号源尚未接入。
- **悬浮窗**：用户主动开启的桌面悬浮控制面板（可收起/展开、拖拽贴边、位置记忆、音乐控制、Token 卡片）+ **桌宠** + 「打开 AI 助手（MCP）」入口；Token 卡片显示 AI 助手累计用量。**1.0.15 起开关全部在「设置 → 悬浮窗功能」**（总开关 + 面板 + 桌宠）：总开关关闭后正在跑的悬浮窗与桌宠立即停止，悬浮窗页不再提供开启入口（只留 AI 助手（MCP）与 Token 用量）。
- **可延后（未完成，勿当作已完成）**：「2048新」隐藏入口、象棋长将/长捉/三次重复完整棋规、在线音乐账号源扩展、更多翻译官方引擎、计算器的符号运算（求导/解方程/画图）。
- **简化说明**：象棋/五子棋首版棋规为简化版（不含长将/长捉/三次重复），AI 为 Minimax + Alpha-Beta + 简单局面评估；数独生成唯一解在 `Dispatchers.Default` 执行且可取消。

## 权限

| 权限 | 用途 | 申请时机 |
|---|---|---|
| `INTERNET` | AI 助手（MCP）页：向你自己填写的接口发请求；翻译与字典：向公开接口发请求（仅在你点「翻译」/「查询」时） | 不主动申请，仅在你主动使用时联网 |
| `POST_NOTIFICATIONS` | 音乐通知、倒数日提醒 | 首次播放音乐 / 首次创建倒数日提醒前 |
| `SYSTEM_ALERT_WINDOW` | 悬浮窗 | 用户主动开启悬浮窗时 |
| `READ_MEDIA_IMAGES`（33+） / `READ_EXTERNAL_STORAGE`（≤32） | 随机相册背景图 | 仅用户主动打开「随机相册图」开关时 |
| `FOREGROUND_SERVICE` / `FOREGROUND_SERVICE_MEDIA_PLAYBACK` / `FOREGROUND_SERVICE_SPECIAL_USE` | 音乐播放服务、悬浮窗服务、桌宠服务 | 用户主动开启对应功能时 |

> 应用允许明文 HTTP 请求（部分局域网 MCP 服务器只有 `http://`）；建议尽量用 `https://`，且只填写你信任的地址。

不使用无障碍、Shizuku、短信、通讯录与精确闹钟。完整说明见 [`PRIVACY.md`](PRIVACY.md)。

## 构建

- 工具链：AGP **9.4.0**、Gradle **9.6.0**（wrapper 入库）、JDK **17**、Kotlin **2.4.10**（实测：AndroidX 1.20.0 / Room 2.8.5 / serialization 1.13.0 的元数据为 Kotlin 2.4，2.2.10 编译器无法读取）、`org.jetbrains.kotlin.plugin.compose` **2.4.10**、KSP **2.3.16**、Compose BOM **2026.12.00**。
- SDK：`compileSdk 37`（`compileSdkMinor = 1`，Compose 1.13.1 的 AAR 元数据要求 37.1+）/ `targetSdk 37` / `minSdk 26`（支持 Android 8.0 及以上）；需要 `platforms;android-37.0`（或 37.1）与 `build-tools;36.0.0`。
- 全部依赖版本锁在 `gradle/libs.versions.toml`，禁止 `latest.release` 与动态版本。

```bash
git clone https://github.com/HaiYanXian/DS
cd DS
./gradlew assembleDebug          # 生成 app/build/outputs/apk/debug/
./gradlew testDebugUnitTest      # JVM 单元测试
./gradlew lint                   # 静态检查
```

正式签名：复制 `keystore.properties.example` 为 `keystore.properties`（已被 `.gitignore` 忽略），填入你**本机**生成的 keystore 路径与口令；`app/build.gradle.kts` 会在该文件存在时自动配置 release `signingConfig`（不存在则 release 不签名）。`keystore.properties` 与 `.jks` 不入库、不上传。CI（`.github/workflows/ci.yml`）只跑 `lint + testDebugUnitTest + assembleDebug`，不接收任何签名密钥。

版本号单一来源：`:core:common` 的 `AppInfo.VERSION_CODE / VERSION_NAME`；`app/build.gradle.kts` 直接读取它，并在构建时校验 `update_notes.json` 的 `versionCode` 与之一致（不一致直接构建失败）。

## 协议

本项目以 **GPL-3.0** 发布，全文见 [`LICENSE`](LICENSE)。第三方依赖与参考项目见 [`THIRD_PARTY_NOTICES.md`](THIRD_PARTY_NOTICES.md)。

## 致谢

感谢以下开源项目与社区（仅参考设计思路，未复制代码，许可证核对见 THIRD_PARTY_NOTICES.md）：
OneBox、Klara1423/chinese-chess、sxwer001/gomoku、amo-tx/SudokuGame、zerocorecode/2048、Bhrgv-7/2048-game、leavesCZY/compose-multiplatform-tetris、whywhom/HuaRongDao、ajithvgiri/icora、YounesBouhouche/MusicPlayer、hitikem/Mineradio-Android、mohu-max/AIpet-Android、Terry-Blossom/OpenTokenUsage-for-Android、axkr/symja_android_library、FunnySaltyFish/Transtation-KMP、Hzx-lab-100/yici。
以及 Jetpack Compose、Material 3、Room、DataStore、Media3、Coil、Hilt、OkHttp、Tink、Symja 等开源库。

## 联系

建议箱：`mailto:a2158025652@Outlook.com`（标题「我对你的 DS 工具箱的建议」，仅调起系统邮件客户端）。
