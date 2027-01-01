# DS 工具箱

学生开发的免费开源 Android 工具箱（Kotlin + Jetpack Compose + Material 3，多模块 MVVM）。
协议：**GPL-3.0** ｜ 开源地址：https://github.com/HaiYanXian/DS

> 说明：本项目为独立新工程（包名 `com.wdsdgjx1.ds`），初始版本 `1.0.0`（versionCode 1）。
> 当前版本：**1.0.11 / versionCode 12**（`./gradlew assembleDebug testDebugUnitTest` 与 `:app:lintDebug` 均通过，真机覆盖安装验证；完整迭代记录见 [`docs/SPEC.md`](docs/SPEC.md)）。

## 截图（截图待补）

> 截图待补 —— `docs/screenshots/` 下 9 个占位目录已建，真机截图由用户手动补齐（AI 不伪造截图）。

| 文件 | 场景 |
|---|---|
| `docs/screenshots/01_splash_edxui.png` | EDXUI 启动加载页 |
| `docs/screenshots/02_home_default.png` | 主页默认主题 |
| `docs/screenshots/03_home_themes.png` | 8 套预设主题切换 |
| `docs/screenshots/04_customization.png` | 自定义分区 |
| `docs/screenshots/05_games.png` | 游戏列表 |
| `docs/screenshots/06_tools_math.png` | 数学计算机（含步骤） |
| `docs/screenshots/07_music_mini.png` | 底部迷你播放条 |
| `docs/screenshots/08_overlay.png` | 桌面悬浮窗 |
| `docs/screenshots/09_settings.png` | 设置页 |

## 当前进度（1.0.10 / versionCode 11）

- **模块**：9 个（`app`、`core:common`、`core:data`、`core:designsystem`、`feature:home`、`feature:games`、`feature:tools`、`feature:music`、`feature:overlay`）。
- **启动状态机**：免责声明 → 门禁 → 更新公告 → EDXUI 加载 → 主页；页面入栈/出栈与标签切换带过渡动画。
- **游戏（9 个）**：2048、中国象棋、五子棋、数独、扫雷、俄罗斯方块、华容道、贪吃蛇、飞机大战；每个游戏都有「开始门」（选难度 / 继续存档），支持随时存档、多存档位与最高分。
- **工具**：应用缓存数据清理、倒数日（Room 表已建，提醒调度尚未接入）；数学计算机、翻译、字典仍为占位页。
- **音乐**：Media3 本地播放 + MediaSessionService + 通知栏控制，应用专属目录与 SAF 选文件，歌词读取同名 `.lrc`。
- **悬浮窗**：用户主动开启的桌面悬浮面板，可拖拽、贴边、位置记忆，可收起为小胶囊、展开为完整面板（含音乐控制与 Token 卡片，在线 AI 用量统计尚未接入，当前恒为 0）。
- **存储**：Room schema **v3**（9 张表，`MIGRATION_1_2`、`MIGRATION_2_3`，不使用 destructive migration）、DataStore 集中管理偏好。
- **存档写入**：所有小游戏的存档 / 最高分统一走 `GameSaveWriter`（进程级单协程 FIFO 队列，节流 3s，退出/暂停强制写），不再出现「退出丢存档」「清档后又被写回」。
- **本地日志**：设置里的「本地日志写入」开关现在真的生效——写入 `files/logs/ds.log`（单文件 512 KB 轮转，写前脱敏）。
- **测试与检查**：`testDebugUnitTest` 66 个用例通过（新增存档字段/读档校验/象棋 AI 走法回归 8 例）；`:app:lintDebug` 6 warning / 0 error。
- **尚未实现（占位）**：数学计算机、翻译、字典、倒数日提醒调度、在线 AI 对话与 Token 统计、在线音乐账号源、「随机相册图」取图、应用图标排序与桌面图标切换。

## 功能

- **主页**：8 套预设主题 + 自定义主色/背景（纯色或本地图片，PickVisualMedia 持久化 URI）、深色三态、底部三页（首页/悬浮窗/设置）、底部迷你音乐播放条、汉堡菜单（更多软件 / 更换背景 / 建议箱）；「随机相册图」目前仅为权限开关。
- **每日一言**：本地 20 条兜底 + Room 自定义条目表（自定义条目暂无 UI 入口），同日缓存、可「换一句」；跨零点回到前台自动换新一天。应用当前无任何联网代码。
- **游戏**：2048（完整撤销 + 最高分 + 4096+ 继续合并 + 滑行动画）、中国象棋与五子棋（各三档 AI + 双人，纯 Kotlin Minimax + Alpha-Beta + 简单评估）、数独（唯一解生成）、扫雷、俄罗斯方块、华容道、贪吃蛇、飞机大战。
- **工具**：应用缓存数据清理（只清应用专属缓存，不动系统 Download 与数据库）、倒数日（Room 存事件，提醒调度未接入）；数学计算机、翻译、字典目前是占位页，将在后续阶段实现。
- **音乐**：Media3 本地播放 + MediaSessionService + 通知栏控制，应用专属目录与 SAF 选文件，歌词读取同名 `.lrc`；在线音乐账号源尚未接入。
- **悬浮窗**：用户主动开启的桌面悬浮控制面板（可收起/展开、拖拽贴边、位置记忆、音乐控制、Token 卡片）；在线 AI 对话尚未接入，Token 卡片当前恒显示 0。
- **可延后（未完成，勿当作已完成）**：「2048新」隐藏入口、象棋长将/长捉/三次重复完整棋规、在线音乐账号源扩展、更多翻译官方引擎。
- **简化说明**：象棋/五子棋首版棋规为简化版（不含长将/长捉/三次重复），AI 为 Minimax + Alpha-Beta + 简单局面评估；数独生成唯一解在 `Dispatchers.Default` 执行且可取消。

## 权限

| 权限 | 用途 | 申请时机 |
|---|---|---|
| `POST_NOTIFICATIONS` | 音乐通知、倒数日提醒 | 首次播放音乐 / 首次创建倒数日提醒前 |
| `SYSTEM_ALERT_WINDOW` | 悬浮窗 | 用户主动开启悬浮窗时 |
| `READ_MEDIA_IMAGES`（33+） / `READ_EXTERNAL_STORAGE`（≤32） | 随机相册背景图 | 仅用户主动打开「随机相册图」开关时 |
| `FOREGROUND_SERVICE` / `FOREGROUND_SERVICE_MEDIA_PLAYBACK` / `FOREGROUND_SERVICE_SPECIAL_USE` | 音乐播放服务、悬浮窗服务 | 用户主动开启对应功能时 |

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
