# DS 工具箱 · 规格与 P0 骨架（本轮：规格 + 仓库初始化文件，不含业务代码）

> 说明：本文件是从 P0 开始的**历史设计/迭代日志**（已归档到 1.0.11）。最新的功能与实际状态以仓库 `README.md` 为准。

- 包名：`com.wdsdgjx1.ds`
- 初始版本：`versionName = "1.0.0"` / `versionCode = 1`（独立新工程，不沿用 helloandroid 的 versionCode 2）
- 协议：GPL-3.0；仓库：`https://github.com/HaiYanXian/DS`（Public）
- 当前状态：**P0 第一步「环境预检」= 环境阻塞（见第 0 节）**。本轮未创建任何业务 `.kt`，未改动 `/root/projects/helloandroid`。

---

## 0. P0 第一步：执行环境预检（实际执行，原始输出留证）

### 0.1 实际执行的命令 + 原始输出

| 检查项 | 命令 | 原始输出（实测） |
|---|---|---|
| JDK | `java -version` | `openjdk version "17.0.21.1" 2026-11-17` / `OpenJDK Runtime Environment (build 17.0.21.1+2-alpine-r0)` |
| Gradle（环境自带） | `/opt/gradle-8.7/bin/gradle --version` | `Gradle 8.7`（非 9.6.0） |
| Gradle 9.6.0 | 从镜像下载并解包到 `/opt/gradle-9.6.0`，`/opt/gradle-9.6.0/bin/gradle --version` | `Gradle 9.6.0`（JDK 17 下正常启动，实测可跑构建） |
| wrapper | `ls gradlew gradle/wrapper` | 现工程 `/root/projects/helloandroid`：`No such file or directory`（DS 工程尚未创建，因此也没有 wrapper） |
| SDK 已装组件 | `sdkmanager --list_installed` | `build-tools;34.0.0` / `platform-tools 37.0.3` / `platforms;android-34`（仅此 3 项） |
| `platforms;android-37.0` | 对照 `sdkmanager --list_installed` + 腾讯 SDK 仓库清单 `repository2-3.xml` | 本机**未安装**；仓库清单中存在 `path="platforms;android-37.0"`（另见 37.1 / 37.2），**确认准确包名就是 `platforms;android-37.0`** |
| `build-tools;36.0.0` | 同上 | 本机**未安装**；仓库清单中存在 `build-tools;36.0.0`（还有 36.1.0 / 37.0.0） |
| Google Maven 可达性 | `curl https://dl.google.com/dl/android/maven2/com/android/tools/build/gradle/maven-metadata.xml` | `curl: (6) Could not resolve host: dl.google.com (Domain name not found)` ❌；`sdkmanager --list` 同样 `UnknownHostException: dl.google.com` |
| 镜像可达性 | 阿里云 Google 镜像 | ✅ `http=200`，AGP 元数据 25,709 字节，包含 `<version>9.4.0</version>` |
| Compose BOM 可达性 | 阿里云 Google 镜像 `androidx/compose/compose-bom/maven-metadata.xml` + `compose-bom-2026.12.00.pom` | ✅ 存在 `2026.12.00`；pom 可获取（约束 `androidx.compose.animation:animation:1.13.1` 等） |
| Kotlin 2.2.10 | `repo1.maven.org/.../kotlin-gradle-plugin/maven-metadata.xml` | ✅ 存在 `2.2.10` |
| Compose 编译器插件 | `repo1.maven.org/.../org.jetbrains.kotlin.plugin.compose.gradle.plugin/2.2.10/...pom` | ✅ `http=200`（1455 字节，真实存在） |
| KSP（Kotlin 2.2.10 配套） | `repo1.maven.org/.../symbol-processing-gradle-plugin/maven-metadata.xml` | ✅ 存在 `2.2.10-2.0.2` |
| AGP→最低 Gradle | 解包 `com.android.tools.build:gradle:9.4.0`，`javap -c ... VersionCheckPlugin` | 常量池含字面量 `"9.6.0"` → 最低 Gradle 9.6.0 |
| AGP→API 上限 | 解包其依赖 `sdklib:32.4.0`，`javap -constants com/android/sdklib/SdkVersionInfo` | `HIGHEST_KNOWN_API=37`、`HIGHEST_KNOWN_STABLE_API=37`、`HIGHEST_SUPPORTED_API=37` |
| 设备侧工具 | `adb version` / `adb devices`（用 qemu 跑 x86_64 二进制） | `adb version` 可打印 `1.0.41 / 37.0.3`；`adb devices` → `ADB server didn't ACK` / `* failed to start daemon` ❌（proot 无 `/dev/binder`、无 `pm`/`am`、无 `/system`） |
| 设备等价能力 | `system_tools:get_device_info` | ✅ 可用：`Xiaomi / Redmi 25060RK16C (dali)`，`Android 17`，`sdkVersion 37`，`arm64-v8a`（**来自 get_device_info，不是 adb getprop**） |
| 安装能力 | `system_tools:install_app`（历史已验证） | ✅ 可打开系统安装器（需用户手动确认） |
| 工作区已有工程 | `ls /root/projects` | 仅 `helloandroid`（AGP 8.2.2 / Kotlin 1.9.22 / compileSdk 34），按要求**不改动** |

设备侧能力分级：**第 (2) 级**（adb 不可用，但有 `install_app` / `get_device_info`）。→ 安装由 `install_app` 触发、用户手动确认；应用打开与操作由用户执行并回传；`dumpsys` / `adb logcat` 一律标「未验证」。

### 0.2 阻塞项清单 + 补齐步骤（本阶段标记：**环境阻塞**）

| # | 阻塞项 | 影响 | 补齐步骤 |
|---|---|---|---|
| B1 | `dl.google.com` DNS 不可解析 | Gradle 无法解析 AGP 9.4.0 插件标记、AndroidX/Room/Media3/Compose BOM 等依赖；`sdkmanager` 无法下载任何 SDK 包 | 二选一：(a) 让本机可访问 Google Maven / dl.google.com；(b) 在**用户本机** `~/.gradle/init.gradle` 里把 `google()`/`mavenCentral()` 重定向到可用镜像（严禁写进仓库 `settings.gradle.kts`）并预置离线依赖缓存 |
| B2 | 缺 `platforms;android-37.0` | `compileSdk = 37` / `targetSdk = 37` 无法满足 | `sdkmanager "platforms;android-37.0"`（需 B1；或从可达镜像/另一台机器拷入 `$ANDROID_HOME/platforms/android-37.0`） |
| B3 | 缺 `build-tools;36.0.0`（AGP 9.4.0 实测最低 Build Tools） | 构建在 `:app:compileDebugJavaWithJavac` 依赖解析阶段失败：`Failed to find Build Tools revision 36.0.0` | `sdkmanager "build-tools;36.0.0"`（需 B1） |
| B4 | 工程无 Gradle wrapper，环境自带 8.7 | 不满足「wrapper 入库、禁止依赖环境 Gradle」 | P0 落地后用 `gradle wrapper --gradle-version 9.6.0` 生成 `gradlew` / `gradle/wrapper/*` 并提交（Gradle 9.6.0 发行包已实测可下载、可在 JDK 17 运行） |
| B5 | AGP 9.4.0 的默认 Build Tools / Kotlin / KSP / Hilt 配套未实测 | 组合自洽但未编译验证（见第 2 节各版本标注） | B1–B3 解决后，P0 第一件事跑 `./gradlew assembleDebug` 实测，若 Kotlin 2.2.10 / KSP 2.2.10-2.0.2 / Hilt 2.61 与 AGP 9.4.0 不兼容，按实测配套版本改锁并在报告说明（**不得降低 compileSdk/targetSdk/AGP/Gradle**） |

> 禁止事项已遵守：未降低任何版本换取出包；「版本组合自洽」**不写成**「P0 已通过」。

### 0.3 未执行项及原因（与「预期」严格区分）

| 未执行项 | 原因 | 预期命令 / 预期输出（**预期**，来源） |
|---|---|---|
| `./gradlew assembleDebug` / `testDebugUnitTest` / `lint` | DS 工程尚未创建 + B1–B4 阻塞 | `./gradlew :app:assembleDebug` → 预期 `BUILD SUCCESSFUL`（来源：AGP/Gradle 常规行为，未实测） |
| `adb devices` / `adb shell getprop ...` / `adb logcat` / `dumpsys meminfo` 等 | adb server 无法启动（无 `/dev/binder`） | `adb devices` → 预期列出 1 台设备；`adb shell getprop ro.build.version.release` → 预期 `17`、`ro.product.model` → 预期 `25060RK16C`（来源：`get_device_info`，非 adb 实测） |
| 真机冒烟用例矩阵、性能对照 | 无 adb；且应用尚未构建 | 按第 8 节 / 规格【性能测量协议】执行，现全部标「待真机验证 / 未验证」 |

---

## 1. 模块划分与依赖方向

```
:app                    应用壳：Application、MainActivity、NavHost、Manifest、DI 根
:core:common            纯 Kotlin：AppError、Result 封装、Logger 接口、Dispatcher/Clock 注入、Route 定义、GatekeeperConst、SettingsKeys
:core:data              Room（8 表 Entity+DAO+Database）、DataStore 偏好、Repository、网络客户端、错误映射
:core:designsystem      Material3 主题（ThemePreset 8 套 / Color / Type / Shape）、通用组件、图标、EDXUI 加载页组件
:feature:home           主页、汉堡菜单、每日一言、更多软件、更换背景、自定义设置、设置页、免责声明/门禁/更新公告
:feature:games          象棋、五子棋、数独、扫雷、2048、俄罗斯方块、华容道
:feature:tools          数学计算机、翻译、字典、倒数日
:feature:music          Media3 播放、MediaSessionService、迷你播放条、网络账号登录（WebView + CookieManager）
:feature:overlay        悬浮窗 Service + WindowManager + ComposeView、迷你菜单、Token 卡片
```

依赖方向（单向，`feature → core`，禁止反向）：

```
:app ──► :feature:{home,games,tools,music,overlay} ──► :core:{designsystem,data} ──► :core:common
:core:data ──► :core:common
:core:designsystem ──► :core:common
feature 之间互不依赖（跨模块跳转经 Route 常量 + 回调/共享 Repository）
:core 模块不反向依赖 :app / feature；不直接引用 Activity 等生命周期对象（除 Application Context 之外由 DI 提供）
```

---

## 2. `libs.versions.toml` 与各模块 `build.gradle.kts` 关键片段

> 所有版本均为**仓库元数据实测存在**的值（见 0.1）。未标注的均为「P0 需编译验证」。
> 禁止 `latest.release` 与动态版本（`+` / `[1.0,)` 等）。

### 2.1 `gradle/libs.versions.toml`

```toml
[versions]
# 工具链（锁定，禁止改动：见规格硬约束）
agp = "9.4.0"
kotlin = "2.2.10"
ksp = "2.2.10-2.0.2"          # 与 Kotlin 2.2.10 配套（元数据存在）；需在 P0 编译验证
gradleWrapper = "9.6.0"        # AGP 9.4.0 实测最低 Gradle（VersionCheckPlugin 常量 "9.6.0"）
composeBom = "2026.12.00"      # 元数据与 pom 均已实测存在
# AndroidX（Google Maven 元数据实测最新稳定版）
coreKtx = "1.20.0"
activityCompose = "1.13.1"
lifecycle = "2.11.1"
navigationCompose = "2.10.2"
room = "2.8.5"
datastore = "1.3.0"
media3 = "1.11.2"
work = "2.12.0"
androidxTestJunit = "1.3.0"
# 三方
coil = "3.7.0"                 # io.coil-kt.coil3
tink = "1.24.0"
hilt = "2.61"                  # 需在 P0 编译验证与 AGP 9.4.0/JDK 17 兼容性
kotlinxSerialization = "1.13.0"
coroutines = "1.11.0"
okhttp = "5.5.1"
symja = "3.2.0"                # org.matheclipse:matheclipse-core / -parser
# 测试
junit = "4.13.2"
turbine = "1.2.1"
mockk = "1.14.13"
robolectric = "4.18.1"

[plugins]
android-application = { id = "com.android.application", version.ref = "agp" }
kotlin-android = { id = "org.jetbrains.kotlin.android", version.ref = "kotlin" }
kotlin-compose = { id = "org.jetbrains.kotlin.plugin.compose", version.ref = "kotlin" }
kotlin-serialization = { id = "org.jetbrains.kotlin.plugin.serialization", version.ref = "kotlin" }
ksp = { id = "com.google.devtools.ksp", version.ref = "ksp" }
hilt = { id = "com.google.dagger.hilt.android", version.ref = "hilt" }

[libraries]
androidx-core-ktx = { group = "androidx.core", name = "core-ktx", version.ref = "coreKtx" }
androidx-activity-compose = { group = "androidx.activity", name = "activity-compose", version.ref = "activityCompose" }
androidx-lifecycle-runtime-compose = { group = "androidx.lifecycle", name = "lifecycle-runtime-compose", version.ref = "lifecycle" }
androidx-lifecycle-viewmodel-compose = { group = "androidx.lifecycle", name = "lifecycle-viewmodel-compose", version.ref = "lifecycle" }
androidx-navigation-compose = { group = "androidx.navigation", name = "navigation-compose", version.ref = "navigationCompose" }
androidx-room-runtime = { group = "androidx.room", name = "room-runtime", version.ref = "room" }
androidx-room-ktx = { group = "androidx.room", name = "room-ktx", version.ref = "room" }
androidx-room-compiler = { group = "androidx.room", name = "room-compiler", version.ref = "room" }
androidx-room-testing = { group = "androidx.room", name = "room-testing", version.ref = "room" }
androidx-datastore-preferences = { group = "androidx.datastore", name = "datastore-preferences", version.ref = "datastore" }
androidx-media3-exoplayer = { group = "androidx.media3", name = "media3-exoplayer", version.ref = "media3" }
androidx-media3-session = { group = "androidx.media3", name = "media3-session", version.ref = "media3" }
androidx-media3-ui = { group = "androidx.media3", name = "media3-ui", version.ref = "media3" }
androidx-work-runtime-ktx = { group = "androidx.work", name = "work-runtime-ktx", version.ref = "work" }
androidx-test-ext-junit = { group = "androidx.test.ext", name = "junit", version.ref = "androidxTestJunit" }
compose-bom = { group = "androidx.compose", name = "compose-bom", version.ref = "composeBom" }
compose-ui = { group = "androidx.compose.ui", name = "ui" }
compose-ui-graphics = { group = "androidx.compose.ui", name = "ui-graphics" }
compose-ui-tooling-preview = { group = "androidx.compose.ui", name = "ui-tooling-preview" }
compose-ui-tooling = { group = "androidx.compose.ui", name = "ui-tooling" }
compose-ui-test-junit4 = { group = "androidx.compose.ui", name = "ui-test-junit4" }
compose-ui-test-manifest = { group = "androidx.compose.ui", name = "ui-test-manifest" }
compose-material3 = { group = "androidx.compose.material3", name = "material3" }
coil-compose = { group = "io.coil-kt.coil3", name = "coil-compose", version.ref = "coil" }
coil-network-okhttp = { group = "io.coil-kt.coil3", name = "coil-network-okhttp", version.ref = "coil" }
tink-android = { group = "com.google.crypto.tink", name = "tink-android", version.ref = "tink" }
hilt-android = { group = "com.google.dagger", name = "hilt-android", version.ref = "hilt" }
hilt-compiler = { group = "com.google.dagger", name = "hilt-android-compiler", version.ref = "hilt" }
kotlinx-serialization-json = { group = "org.jetbrains.kotlinx", name = "kotlinx-serialization-json", version.ref = "kotlinxSerialization" }
kotlinx-coroutines-android = { group = "org.jetbrains.kotlinx", name = "kotlinx-coroutines-android", version.ref = "coroutines" }
kotlinx-coroutines-test = { group = "org.jetbrains.kotlinx", name = "kotlinx-coroutines-test", version.ref = "coroutines" }
okhttp = { group = "com.squareup.okhttp3", name = "okhttp", version.ref = "okhttp" }
symja-core = { group = "org.matheclipse", name = "matheclipse-core", version.ref = "symja" }
symja-parser = { group = "org.matheclipse", name = "matheclipse-parser", version.ref = "symja" }
junit = { group = "junit", name = "junit", version.ref = "junit" }
turbine = { group = "app.cash.turbine", name = "turbine", version.ref = "turbine" }
mockk = { group = "io.mockk", name = "mockk", version.ref = "mockk" }
robolectric = { group = "org.robolectric", name = "robolectric", version.ref = "robolectric" }
```

### 2.2 根 `build.gradle.kts`

```kotlin
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.hilt) apply false
}
```

### 2.3 `settings.gradle.kts`（仅公共仓库，禁止内网镜像/凭据）

```kotlin
pluginManagement {
    repositories { google(); mavenCentral(); gradlePluginPortal() }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories { google(); mavenCentral() }
}
rootProject.name = "ds-toolbox"
include(
    ":app",
    ":core:common", ":core:data", ":core:designsystem",
    ":feature:home", ":feature:games", ":feature:tools", ":feature:music", ":feature:overlay",
)
```

### 2.4 `gradle.properties`（只放通用项）

```properties
org.gradle.jvmargs=-Xmx2048m -Dfile.encoding=UTF-8
android.useAndroidX=true
kotlin.code.style=official
android.nonTransitiveRClass=true
```
> 禁止提交 `android.aapt2FromMavenOverride`、镜像地址、代理与任何凭据；本机适配只写 `~/.gradle/gradle.properties` 或全局 init script。

### 2.5 `gradle/wrapper/gradle-wrapper.properties`

```properties
distributionBase=GRADLE_USER_HOME
distributionPath=wrapper/dists
distributionUrl=https\://services.gradle.org/distributions/gradle-9.6.0-bin.zip
networkTimeout=10000
validateDistributionUrl=true
zipStoreBase=GRADLE_USER_HOME
zipStorePath=wrapper/dists
```
（`gradlew`、`gradlew.bat`、`gradle-wrapper.jar` 随工程一并入库；由 `gradle wrapper --gradle-version 9.6.0` 生成。）

### 2.6 `app/build.gradle.kts`（关键片段）

```kotlin
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
}

val keystoreProps = Properties().apply {
    val f = rootProject.file("keystore.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}

android {
    namespace = "com.wdsdgjx1.ds"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.wdsdgjx1.ds"
        minSdk = 31
        targetSdk = 37
        versionCode = 1
        versionName = "1.0.0"
        vectorDrawables { useSupportLibrary = false }
    }

    signingConfigs {
        create("release") {
            // 缺 keystore.properties 时不配置（正式签名包只能由用户本机生成）
            keystoreProps.getProperty("storeFile")?.let {
                storeFile = rootProject.file(it)
                storePassword = keystoreProps.getProperty("storePassword")
                keyAlias = keystoreProps.getProperty("keyAlias")
                keyPassword = keystoreProps.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            if (keystoreProps.getProperty("storeFile") != null) signingConfig = signingConfigs.getByName("release")
        }
        debug { applicationIdSuffix = ".debug" }
    }

    buildFeatures { compose = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
    arg("room.generateKotlin", "true")
}

dependencies {
    implementation(project(":core:common"))
    implementation(project(":core:data"))
    implementation(project(":core:designsystem"))
    implementation(project(":feature:home"))
    implementation(project(":feature:games"))
    implementation(project(":feature:tools"))
    implementation(project(":feature:music"))
    implementation(project(":feature:overlay"))

    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.material3)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    implementation(libs.androidx.work.runtime.ktx)

    testImplementation(libs.junit)
    testImplementation(libs.turbine)
    testImplementation(libs.mockk)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.robolectric)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(platform(libs.compose.bom))
    androidTestImplementation(libs.compose.ui.test.junit4)
    debugImplementation(libs.compose.ui.tooling)
    debugImplementation(libs.compose.ui.test.manifest)
}
```

### 2.7 feature 模块 `build.gradle.kts`（统一模板，以 `:feature:games` 为例）

```kotlin
plugins {
    alias(libs.plugins.android.library)   // 需在 libs.versions.toml 补 android-library 插件条目（同 agp 版本）
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.hilt)
    alias(libs.plugins.ksp)
}

android {
    namespace = "com.wdsdgjx1.ds.feature.games"
    compileSdk = 37
    defaultConfig { minSdk = 31 }
    buildFeatures { compose = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}

dependencies {
    implementation(project(":core:common"))
    implementation(project(":core:data"))
    implementation(project(":core:designsystem"))
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.material3)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    testImplementation(libs.junit)
}
```
`:core:designsystem` 同理；`:core:data` 用 `android.library` + kotlin-android + ksp（Room 编译器）+ serialization；`:core:common` 用 `kotlin("jvm")` 纯 JVM 模块（无 Android 依赖，便于 JVM 单测）。

> 需在 `[plugins]` 追加：`android-library = { id = "com.android.library", version.ref = "agp" }`（P0 写入时补，值同 agp=9.4.0）。

---

## 3. 目录结构

```
ds-toolbox/
├── settings.gradle.kts / build.gradle.kts / gradle.properties
├── gradlew / gradlew.bat / gradle/wrapper/{gradle-wrapper.jar,gradle-wrapper.properties}
├── gradle/libs.versions.toml
├── keystore.properties.example        # 仅示例，真实 keystore.properties 被 .gitignore 忽略
├── .gitignore
├── LICENSE                            # GPL-3.0 全文
├── README.md / PRIVACY.md / THIRD_PARTY_NOTICES.md
├── .github/workflows/release.yml
├── docs/screenshots/
│   ├── 01_splash_edxui/README.md … 09_settings/README.md   # 9 个目录；1.0.16 已补 02/04/09 三张真机截图（目录内 PNG，删除对应 README），其余 6 个仍为占位（不伪造截图）
├── app/
│   ├── build.gradle.kts / proguard-rules.pro
│   └── src/main/
│       ├── AndroidManifest.xml
│       ├── java/com/wdsdgjx1/ds/{DsApp.kt,MainActivity.kt,di/,nav/}
│       └── res/{mipmap-anydpi-v26,mipmap-{mdpi,hdpi,xhdpi,xxhdpi,xxxhdpi},values,values-en,raw/update_notes.json,xml/}
├── core/
│   ├── common/src/main/kotlin/com/wdsdgjx1/ds/core/common/
│   │   ├── AppError.kt, ResultExt.kt, Logger.kt, Dispatchers.kt (注入点), Clock.kt
│   │   ├── GatekeeperConst.kt           # FIRST_LAUNCH_PASSWORD = "WDSd1g1?" 唯一字面量
│   │   ├── SettingsKeys.kt, Route.kt, AppConstants.kt
│   │   └── src/test/kotlin/…            # AppError 映射 / 状态机规则单测
│   ├── data/src/main/kotlin/com/wdsdgjx1/ds/core/data/
│   │   ├── db/{DsDatabase.kt,Converters.kt,entity/*.kt,dao/*.kt}
│   │   ├── datastore/{SettingsStore.kt,CrashFlagStore.kt,LogPrefsStore.kt}
│   │   ├── repo/{SettingsRepository.kt,CustomizationRepository.kt,QuoteRepository.kt,...}
│   │   ├── net/{HttpClient.kt,NetworkPolicy.kt,AiApiClient.kt}
│   │   └── security/{KeyStoreCipher.kt,TinkAeadStore.kt}
│   │   └── schemas/…                    # Room exportSchema=true 输出（1.json 等）
│   ├── designsystem/src/main/kotlin/com/wdsdgjx1/ds/core/designsystem/
│   │   ├── theme/{ThemePreset.kt,Color.kt,Type.kt,Shape.kt,DsTheme.kt}
│   │   └── component/{EdxLoadingPage.kt,DsTopBar.kt,DsBottomBar.kt,MiniPlayerBar.kt,...}
├── feature/{home,games,tools,music,overlay}/src/main/kotlin/com/wdsdgjx1/ds/feature/<name>/
│   ├── ui/ (Compose Screen) + viewmodel/ (Vm + UiState) + domain/ (规则/引擎)
│   └── src/test/kotlin/…                # 每游戏核心规则单测
└── sharedTest/  (跨模块共享测试工具，按需)
```

---

## 4. Manifest 权限清单及理由

| 权限 | 使用范围 | 申请时机（禁止启动时批量弹窗） | Manifest 注释要点 |
|---|---|---|---|
| `INTERNET` | 每日一言、在线翻译/字典、在线音乐账号官方登录页 | 安装时声明 | 仅用于上述用户主动发起的请求 |
| `ACCESS_NETWORK_STATE` | 判断网络可用性做降级 | 安装时声明 | 不做统计 |
| `POST_NOTIFICATIONS` | 音乐播放通知、倒数日提醒 | 首次播放音乐 / 首次创建倒数日提醒前 | 拒绝不崩溃，不反复弹窗 |
| `SYSTEM_ALERT_WINDOW` | 悬浮窗（用户主动开启） | 用户点开「开启悬浮窗」时 | 拒绝给引导，不反复弹窗 |
| `READ_MEDIA_IMAGES` (33+) | 「随机相册图」开关、本地图片背景 | 仅用户主动打开「随机相册图」开关时 | 仅用于用户主动开启的随机相册背景图，不上传、不后台扫描 |
| `READ_EXTERNAL_STORAGE` (maxSdk=32) | 同上（API 31/32 兼容） | 同上 | 同上 |
| `FOREGROUND_SERVICE` | 音乐播放 / 悬浮窗前台服务 | 安装时声明 | 仅用户主动开启时运行 |
| `FOREGROUND_SERVICE_MEDIA_PLAYBACK` | Media3 `MediaSessionService`（mediaPlayback） | 随播放启动 | 通知栏控制 |
| `FOREGROUND_SERVICE_SPECIAL_USE` | 悬浮窗前台服务（specialUse + `<property PROPERTY_SPECIAL_USE_FGS_SUBTYPE value="user_initiated_overlay_control"/>`） | 用户开启悬浮窗时 | 用户主动开启的桌面悬浮控制面板，用于音乐控制与快捷入口，不常驻保活 |

Manifest 基线：`android:usesCleartextTraffic="false"`、`android:allowBackup="false"`；所有组件显式声明 `android:exported`；`MainActivity` 不带 LAUNCHER，多个 `activity-alias` 预置（至少一个 alias 带 MAIN/LAUNCHER）。
**禁止**：无障碍、Shizuku、短信、通讯录、精确闹钟（`SCHEDULE_EXACT_ALARM`）。

---

## 5. 启动状态机

```
App 冷启动
 ├─ 读 DataStore：disclaimerAccepted / gatePassed / lastSeenUpdateNotesVersion / crashPendingFlag
 ├─ [未接受免责声明] → 免责声明页（勾选 + 确认；末行必须为「首次使用密码：WDSd1g1?」，文案与校验同源 GatekeeperConst.FIRST_LAUNCH_PASSWORD）
 │     └─ 勾选并确认 → 写 disclaimerAccepted=true → 下一步
 ├─ [gatePassed == false] → 门禁页（输入固定密码 WDSd1g1?，大小写敏感，用户不可修改）
 │     ├─ 错误 → 行内错误提示（不锁死、不记录失败次数上限以外的数据），可重试
 │     └─ 正确 → 写 gatePassed=true → 下一步
 ├─ [更新公告] res/raw/update_notes.json 的 versionCode > lastSeenUpdateNotesVersion（首装亦触发）
 │     └─ 弹窗（zh/en 文案）→ 点「我已知晓」或点空白关闭 → 写 lastSeenUpdateNotesVersion → 下一步
 ├─ EDXUI 加载页（Compose 自绘：深色底 + 浅色半透明覆盖层 + 黑色等宽日志 + 进度条；最短 1.5s、最长 2.5s，与真实初始化并行；日志复用 Logger；配色/时长按自定义开关）
 └─ 主页（Navigation Compose: home）
      └─ [crashPendingFlag == true] 仅在下次启动提示一次崩溃记录，可清除（清 DataStore 标记）
```
- 已通过门禁的用户版本更新后**不再**重复验密。
- 冷启动顺序固定：免责 → 门禁 → 公告 → EDXUI → 主页。

---

## 6. Room 表结构（v1 定稿，`exportSchema = true`，P0 只出 Entity + DAO 骨架）

| # | 表名 | 列（主键加粗） | 索引 / 外键 / 级联 |
|---|---|---|---|
| 1 | `quote_cache` | **date** (TEXT, PK, `yyyy-MM-dd`)、content (TEXT)、source (TEXT)、shown (INTEGER 0/1) | 无（单行/日） |
| 2 | `quote_custom` | **id** (INTEGER PK autoGenerate)、content (TEXT NOT NULL)、createdAt (INTEGER) | 无 |
| 3 | `countdown_event` | **id** (INTEGER PK autoGenerate)、title (TEXT)、targetDate (INTEGER 纪元日)、remindEnabled (INTEGER)、remindLeadDays (INTEGER 默认 0/1) | index(targetDate) |
| 4 | `game_highscore` | **gameType** (TEXT PK)、highScore (INTEGER)、updatedAt (INTEGER) | gameType 覆盖 2048 等 |
| 5 | `game_save` | **id** (INTEGER PK autoGenerate)、gameType (TEXT)、board (TEXT 序列化 JSON)、progress (INTEGER)、savedAt (INTEGER) | unique index(gameType) 或 index(gameType)；1:0..N 到 highscore 不建 FK（跨表无强关系） |
| 6 | `token_usage` | **id** (INTEGER PK autoGenerate)、inputTokens (INTEGER)、outputTokens (INTEGER)、cacheTokens (INTEGER)、model (TEXT)、timestamp (INTEGER) | index(timestamp) |
| 7 | `music_state` | **id** (INTEGER PK, 固定 1 单行)、playlistUri (TEXT)、currentIndex (INTEGER)、positionMs (INTEGER)、isPlaying (INTEGER) | 无（单行表） |
| 8 | `overlay_position` | **id** (INTEGER PK, 固定 1)、x (INTEGER)、y (INTEGER)、edge (TEXT)、width (INTEGER)、height (INTEGER)、alpha (REAL) | 无（单行表） |

- 职责边界：DataStore 只存偏好/开关/标记（含 disclaimerAccepted、gatePassed、updateNotesVersion、crashFlag、SettingsKeys 全部自定义项）；Room 只存上述 8 张表业务数据，禁止双写。
- Release 禁止 `fallbackToDestructiveMigration()`；首次 schema 变更提供 1→2 Migration 模板 + `MigrationTestHelper` 测试。
- 进程死亡恢复：悬浮窗（仅用户曾主动开启）、音乐队列/进度（此前在播放时）、游戏局面与最高分、全部自定义配置、每日一言同日缓存；恢复失败给提示 + 重置入口。

---

## 7. 页面路由表（`Route` 对象集中在 `:core:common`，命名「模块_页面」）

| 路由常量 | 路径/参数（类型安全序列化，不拼明文密钥） | 模块 |
|---|---|---|
| `Route.Splash` | `splash/edxui`（免责/门禁/公告为前置 state 而非独立业务路由，仍保留路由占位） | app |
| `Route.Home` | `home_main`（含汉堡菜单、每日一言、更多软件） | feature:home |
| `Route.HomeCustomization` | `home_customization`（自定义分区） | feature:home |
| `Route.Settings` | `home_settings`（头像/用户名、深色模式、桌面图标、开源地址、隐私政策、崩溃日志） | feature:home |
| `Route.GamesHub` | `games_hub` | feature:games |
| `Route.GameChess` | `games_chess?mode={mode}&difficulty={level}`（枚举序列化） | feature:games |
| `Route.GameGomoku` | `games_gomoku?mode={mode}&difficulty={level}` | feature:games |
| `Route.GameSudoku` | `games_sudoku?difficulty={level}` | feature:games |
| `Route.GameMines` | `games_mines?size={w,h}&mines={n}` | feature:games |
| `Route.Game2048` | `games_2048` | feature:games |
| `Route.GameTetris` | `games_tetris` | feature:games |
| `Route.GameHuarong` | `games_huarong` | feature:games |
| `Route.ToolsHub` | `tools_hub` | feature:tools |
| `Route.ToolMath` | `tools_math` | feature:tools |
| `Route.ToolTranslate` | `tools_translate` | feature:tools |
| `Route.ToolDictionary` | `tools_dictionary` | feature:tools |
| `Route.ToolCountdown` | `tools_countdown` | feature:tools |
| `Route.MusicHome` | `music_home`（底部迷你播放条为主入口，可展开） | feature:music |
| `Route.MusicLogin` | `music_login?platform={id}`（WebView 官方登录页，URL 白名单） | feature:music |
| `Route.OverlayPanel` | `overlay_panel`（底部三页之一「悬浮窗」） | feature:overlay |
| 返回栈 | 单 Activity；`NavHost` 默认栈；游戏页返回时若在局中先弹「退出/保留存档」；`activity-alias` 切换不重建栈（不杀进程，提示「图标将在桌面刷新后生效」） | — |

底部三页：首页 / 悬浮窗 / 设置（`home_main` / `overlay_panel` / `home_settings`）。

---

## 8. 分阶段实现计划（六阶段 + P0 骨架）

| 阶段 | 范围 | DoD |
|---|---|---|
| **P0 骨架** | 9 模块空壳、wrapper、libs.versions.toml、Room v1 Entity+DAO 骨架、AppError/Logger/Route/GatekeeperConst/SettingsKeys、仓库初始化文件、冒烟占位 | `./gradlew assembleDebug` + `testDebugUnitTest` 通过；真机能打开主页占位不闪退（无 adb → 待真机验证）。**当前状态：环境阻塞（0.2）** |
| **P1 启动** | 免责声明、门禁（单一常量）、EDXUI 加载页、更新公告（update_notes.json）、崩溃处理器 + DataStore 标记、二次启动直达 | 状态机单测 + Robolectric；手动真机验证 3–5 条 |
| **P2 主页** | 主页三页、8 套主题 + 深色三态、背景（渐变/纯色/本地 PickVisualMedia + takePersistableUriPermission / 随机相册图开关）、每日一言（多来源/超时/去重/自定义/本地 20 条）、图标网格排序 + 锁定、更多软件、建议箱 mailto、设置页、自定义分区 + 导入导出、语言三态 | 闸门②：主页与自定义可用 |
| **P3 游戏** | 象棋/五子棋三档 AI + 双人（Minimax + Alpha-Beta + 简单评估）、数独唯一解（Dispatchers.Default 可取消）、扫雷、2048（完整撤销 + 最高分 + 4096+）、俄罗斯方块、华容道 | 每个游戏核心规则单元测试全绿 |
| **P4 工具** | 数学计算机（Symja，一元一次/二次/分式步骤 + Canvas 平移缩放）、翻译（引擎抽象 + 降级链 + 自备 Key Tink 加密）、字典（离线优先 + 在线补充）、倒数日（Room + WorkManager，注明不保证精确时刻） | 规则/映射单测 + 降级路径测试 |
| **P5 音乐 + 悬浮窗** | Media3 + MediaSessionService + 通知栏；迷你播放条；网络账号登录（WebView 官方页 + CookieManager + Tink/Keystore 加密存储、可一键清除）；悬浮窗 Service + WindowManager + ComposeView（拖拽贴边/位置记忆/迷你菜单/音乐控制/Token 卡片口径） | 闸门③：悬浮窗与音乐播放实测通过（无 adb 时标待真机验证） |
| **P6 图标 + 打磨 + CI** | activity-alias 桌面图标切换（先启新再禁旧）、自适应图标全密度、截图占位与补齐、无障碍与 TalkBack、低性能模式、R8 keep 规则、release.yml（仅 assembleDebug + lint + testDebugUnitTest）、README/THIRD_PARTY_NOTICES 定稿 | 10 项发布检查清单全满足；闸门④上传前确认；闸门⑤正式签名前确认 |

---

## 9. 仓库初始化文件

已全部写入同目录 `repo-init/`，目录结构即为仓库根布局：

```
repo-init/
├── .gitignore
├── LICENSE                          # GPL-3.0 全文（35149 字节，取自 gnu.org 官方文本）
├── README.md
├── PRIVACY.md
├── THIRD_PARTY_NOTICES.md
├── keystore.properties.example
└── .github/workflows/release.yml
```

---

## 10. 参考项目许可证核对（初稿）

> 无法从仓库 LICENSE 文件确认的一律标「待核验」：本机访问 `api.github.com` 返回 `http=403`，无法在线读取各仓库 LICENSE，故下表**不臆造**许可证结论。

| # | 项目名 | 许可证 | 是否 GPL | 参考范围 | 是否复制代码 | 备注 |
|---|---|---|---|---|---|---|
| 1 | OneBox | 待核验 | 待核验 | 待核验（仓库 owner 未给出） | 否 | 需补全 owner/仓库地址 |
| 2 | Klara1423/chinese-chess | 待核验 | 待核验 | 象棋规则/AI 思路 | 否 | 仅参考设计 |
| 3 | sxwer001/gomoku | 待核验 | 待核验 | 五子棋 AI 思路 | 否 | 仅参考设计 |
| 4 | amo-tx/SudokuGame | 待核验 | 待核验 | 数独生成/唯一解思路 | 否 | 仅参考设计 |
| 5 | zerocorecode/2048 | 待核验 | 待核验 | 2048 合并与撤销思路 | 否 | 仅参考设计 |
| 6 | Bhrgv-7/2048-game | 待核验 | 待核验 | 2048 UI 形态参考 | 否 | 仅参考 UI |
| 7 | leavesCZY/compose-multiplatform-tetris | 待核验 | 待核验 | 俄罗斯方块 Compose 结构 | 否 | 仅参考结构 |
| 8 | whywhom/HuaRongDao | 待核验 | 待核验 | 华容道关卡与移动规则 | 否 | 仅参考设计 |
| 9 | ajithvgiri/icora | 待核验 | 待核验 | 图标/主题形态 | 否 | 仅参考 UI |
| 10 | YounesBouhouche/MusicPlayer | 待核验 | 待核验 | Media3 播放组织 | 否 | 仅参考设计 |
| 11 | hitikem/Mineradio-Android | 待核验 | 待核验 | 仅登录流程/UI 组织 | 否 | 不内置平台 Key |
| 12 | mohu-max/AIpet-Android | 待核验 | 待核验 | 悬浮窗形态 | 否 | 仅参考 UI |
| 13 | Terry-Blossom/OpenTokenUsage-for-Android | 待核验 | 待核验 | Token 统计口径 | 否 | 仅参考口径 |
| 14 | axkr/symja_android_library | 规格给定：整体 GPL-3.0，parser/core/external 为 LGPL-3.0（**仓库 LICENSE 文件待核验**） | 是 | 作为库依赖引入（非复制源码） | 否 | 依赖许可证矩阵中单列 |
| 15 | FunnySaltyFish/Transtation-KMP | 待核验 | 待核验 | 仅引擎抽象 | 否 | 不整包引入 |
| 16 | Hzx-lab-100/yici | 待核验 | 待核验 | 形态参考 | 否 | 仅参考 UI |

> 依赖许可证矩阵与 R8 keep 说明：Symja（GPL-3.0 整体 + LGPL-3.0 子模块）、Media3（Apache-2.0）、Room（Apache-2.0）、Coil（Apache-2.0）、Tink（Apache-2.0）、Hilt/Dagger（Apache-2.0）、OkHttp（Apache-2.0）、Kotlin/Compose（Apache-2.0）。以上许可证结论同为**待以 P0 依赖解析出的实际 pom 再核验**，P0 落地时以 `./gradlew :app:dependencies` 输出复核并在 `THIRD_PARTY_NOTICES.md` 落定。


---

## 11. P0 实施结果（实测更新）

- **工程位置**：`/root/projects/ds-toolbox`（9 模块：app + core:common/data/designsystem + feature:home/games/tools/music/overlay），已含 `gradlew`/`gradle/wrapper/*`、`LICENSE`(GPL-3.0)、`PRIVACY.md`、`THIRD_PARTY_NOTICES.md`、`.gitignore`、`keystore.properties.example`、`.github/workflows/release.yml`、`docs/screenshots/` 9 个占位。
- **环境阻塞已按环境本地方式解除（未入仓）**：
  - SDK：从腾讯镜像下载并校验 SHA1 后手动安装 `platforms;android-37.0`、`platforms;android-37.1`、`build-tools;36.0.0`（补齐 package.xml，`sdkmanager --list_installed` 已识别）。
  - aapt2：`~/.gradle/gradle.properties` → `android.aapt2FromMavenOverride=/root/tools/qemu36/aapt2`（qemu wrapper 跑 build-tools 36.0.0 的 aapt2）。
  - 仓库镜疑：`~/.gradle/init.d/mirrors.gradle`（阿里云 google/public/gradle-plugin 镜像）；仓库内 `settings.gradle.kts` 仍仅 `google()/mavenCentral()/gradlePluginPortal()`。
- **实测调整（按规格「先实测再锁死」条款）**：
  - Kotlin 2.2.10 → **2.4.10**（原因：AndroidX core-ktx 1.20.0 / Room 2.8.5 / kotlinx-serialization 1.13.0 依赖的 kotlin-stdlib 2.4.10 元数据版本 2.4.0，2.2.10 编译器只读到 2.3.0，报 Incompatible classes）；Compose 插件同步 **2.4.10**；KSP → **2.3.16**。
  - AGP 9.4.0 **内置 Kotlin**：不能再应用 `org.jetbrains.kotlin.android`（报 “extension 'kotlin' already registered”）；仅 Android 模块使用 AGP 内置 Kotlin + `kotlin.compose` 插件。
  - `compileSdk = 37` + `compileSdkMinor = 1`：Compose 1.13.1（BOM 2026.12.00）的 AAR 元数据要求 37.1+，仍属 API 37 家族，未降版本。
  - KSP 与内置 Kotlin 需 `android.disallowKotlinSourceSets=false`（仅此兼容项写入仓库 gradle.properties）。
  - DI：本轮用手工容器（`DsApp` 持有 `SettingsRepository` / `DsDatabase`）代替 Hilt，避免引入未实测的 Hilt 2.61 × AGP 9.4 组合；规格允许「编译不通过则改用等价手工容器并在报告说明」，后续可评估换回。
- **P0 验收（实测）**：
  - `./gradlew assembleDebug testDebugUnitTest` → `BUILD SUCCESSFUL in 25s`。
  - 单测：`core:common` 3/3 通过（门禁常量、启动状态机顺序、错误映射与日志脱敏）；`feature:games` 4/4 通过（2048 合并计分、无效移动不消耗撤销、连续撤销回起点、开局两格）；其余模块 NO-SOURCE。
  - APK：`app/build/outputs/apk/debug/app-debug.apk`（37.5 MB debug），badging：`com.wdsdgjx1.ds` / versionCode 1 / versionName 1.0.0 / minSdk 31 / targetSdk 37 / compileSdk 37 / label “DS 工具箱”；已复制到 `/sdcard/Download/ds-toolbox-1.0.0-debug.apk`。
  - Room schema 已导出：`core/data/schemas/com.wdsdgjx1.ds.core.data.db.DsDatabase/1.json`（8 表）。
  - 真机安装与打开：**待真机验证**（本环境 adb 不可用，仅能通过 `system_tools:install_app` 触发安装器由用户确认）。
  - `lint`：本轮未执行（如实标未验证）。
- **已实现功能（P0/P1 部分）**：启动状态机完整（免责声明 → 门禁 WDSd1g1? 单源常量 → 更新公告 res/raw/update_notes.json → EDXUI 加载最少 1.5s → 主页）；底部三页（首页/悬浮窗/设置）；8 套主题预设 + 深色三态持久化；2048 完整可玩（方向按钮 + 撤销）；各模块占位页不闪退；不会申请悬浮窗/通知权限，也不会启动任何后台服务（不影响手机日常使用）。
- **下一步**：P1 收尾与 P2（每日一言、背景图与随机相册图、图标网格、导入导出）；P3 其他游戏；P4 工具；P5 音乐/悬浮窗；P6 图标与 CI；每到闸门②③④⑤暂停等确认。


---

## 12. 增量迭代记录（versionCode 2 / 1.0.1）

- **新增功能**：
  - 每日一言：`core:data` 新增 `QuoteRepository`（同日缓存 `quote_cache` + 自定义条目 `quote_custom` + 本地 20 条兼底 `LocalQuotes`）；主页卡片 + 「换一句」按钮（手动换句会更新当日缓存）；离线可用，不依赖网络。
  - 倒数日：`CountdownRepository` + `CountdownScreen`（新增/列表/删除，日期 yyyy-MM-dd，Room 持久化，显示剩余/已过天数）。
  - 扫雷：`domain/Minesweeper.kt`（首次翻开必安全、无雷区洪泛展开、标记、胜负判定）+ `MinesScreen`（短按翻开、长按标记、重新开始）+ 4 条规则单测。
- **版本与公告**：`versionCode 1 → 2`、`versionName 1.0.0 → 1.0.1`，`res/raw/update_notes.json` 同步改 versionCode=2 与 zh/en 文案（首次安装或升级后会在启动时弹一次更新公告）。
- **实测**：`./gradlew assembleDebug testDebugUnitTest` → `BUILD SUCCESSFUL in 12s`；单测 **11/11 通过**（core:common 3、2048 4、Minesweeper 4）；`aapt2 dump badging` 确认 `versionCode 2 / versionName 1.0.1`；APK 已复制到 `/sdcard/Download/ds-toolbox-1.0.1-debug.apk` 并已打开安装器（需用户确认安装）。
- **仍未实现（保持占位）**：象棋/五子棋/数独/俄罗斯方块/华容道、数学计算机/翻译/字典、音乐、悬浮窗；在线一言源、背景图/相册图、图标排序、桌面图标切换、R8/CI 实跑、lint、性能对照。
- **不影响手机使用**：本版仍只声明 `INTERNET`（当前未发起任何网络请求），无悬浮窗/通知/前台服务；不写外部存储，无自动重启。


---

## 13. 增量迭代记录（versionCode 3 / 1.0.2）

- **新增**：
  - 五子棋 `domain/Gomoku.kt`（15×15，黑玩家/白 AI，五连判定，启发式评分选点；简单=随机、中等=启发式、困难=启发式+封堵优先；双人模式）+ `GomokuScreen`（棋盘点击、重新开始、模式/难度切换）。
  - 数独 `domain/Sudoku.kt`（`SudokuGenerator.generate` 在 `Dispatchers.Default` 上回溯生成并可 `ensureActive` 取消；逐格移除并用 `countSolutions(limit=2)` 保证唯一解；难度对应留格 40/32/26）+ `SudokuScreen`（选格、数字键、新游戏、完成/填错提示）。
- **版本与公告**：`versionCode 2→3`、`versionName 1.0.1→1.0.2`，`res/raw/update_notes.json` 同步 versionCode=3 与 zh/en 文案。
- **实测**：`./gradlew assembleDebug testDebugUnitTest` → `BUILD SUCCESSFUL in 14s`；单测 **15/15 通过**（core:common 3、2048 4、Minesweeper 4、GomokuSudokuTest 4：五连判定、占位拒下、AI 封堵四连、数独解有效+唯一+留格）；badging 确认 `versionCode 3 / versionName 1.0.2`；APK 已复制到 `/sdcard/Download/ds-toolbox-1.0.2-debug.apk` 并已打开安装器。
- **仍未实现（保持占位）**：中国象棋、俄罗斯方块、华容道、数学计算机、翻译、字典、音乐、悬浮窗、在线一言源、背景图/相册图、图标排序与桌面图标切换、R8/CI/lint/性能对照。
- **不影响手机使用**：仍只声明 `INTERNET`（未发起网络请求），无悬浮窗/通知/前台服务，不写外部存储。

---

## 14. 增量迭代记录（versionCode 4 / 1.0.3）

- **需求**：主页按参考图重构 / 启动加载页修正 / 游戏可使用网络开源代码。
- **本次修改文件清单**：
  - `core/common/.../SettingsKeys.kt`、`AppInfo.kt`（新增偏好键与版本常量）
  - `core/data/.../SettingsRepository.kt`（新增 6 项偏好读写；Room schema 未动，旧数据全保留）
  - `core/designsystem/.../EdxLoadingPage.kt` + `res/drawable/ic_ds_mark.xml`
  - `feature/home/.../HomeScreen.kt`、`HomeCatalog.kt`、`CustomizationScreen.kt`、`SettingsScreen.kt`、`feature/home/build.gradle.kts`
  - `app/.../MainActivity.kt`、`AndroidManifest.xml`、`res/mipmap-anydpi-v26/ic_launcher.xml`、`res/drawable/ic_launcher_foreground.xml`、`res/values/colors.xml`、`res/raw/update_notes.json`、`app/build.gradle.kts`
  - `gradle/libs.versions.toml`（仅新增 compose-foundation 库条目，未动锁定版本）
  - `THIRD_PARTY_NOTICES.md`、`docs/ds-toolbox/SPEC.md`、`feature/home/src/test/.../HomeCatalogTest.kt`
- **布局映射**：顶部标题/副标题 → 78% 宽 HorizontalPager（更新公告 / 每日一言 / 更多软件，圆角 24dp） → 全宽胶囊搜索框（BasicTextField 实时过滤） → 强调色浅底通栏信息卡（每日一言 + 开发者感言/建议箱） → 更多软件/换背景/建议箱入口 → 「★ 推荐」+ 排序锁定 → 2 列网格（长按拖动、右下装饰色块、点击路由）；右下 FAB `<>`（圆角方形，点开选悬浮窗/音乐/工具并持久化）；底部导航胶囊选中态 功能/悬浮窗/设置；其上方可折叠迷你音乐条。
- **加载页**：底层黑色等宽调试日志可滚动 + 浅色半透明覆盖层；上层居中图标（圆角主题色底 + 白色 <> 标记）+ 胶囊进度条，不随日志滚动、不被遮挡；仍为 1.5–2.5s 与初始化并行。
- **开源游戏代码**：见 `THIRD_PARTY_NOTICES.md` 第四节；构建环境内 github/raw.githubusercontent/gitee 均不可达，本版未拉取第三方代码，现有 4 个游戏均原创纯 Kotlin；政策已落下，待网络可达后再行移植。
- **版本与公告**：versionCode 3→4，versionName 1.0.2→1.0.3，`update_notes.json` 同步 zh/en。
- **实测**：`./gradlew assembleDebug testDebugUnitTest` → `BUILD SUCCESSFUL in 10s`；单测 **19/19 通过**（core:common 3、HomeCatalogTest 4、2048 4、Minesweeper 4、GomokuSudoku 4）。`./gradlew :app:lintDebug` → `BUILD SUCCESSFUL in 1m 45s`，报告 8 条 warning / 0 error（4×NewerVersionAvailable、DataExtractionRules、ObsoleteSdkInt、MonochromeLauncherIcon、UseKtx）。`aapt2 dump badging` 确认 `com.wdsdgjx1.ds versionCode=4 versionName=1.0.3`，图标 `res/mipmap-anydpi-v26/ic_launcher.xml`，权限仅 `INTERNET`（+系统自动的 DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION）。APK 已复制到 `/sdcard/Download/ds-toolbox-1.0.3-debug.apk`（MD5 f3668ae7d813b6dd7452ae734313f1ce）并已打开系统安装器。
- **待真机验证**：所有 UI 交互（轮播滑动、长按拖动排序、搜索过滤、FAB 快捷入口、背景图、迷你音乐条、加载页居中、应用图标）均无 adb 无法断言，标「待真机验证」。

---

## 15. 增量迭代记录（versionCode 5 / 1.0.4）

- **MCP**：`http://127.0.0.1:9932/mcp` 连接成功（MT MCP 2.26.14，95 工具）。只用只读工具列出并读取 `/storage/emulated/0/MT2/mcp` 下的 9 个开源压缩包与 2 个 APK（APK 未读取/未反编译）。许可证：Tetris Apache-2.0、SudokuGame MIT、SuperCalculator/microMathematics GPL-3.0；Chess/HuaRongDao/Better2048/Mini-game-collection 包内无 LICENSE → 未复制，对应游戏原创实现。
- **权限**：新增 POST_NOTIFICATIONS、SYSTEM_ALERT_WINDOW、READ_MEDIA_IMAGES、READ_EXTERNAL_STORAGE(maxSdk 32)、FOREGROUND_SERVICE、FOREGROUND_SERVICE_MEDIA_PLAYBACK、FOREGROUND_SERVICE_SPECIAL_USE；时机：通知=首次播放音乐（拒绝不影响播放）/设置页手动申请，悬浮窗=悬浮窗页主动开启跳系统授权页，存储=自定义页主动打开“随机相册图”。实际授予状态由设置页/悬浮窗页实时查询系统返回。
- **P5**：Media3 本地扫描（仅应用专属音乐目录 + SAF 选择文件，不申请音频库权限）与 MediaSessionService 后台播放/通知栏控制/停止释放；OverlayService（specialUse FGS）悬浮窗拖拽贴边、位置记忆（Room overlay_position）、迷你菜单、音乐控制、Token 卡片（token_usage 合计，无调用显示 0），关闭即 stopSelf + removeView + release；activity-alias 桌面图标切换（LauncherDefault / LauncherAlt）；TokenUsageDao 新增 totalTokens() 聚合查询（不改 schema）。
- **小游戏**：2048 对标参考图重构（标题/成绩卡/提示/设置/后退一步/新的游戏/滑动/胜利继续/4096+/进度持久化/Room 最高分）；中国象棋（蹩马腿、塞象眼、炮翻山、飞将、过河兵、困毙；三档 AI，Dispatchers.Default，中等 180ms / 大师 950ms 上限，可取消）；俄罗斯方块（7-bag、旋转踢墙、硬降、500ms 锁定延迟且最多重置 15 次、消行计分、等级加速）；华容道（3×3/4×4，从目标态逆推打乱保证可解，最少步数记录）；数独（冲突高亮、提示、重置）；扫雷（计时、旗标、首翻安全）；五子棋 AI 移入 Dispatchers.Default + 取消/超时。全部游戏统一顶部返回栏，无占位页。
- **缓存清理**：`CacheCleaner` + `CacheCleanerScreen`（5 项：崩溃记录/Coil 图片缓存/网页存储数据/网页缓存信息/应用专属临时下载；IO 线程统计；按勾选累加“确定清理 (X B)”；清理中禁用；保护 ds_game_save 标记；不触碰 Download 用户文件、Room、DataStore）。入口：设置页按钮、工具页、主页推荐卡。
- **网页小游戏**：本轮未内置任何网页小游戏，因此未引入 WebView 外壳与 JS 接口；相关缓存项仍可统计/清理。
- **已知限制**：象棋为简化棋规；倒数日提醒通知调度未接入（字段保留）；在线 AI 对话未接入，Token 卡片显示 0；音乐不申请音频库权限，仅扫描应用专属目录或 SAF 选择文件；网页小游戏存档保护仅按 `ds_game_save` 文件名标记保留。
- **回退**：上一版 APK `/sdcard/Download/ds-toolbox-1.0.3-debug.apk`（MD5 f3668ae7d813b6dd7452ae734313f1ce）保留。

### 15.1 真机覆盖安装与冒烟（1.0.4 已安装到设备）

- **安装方式**：`system_tools:install_app` 打开系统安装器（InstallerX Revived），显示「签名一致 / 1.0.4→1.0.4 / versionCode 5→5」，自动点击「重新安装」完成后应用自动重启；旧数据保留（2048 存档与最高分 4、象棋残局、音乐播放列表均恢复）。
- **实测通过项**（`Automatic_ui_base` 读取真实 UI 树/截图）：启动更新公告 → 加载页 → 主页（v1.0.4、每日一言、迷你音乐条）；2048 滑动合并 2+2=4、成绩/最高分更新、存档持久化；中国象棋人机「中等」红兵过河后黑炮跨子吃马（AI 正常）；俄罗斯方块旋转+硬降得分 28、下一个方块刷新；华容道点击滑块步数 +1；数独中等难度「提示」填入 (1,1)=2；扫雷 9×9 首翻安全；五子棋 15×15 棋盘；设置页权限卡片读到系统真实未授予状态；缓存清理页 5 项统计与「确定清理 (0 B)」；悬浮窗页权限引导与 Token 用量 0；音乐页 SAF 选择 `踏雪寻梅 - 沃土.mp3` 入列、首次播放弹出通知权限框（选择拒绝后仍正常播放并提示「仍可播放，但通知栏不显示」）、「停止并释放音乐服务」提示通知同时移除。
- **真机发现并修复的缺陷（同一 versionCode 5 重新打包覆盖安装后已验证）**：
  1. 2048：棋盘固定 `fillMaxWidth()` 导致底部方向键整行被挤出屏幕不可点 → 棋盘改为 `weight(1f)` + `min(maxWidth, maxHeight)` 自适应，方向键恢复可见可点（实测点 ↓ 生效）。
  2. 中国象棋：棋盘 9×10 固定宽度导致底部「悔棋/重新开始」被裁切 → 去掉整页 `verticalScroll`，棋盘格宽改为 `min(maxWidth/9, maxHeight/10)`，两个按钮完整显示。
  3. 数独：提示/状态文字出现后底部「提示/重置/新游戏」被裁切 → 整页加 `verticalScroll`，滚动后按钮完整可见。
  4. 文案：主页迷你音乐条副标题「本地播放下一阶段接入」改为「点击进入音乐页（本地音频 / 通知栏控制）」；主页推荐卡「音乐」副标题「本地播放（下一阶段）」改为「本地音频 · 通知栏控制」。
- **修复后复测**：`./gradlew assembleDebug testDebugUnitTest` → BUILD SUCCESSFUL in 18s，单测 38/38 通过（core:common 3、games 31、home 4）；`./gradlew :app:lintDebug` → BUILD SUCCESSFUL in 1m 21s，报告 6 warning / 0 error；`aapt2 dump badging` 仍为 `versionCode='5' versionName='1.0.4'`、minSdk 31 / targetSdk 37。APK 覆盖到 `/sdcard/Download/ds-toolbox-1.0.4-debug.apk`（MD5 `3d9a48ecc5e8b7ead86e2456166f1689`）。
- **仍未做**：悬浮窗授权与迷你面板实际悬浮（需用户在系统页手动打开「显示悬浮窗」开关）；桌面图标 alias 切换；倒数日提醒调度；在线 AI 对话与 Token 计数；release 签名打包；GitHub 推送。

---

## 16. 增量迭代记录（versionCode 6 / 1.0.5）

- **需求**：① 全部小游戏先选难度/模式或打开存档才正式开始，且游戏进行中随时自动存档；② 查看 MCP 新文件；③ 界面与触感优化（参考 InstallerX Revived / Material 3 Expressive）；④ 提升手机兼容性。
- **MCP 新文件**：`mt_file_list` 列出 `/storage/emulated/0/MT2/mcp`，较 1.0.4 新增 `Mineradio-paused-main.zip`（09:16，Electron/JS 桌面音乐播放器，包内 `LICENSE` 实读为 **GPL-3.0**）。非 Android/Kotlin 代码，未复制任何代码/资源，已登记 `THIRD_PARTY_NOTICES.md` 第六节。两个闭源工具箱 APK 仍未读取、未反编译。
- **游戏开始门（`GameStartGate`）**：进入任一游戏先显示「选择难度/模式」单选卡 + 「上次存档」摘要 + 「继续上次存档」/「开始新游戏」；选完或开档才进入棋盘，棋盘内「新局/存档」按钮可随时回到开始门。
  - 2048：经典 4×4 / 挑战 5×5（`Game2048(size=…)`，棋盘与字号随尺寸自适应）；象棋：人机入门/中等/大师 + 双人同屏（模式与难度存入 `game_save.progress`）；五子棋：人机三档 + 双人；俄罗斯方块：轻松/标准/极速（起始 1/3/6 级，`Tetris(initialLines=…)`）；华容道：3×3 / 4×4；数独：简单/中等/困难；扫雷：初级 9×9/10、中级 12×12/24、高级 16×16/50。
- **随时存档**：新增 `Minesweeper` / `Gomoku` / `HuarongPuzzle` 的 `exportState()/restore()` 与 `SudokuSave` 编解码（`Sudoku.kt`）；2048/象棋/方块沿用已有编解码。每次落子、翻格、填数、提示、重置、悔棋、旋转/硬降均写 Room（`game_save`），方块每 400ms 比对快照写入；扫雷用时写入 `progress`；终局（胜/负/消满）清除存档；Room schema 未变。
- **界面与触感**：`core/designsystem/Tactile.kt`（`Modifier.tactileClick` 按压回弹 `spring(0.55, 900)` + `HapticFeedbackType.TextHandleMove`、`rememberTickHaptic/rememberTapHaptic`）；`DsTheme` 增加 `Shapes`（8/12/18/24/32dp 大圆角）；应用到游戏开始门选项、棋盘顶栏返回、底部导航 Tab、2048 方向键、方块控制键、数独格子、华容道滑块、五子棋落子。
- **兼容性**：全部 8 个模块 `minSdk 31 → 26`（支持 Android 8.0+）；Manifest 增加 `resizeableActivity="true"`、`enableOnBackInvokedCallback="true"`；权限申请按 `Build.VERSION.SDK_INT` 分支（通知 33+、图片 33+/34+ 已存在）；扫雷/五子棋棋盘子按可用宽高 `min` 自适应，避免小屏溢出。
- **版本与公告**：`AppInfo` 6 / 1.0.5、`app/build.gradle.kts` versionCode 6 / versionName 1.0.5、`update_notes.json` 同步 zh/en；README 更新 `minSdk 26`。
- **实测**：`./gradlew assembleDebug testDebugUnitTest` → BUILD SUCCESSFUL；单测 **43/43 通过**（新增 `GameSaveRoundTripTest` 5 条：扫雷/五子棋/华容道/数独存档往返 + 2048 5×5）；`./gradlew :app:lintDebug` → BUILD SUCCESSFUL，8 warning / 0 error（4×NewerVersionAvailable、DataExtractionRules、ObsoleteSdkInt、UnusedAttribute(enableOnBackInvokedCallback)、UseKtx）。`aapt2 dump badging` → `versionCode='6' versionName='1.0.5'`、minSdk 26 / targetSdk 37。
- **真机验证**（`Automatic_ui_base` + InstallerX 覆盖安装，签名一致 1.0.5→1.0.5）：更新公告 versionCode 6 → 主页 v1.0.5；2048 开始门（难度 + 上次存档「当前 4 分 · 最大方块 4 · 4×4」）→ 选 5×5 开始 → 棋盘为 5×5 → 「新局/存档」回门显示「0 分 · 最大方块 2 · 5×5」→ 「继续上次存档」恢复棋盘；扫雷开始门三档难度 → 开始 9×9 → 自动计时与「进行中（已自动存档）」→ 翻格后「新局/存档」→ 门内显示「9×9 · 10 雷 · 已用时 4s」→ 继续后恢复已翻格与用时（修复前用时回 0，已二次打包验证恢复为 62s）。
- **APK**：`/sdcard/Download/ds-toolbox-1.0.5-debug.apk`（MD5 `686f0d1c579394b7148d7e9185a2eb67`，19.5 MB）；回退包 `ds-toolbox-1.0.4-debug.apk` 保留。
- **待真机验证**：象棋/五子棋/方块/华容道/数独的开始门与存档恢复真机点击路径（代码与单测已覆盖，未逐屏手点）；触觉反馈强度；分屏与预测式返回；Android 8–11 真机运行（无设备，仅以 minSdk 26 + lint 0 error 保证）。

---

## 17. 增量迭代记录（versionCode 7 / 1.0.6）

- **需求**：① 存档可多个、本地持久（非缓存）；② 读取 MCP 新文件；③ 音乐借鉴 Mineradio 开源包；④ 增加动态游戏效果（参考 MCP 中的 2048）。
- **MCP 读取**：`/storage/emulated/0/MT2/mcp` 现为 `2048.zip`（内含 `Better2048-main/single2048.html` + README，无 LICENSE）、`InstallerX-Revived-main.zip`、`Mineradio-paused-main.zip`（GPL-3.0）、`compose-multiplatform-tetris-master.zip`、`symja_android_library-master.zip`、`华容道.zip`、`小游戏.zip`、`数学计算器.zip`、`数学计算器（主要）.zip`、`读数.zip`、`象棋.zip` 及两个闭源工具箱 APK。只读列出/读取，未执行其中内容；闭源 APK 仍未读取。
- **多存档（本地·非缓存）**：Room 新增 `game_archive` 表（`GameArchiveEntity(id, gameType, board, progress, summary, savedAt)`），`DsDatabase` 版本 1→2 + `MIGRATION_1_2`（仅建表与索引）；`GameDao.archives/upsertArchive/deleteArchive`。每个游戏可保存多个存档位：开始门内「本地存档位」面板显示各存档摘要与时间，可「读取 / 删除」，并提供「保存当前进度到存档位」。存档保存在应用私有 Room（databases/ds.db），不属于缓存目录，缓存清理不会删除。
- **2048 动态效果**（借鉴 MCP 里的 2048 视觉/动效思路，Kotlin + Compose 原创实现）：`Game2048` 新增 `MoveRecord/fromIndex/toIndex/merged`、`lastMoves/lastGain/lastSpawnIndex`；UI 重写为绝对定位棋盘：方块滑行（150ms FastOutSlowIn）、新块缩放出现（0.25→1.08→1）、合并回弹（1→1.18→1）、合并得分飘字（+N 上浮淡出 620ms）、分数与最高分弹跳、新纪录徽标、≥2048 方块发光。
- **音乐（借鉴 Mineradio 玩法）**：新增 `Lrc.kt`（LRC 解析、当前行定位、同名 `.lrc` 侧车歌词读取）；`MusicScreen` 增加「歌词舞台」（渐变底 + 当前句高亮 + 下一句）、进度条拖动 seek 与时间显示、播放模式（顺序 / 单曲 / 随机，映射 `repeatMode` + `shuffleModeEnabled`）；页内标注借鉴来源，GPL-3.0 许可兼容。
- **版本与公告**：`AppInfo` 7 / 1.0.6、`app/build.gradle.kts` versionCode 7 / 1.0.6、`update_notes.json` zh/en 同步；`THIRD_PARTY_NOTICES.md` 追加第七节（Mineradio 借鉴、2048 仅思路、InstallerX 风格参考）。
- **实测**：`./gradlew assembleDebug testDebugUnitTest` → BUILD SUCCESSFUL；单测 **45/45 通过**（新增 `LrcTest` 2 条：时间戳解析排序、当前行定位）；`./gradlew :app:lintDebug` → BUILD SUCCESSFUL，8 warning / 0 error。`aapt2 dump badging` → `versionCode='7' versionName='1.0.6'`、minSdk 26 / targetSdk 37。
- **真机验证**（InstallerX 覆盖安装 1.0.6→1.0.6 签名一致）：更新公告 versionCode 7 → 主页；**Room v1→v2 迁移成功**，旧 2048 自动存档“当前 964 分 · 最大方块 128 · 5×5 棋盘”保留；开始门“本地存档位”保存两次得到 2 个存档位（各带摘要与 01-01 10:18 时间、读取/删除按钮）→ 点第二个“读取”恢复 5×5 棋盘与 964 分；点“←向左移动”合并 2+2=4，分数 964→968、出现“新纪录”徽标与“+4”飘字节点，无崩溃；音乐页显示“歌词舞台：先添加本地音频”、进度 0:00/0:00、播放模式（顺序/单曲/随机）。
- **APK**：`/sdcard/Download/ds-toolbox-1.0.6-debug.apk`（MD5 `e67fa34d777bc6988514b315a7ffd7db`，19.35 MB）；回退包 `ds-toolbox-1.0.5-debug.apk` 保留。
- **待真机验证**：其余 6 个游戏的存档位操作、大字号/横屏下 2048 动画、真机上有 `.lrc` 歌曲时的歌词同步高亮、进度拖动与随机播放听感。

## 18. 增量迭代记录（versionCode 8 / 1.0.7）

- **需求**：① 2048 滑动时数字会消失；② 五子棋 AI 下棋时会闪；③ 俄罗斯方块不会自动下落；④ 按 MCP 增加一些小游戏；⑤ 更新软件。
- **修复 1 · 2048 滑行数字消失**：滑行层原先只画有色方块（无数字），且被移动方块的目标格在滑行期间从静止层隐藏 → 150ms 内整盘数字看不见。改为只对 `fromIndex != toIndex` 的方块渲染滑行层，并把数字抽成 `TileFace`（静止方块与滑行方块共用），原地不动的方块继续留在静止层，全程保留数字。
- **修复 2 · 五子棋 AI 闪烁**：`Gomoku.aiMove` 原先在 `Dispatchers.Default` 上对**真实棋盘数组**试算（`board[i] = ai … board[i] = human … board[i] = 0`），UI 线程在这段时间读到临时棋子 → 棋子闪烁。改为在 `board.copyOf()` 快照上试算（`hasFiveOn/lineScoreOn` 接收数组参数），真实棋盘只在 UI 线程落子；状态文字改为固定高度单行，避免「AI 思考中…」与长文案切换时棋盘布局跳动。新增单测 `gomokuAiMoveDoesNotTouchBoard`。
- **修复 3 · 俄罗斯方块不自动下落**：帧循环改为 `LaunchedEffect(Unit)` + `withFrameNanos`，每帧读取最新的 `game/paused/started`（不再靠 key 变化反复取消重启）；重绘改为在组合阶段快照棋盘（`remember(rev){ g.grid.copyOf() }` + 活动块 cells 与颜色）供 Canvas 绘制，修复「逻辑在走但画布被跳过重绘」的现象。
- **新游戏（MCP `小游戏.zip` → `Mini-game-collection-main`，Python/Pygame，包内无 LICENSE，仅取玩法思路、原创 Kotlin 实现）**：该合集共 7 个游戏，其中 2048/五子棋/扫雷/数独/俄罗斯方块与已有 5 个重复，新增其**贪吃蛇**与**飞机大战**：
  - `domain/Snake.kt` + `SnakeScreen.kt`：18×18 棋盘；经典 / 穿墙 / 迷宫（内置十字墙）三模式；三档速度（慢 220ms、中 150ms、快 100ms）；普通食物 +10 分并增长，每 5 个普通食物生成 5 秒限时奖励食物（+50 分并增长）；撞自己/撞墙结束，占满可走格胜利；方向最多缓存 2 次、禁止直接反向；**首次方向输入（滑动或方向键）后才开始移动**，避免刚开局就自己撞墙；全量 `exportState/restore`。
  - `domain/Aircraft.kt` + `AircraftScreen.kt`：逻辑场地 100×160；三款战机（苍隼均衡 / 蝰蛇高速双联弹 / 守卫高伤 5 命）；自动射击；每击落 10 架升一波；三类敌机（无人机 / 摆动侦察机 / 会射击的重型机）+ 精英（双倍耐久、双发弹幕、双倍分数）；道具（连射 / 护盾 / 生命）；被击中或敌机突破防线掉命 + 1.5s 无敌；全量 `exportState/restore`。
  - 接入：`Route.GAME_SNAKE/GAME_AIRCRAFT`、MainActivity 两个 composable、`GamesHubScreen` 与 `HomeCatalog` 卡片（首页因用户已保存排序，新卡片追加在末尾）；`gameType` 为 `snake` / `aircraft`；两者都走统一开始门（选模式/战机 + 上次存档 + 多个本地存档位）并每次操作自动存档、写入最高分。
  - 未移植合集里桌面端专属功能（地图工坊/地图编辑器、音效、双语主题切换）。
- **版本与文档**：`AppInfo` 8 / 1.0.7、`app/build.gradle.kts` versionCode 8 / 1.0.7、`update_notes.json` zh/en 重写；`THIRD_PARTY_NOTICES.md` 追加第八节（小游戏合集仅取思路声明）。
- **验证**：`./gradlew assembleDebug testDebugUnitTest` → BUILD SUCCESSFUL；单测 **58/58 通过**（新增 `SnakeRulesTest` 6 条、`AircraftRulesTest` 5 条、五子棋 1 条）；`./gradlew :app:lintDebug` → BUILD SUCCESSFUL，8 warning / 0 error；`aapt2 dump badging` → `versionCode='8' versionName='1.0.7'`、minSdk 26 / targetSdk 37。
- **真机验证**（InstallerX 覆盖安装，1.0.6→1.0.7 数据保留）：公告显示 v1.0.7；**2048** 完成一步移动后分数 1024→1060、棋盘 11 个方块数字全部正常显示（滑行中间帧因采样间隔 >150ms 未捕捉到，仅以代码修复 + 落位后完整显示确认）；**五子棋** 单次点击后语义树恰好只有 2 个占用格（黑 1 + AI 白 1），静置 6 秒仍为 0 手数（无多余/自动落子），返回开始门显示存档摘要；**俄罗斯方块** 开局后 3 秒截图对比：方块从顶部自动下落并锁底（分数 0→20、下一个块由 Z→O→新块），确认自动下落恢复；**贪吃蛇** 开始门选「经典·中速」→ 开局提示「按方向键或滑动一下开始」→ 按 ↑ 后自动移动并吃到食物（分数 10、长度 4）→ 返回开始门显示「上次存档 分数 10 · 长度 4 · 经典模式」，手动存档位显示「贪吃蛇 · 分数 10 · 长度 4 · 经典模式 / 01-01 11:08 / 读取 / 删除」；**飞机大战** 苍隼开局后分数 30→130、生命 3→2，战场、弹幕、敌机、战机渲染正常；首页与游戏页均出现两个新游戏入口。
- **APK**：`/sdcard/Download/ds-toolbox-1.0.7-debug.apk`（19,818,471 字节，MD5 `166030679f080fa1d12a42501c6b7ddb`，最终包已修正贪吃蛇起始输入与战机命名「苍隼/蝰蛇」并复用为已安装版本）；回退包 `ds-toolbox-1.0.6-debug.apk`（MD5 `e67fa34d777bc6988514b315a7ffd7db`）保留。
- **待真机验证 / 未验证**：2048 滑行 150ms 中间帧的手机肉眼观感；五子棋 AI 思考期间逐帧观感（已按根因修复 + 单测）；贪吃蛇穿墙/迷宫模式与奖励食物、飞机大战的道具/精英敌机/高波次难度手感；横屏与大字号下的新游戏布局；本轮设备 UI 自动化宿主多次把应用窗口最小化，末期只在 APK 的 dex 中核对战机命名已改为「苍隼/蝰蛇」（`苍鸼/蝗蛇` 已不存在）。

---

## 19. 增量迭代记录（versionCode 9 / 1.0.8）

- **需求**：2048 滑动依旧有问题——「滑动时中间有一帧没有过渡动画，直接展示结果，之后才又回到前一帧才有滑动动画」。
- **根因**：滑行进度用的是 `Animatable(1f)`，而「归零」写在 `LaunchedEffect(moveSeq)` 里。`move()` 把棋盘数据改成了**落位后的结果**并 `moveSeq++ / tick++`，同一帧的首次组合读到的进度还是上一轮动画残留的 `1f` → 这一帧按最终布局绘制（看起来就是"直接显示结果"）；随后 `LaunchedEffect` 才 `snapTo(0f)` 再 `animateTo(1f)`，于是又跳回起点重播一遍滑行动画。即"结果帧"与"起点帧"的顺序反了。
- **修复**（`feature/games/.../Game2048Screen.kt`）：
  - 滑行进度由 `Animatable` 改为 Compose 状态 `var slideProgress by remember { mutableStateOf(1f) }`，并在 `move()` 里**同步**置为 `0f`（与棋盘数据、`moveSeq`/`tick` 同一次状态提交）；`clearAnim()` 里复位为 `1f`。
  - `LaunchedEffect(moveSeq)` 改为仅在 `slideRecords` 非空时创建 `Animatable(0f)` 并 `animateTo(1f, tween(150, FastOutSlowInEasing))`，在动画回调里写 `slideProgress = value`，结束后补写 `1f`；`Board2048` 的 `slideProgress` 参数由 `() -> Float` 改为 `Float` 直接传值。
  - 效果：操作发生的第一帧绘制的是**起点布局**（与操作前画面一致，无跳变），随后 150ms 线性推进到落位结果，不再出现"先结果后回放"。
- **版本与文档**：`AppInfo` 9 / 1.0.8、`app/build.gradle.kts` versionCode 9 / versionName 1.0.8、`update_notes.json` zh/en 更新为该修复说明。
- **验证**：`./gradlew assembleDebug testDebugUnitTest` + `./gradlew :app:lintDebug` → BUILD SUCCESSFUL；单测 **58/58 通过**、0 失败；lint 8 warning / 0 error（`UnusedAttribute`×1、`NewerVersionAvailable`×4、`DataExtractionRules`×1、`ObsoleteSdkInt`×1、`UseKtx`×1）；`aapt2 dump badging` → `versionCode='9' versionName='1.0.8'`、minSdk 26 / targetSdk 37。
- **真机验证**（InstallerX 覆盖安装，1.0.7→1.0.8 数据保留）：公告弹窗与首页卡片显示 v1.0.8 及新文案；打开 2048 开始门读到「上次存档 当前 1340 分 · 最大方块 128 · 5×5 棋盘」→ 继续存档后棋盘 12 个方块数字全部正常；「←」一步：分数 1340→1372、第二行 `8 / 32 / 4`（16+16 合并）、分数飘字 `+32` 节点出现；再「↓」一步分数 1376，截图确认 5×5 棋盘 12 个方块数字、颜色与合并结果均正常显示，无空格漏画。
- **APK**：`/sdcard/Download/ds-toolbox-1.0.8-debug.apk`（19,434,411 字节，MD5 `c316de1e658ff61dcaec464ec63e6e91`）；回退包 `ds-toolbox-1.0.7-debug.apk` 保留。
- **待真机肉眼确认**：150ms 滑行本身的逐帧观感无法由自动化采样（单次调用间隔 >150ms）捕捉，本轮以根因修复（起点帧先于结果帧）+ 落位后棋盘完整显示确认；其余沿用第 18 节的未验证项。

---

## 20. 增量迭代记录（versionCode 10 / 1.0.9）

- **需求**：① 优化退出动画；② 悬浮窗大小，可收缩、展开。
- **退出/切换动画**（`app/src/main/java/com/wdsdgjx1/ds/MainActivity.kt`；`gradle/libs.versions.toml` + `app/build.gradle.kts` 显式加入 `androidx.compose.animation:animation`）：
  - 原因：`NavHost` 未配置过渡，用的是 navigation-compose 的默认值 `fadeIn/fadeOut(tween(700))`——整屏 700ms 淡入淡出，退出时像卡住。
  - 改为在 `NavHost` 上统一声明过渡：入栈 `slideInHorizontally(240ms, FastOutSlowInEasing){ it/8 } + fadeIn(200ms)`、被盖住页面 `fadeOut(140ms)`；出栈（返回）当前页 `slideOutHorizontally(200ms){ it/5 } + fadeOut(170ms)`、上一页 `slideInHorizontally(240ms){ -it/8 } + fadeIn(200ms)`。
  - 底部三个主页（`HOME` / `OVERLAY_PANEL` / `SETTINGS`）互相切换只做 160ms / 140ms 淡入淡出（`TAB_ROUTES` + `isTabSwitch()` 判定），不做左右滑，避免标签切换像推进新页面。
  - 启动阶段（含 EDX 加载页 → 主页）由硬切改为 `AnimatedContent(fadeIn(260ms) togetherWith fadeOut(200ms))`，加载页淡出、主页淡入。
- **悬浮窗可收缩/展开 + 可调大小**（`feature/overlay/.../OverlayService.kt`、`OverlayScreen.kt`；`core:data` 实体与数据库）：
  - 面板拆成「标题栏（`DS 悬浮窗` + `收起/展开` 按钮）+ 内容区（Token / 播放音乐 / 打开工具箱 / 关闭悬浮窗）+ 右下角 `◢` 拖拽手柄」。
  - 收起：内容区与手柄 `GONE`，窗口改 `WRAP_CONTENT` 变成小胶囊（实测 295×182 px，只剩「DS」+「展开」）；展开：恢复展开态尺寸（默认宽 200dp；高度未手动改过时 `WRAP_CONTENT`）。切换时窗体做 160ms 透明度 0.82→1 过渡。
  - 调大小：按住 `◢` 拖动改宽高，限幅 `min 140dp × 110dp`、`max 屏幕 - 8dp`，松手写库。拖标题栏移动/贴边逻辑保留（贴边也写库）。
  - 记忆：`OverlayPositionEntity` 新增 `collapsed: Boolean = false`（`width/height` 改为记录展开态尺寸）；数据库 `version 2 → 3`，新增 `MIGRATION_2_3`（`ALTER TABLE overlay_position ADD COLUMN collapsed INTEGER NOT NULL DEFAULT 0`），已生成 `core/data/schemas/.../3.json`；未使用破坏性迁移。
  - 悬浮窗页说明文案同步更新为「标题栏收起/展开 + 拖右下角 ◢ 调大小」。
- **版本与文档**：`AppInfo` 10 / 1.0.9、`app/build.gradle.kts` versionCode 10 / versionName 1.0.9、`update_notes.json` zh/en 重写。
- **验证**：`./gradlew assembleDebug testDebugUnitTest` + `:app:lintDebug` → BUILD SUCCESSFUL；单测 58/58、0 失败；lint 8 warning / 0 error（与上轮同 5 类）；`aapt2 dump badging` → `versionCode='10' versionName='1.0.9'`、minSdk 26 / targetSdk 37。
- **真机验证**（InstallerX 覆盖安装，1.0.9 公告与首页文案正确；数据库 v2→v3 迁移后应用正常启动、旧存档与设置保留；悬浮窗权限此前已授予）：
  - 悬浮窗展开态：读窗格为「DS 悬浮窗 / 收起 / Token / ♪ 播放音乐 / ▦ 打开工具箱 / ✕ 关闭悬浮窗」，四个按钮全部可见；
  - 点「收起」→ 窗口 bounds 由 656×793 缩到 295×182，窗格只剩「DS」+「展开」；点「展开」→ 恢复展开态且四个按钮回来；
  - 拖右下角 `◢` 从 (517,725) 到 (580,735) → 窗口 595×741 变为 656×750；
  - 关掉悬浮窗再开启 → 仍为收起态（295×182），展开后恢复到拖动后的 656×750（收起标记与尺寸都持久化生效）；
  - 底部标签 悬浮窗→设置、系统返回键 设置→悬浮窗 均正常切换无崩溃（滑动/淡入过渡代码路径被执行）。
- **APK**：`/sdcard/Download/ds-toolbox-1.0.9-debug.apk`（19,451,135 字节，MD5 `afde102716a14de943147428b51f46bd`）；回退包 `ds-toolbox-1.0.8-debug.apk` 保留。
- **待真机肉眼确认**：滑动/淡入过渡的逐帧观感（自动化只能确认切换成功无崩溃，无法逐帧采样）；悬浮窗收起/展开 160ms 透明度过场手感、窄屏/横屏下的最小尺寸限制。

---

## 21. 增量迭代记录（versionCode 11 / 1.0.10）

- **需求**：收起后的悬浮窗里「展开」文字挤在「DS」后面看不见；收起态要更小。
- **改动**（`feature/overlay/.../OverlayService.kt`）：
  - 收起态换成紧凑排版：根容器 padding 由 12/10dp 改为 8/4dp，标题字号 13→11sp、「展开」字号 12→10sp、「展开」按钮内边距 8/6dp→5/2dp、最小 44×36dp→30×24dp，与标题间距 8→6dp；「展开」按钮统一加圆角胶囊底色（`#1F3B6EF5`），与「DS」各自留白，不再挤在一起。
  - 实测收起胶囊由 295×182 px 缩小到 **210×104 px**（`DS` [26,30][67,73] 与 `展开` [86,13][184,91] 间隔 19px，不重叠）。
- **顺带修掉的两个问题**：
  - 展开态高度改为**永远 `WRAP_CONTENT` 自适应内容**（此前会把存过的旧高度写回 `lp.height`，若历史值偏小会把「打开工具箱 / 关闭悬浮窗」裁掉——实测就出现过 459×360 把后两个按钮裁掉的情况）；`◢` 手柄改为**只调宽度**（高度由内容决定），`OverlayPositionEntity.height` 恒写 0，加载时忽略旧高度。
  - 写库改为 `Channel(CONFLATED)` 单协程串行落库，避免多次 `scope.launch{ withContext(IO){ upsert } }` 乱序完成时旧状态覆盖新状态（此前收起标记曾被旧写入覆盖）。
- **版本与文档**：`AppInfo` 11 / 1.0.10、`app/build.gradle.kts` versionCode 11 / versionName 1.0.10、`update_notes.json` zh/en 重写。
- **验证**：`./gradlew assembleDebug testDebugUnitTest :app:lintDebug` → BUILD SUCCESSFUL；单测 58/58、0 失败；lint 8 warning / 0 error；`aapt2 dump badging` → `versionCode='11' versionName='1.0.10'`。
- **真机验证**（覆盖安装后公告显示 versionCode 11 / 1.0.10）：
  - 收起态：窗口 210×104 px，读窗格只有「DS」+「展开」两项且不重叠；
  - 展开态：窗口 459×823 px（高度自适应），四项「DS 悬浮窗 / 收起 / Token / ♪ 播放音乐 / ▦ 打开工具箱 / ✕ 关闭悬浮窗」+ `◢` 手柄全部可见（无 invisible 节点），再点「收起」回到 210×104。
- **APK**：`/sdcard/Download/ds-toolbox-1.0.10-debug.apk`（19,489,021 字节，MD5 `680c6d07bbf0564d2720fd60394fbf69`）；回退包 `ds-toolbox-1.0.9-debug.apk` 保留。
- **待真机肉眼确认**：收起胶囊的实际手感与配色观感（本轮自动化截图两次都因合成器报错取不到图，只用窗格 bounds 与无障碍节点核对尺寸与文字位置）；横屏/超大字号下的胶囊宽度。

---

## 22. 增量迭代记录（versionCode 12 / 1.0.11）

- **需求**：用户粘贴了一份对 `main@c394b3f`（1.0.10）的完整代码审阅（38 条，P0 10 条 / P1 18 条 / P2 10 条），要求「优化完整、完成软件」。
- **实际修改（按审阅编号）**：
  - **P0-1/2/3 存档写入**：新增 `feature/games/.../GamePersistence.kt` 的 `GameSaveWriter`：进程级 `SupervisorJob + Dispatchers.IO` 上的单协程 FIFO 队列（`Channel(UNLIMITED)`），`save()/clear()` 统一入口；`TetrisScreen` 的 `onDispose` 不再用已被取消的 `rememberCoroutineScope`；`Game2048` 的 `clearSave` 与 `persist` 同队列保序；帧循环存档节流到 3s（`throttle = !force`），退出/暂停/新局/结束用 `force = true`；最高分只在刷新纪录时写。9 个游戏屏幕的 `persist` 全部改走该队列。
  - **P0-4**：`Tetris` 构造函数新增 `initialNext`，`restore()` 解析 `parts[4]`，读档后「下一个」与存档一致。
  - **P0-5**：删除 `SudokuRules.resetUser`（恒返回全 0 的死代码）。
  - **P0-6**：`Xiangqi.aiMove` 根节点改为标准 alpha-beta（维护 `alpha`，子窗口 `(-WIN_SCORE, -alpha)`）。
  - **P0-7**：`Minesweeper.restore` 校验 `mc in 1..(w*h-1)`、已布雷时雷数一致、`revealedCount` 范围；`Gomoku.restore` 校验 `current ∈ 1..2`、`winner ∈ 0..2` 与格子取值；`Xiangqi.restore` 校验 `turn ∈ {RED, BLACK}`、`winner ∈ {0, RED, BLACK}`。
  - **P0-8**：`OverlayScreen` 启动悬浮窗只在 `onSuccess` 时置 `running = true`，失败回查真实服务状态。
  - **P0-9**：`CountdownScreen` 首次申请通知权限时先存 `pendingNotice`，在授权回调 `granted == true` 分支补发确认通知；`today` 不再 `remember`。
  - **P0-10**：`MusicScreen` 的 `onDispose` 改用 `MediaController.releaseFuture(future)`。
  - **P1**：`GomokuScreen` AI 协程改用 `aiJob` 并在新局/回开始页/读档时 `cancel()`；`MainActivity` 的「每日一言」`dateKey` 在 `ON_RESUME` 重算并 `runCatching` 兑底；`HomeScreen.rememberBackgroundBitmap` 改为按最长边 1440 下采样解码；`DsTheme` 补齐 `onPrimary/primaryContainer/onPrimaryContainer/secondaryContainer/onSecondaryContainer/onBackground/onSurface/surfaceVariant/onSurfaceVariant/outline/outlineVariant/error/onError` 等 16 项派生色；`EdxLoadingPage` 改为 `MaterialTheme.colorScheme`；`MiniMusicBar` 文案改为中性「点击进入音乐页」；`imagePermissionGranted()` 统一（含 Android 14 `READ_MEDIA_VISUAL_USER_SELECTED`）并在 `CustomizationScreen` 与 `MainActivity` 共用；`OverlayService` 先 `startForeground` 再校验权限、`onDestroy` 用 `NonCancellable` 同步落库最后一次位置、音乐按钮文字变化时才 `setText`；底部 tab 导航改为 `popUpTo(Route.HOME){saveState=true} + restoreState`；`CacheCleaner.formatBytes` 用 `Locale.US`，`CacheCleanerScreen` 返回键改 `tactileClick`；`GameSlots.slotEntity` 改用 `@Query archiveById(id)`，时间格式换 `java.time`；Hub 列表提为顶层常量。
  - **P2**：`libs.versions.toml` 删除 23 个未使用库/插件（hilt/tink/okhttp/symja/coil/work/turbine/mockk/robolectric/media3-ui/room-testing/ui-tooling/ui-test/coroutines-test/serialization 等）并删除对应模块声明；`gradle.properties` 加 `parallel/caching/configuration-cache`；`.github/workflows/release.yml` 重命名为 `ci.yml` 并加 `permissions: contents: read`、`concurrency`、报告上传；manifest 去掉从未使用的 `INTERNET`，`MainActivity` 改 `exported="false"`；`app/build.gradle.kts` 版本号改为读 `AppInfo`、`require` 校验 `update_notes.json` 一致、支持 `keystore.properties` 的 release `signingConfig`；`Logger` 落地为 `AppLog`（写 `files/logs/ds.log`，512KB 轮转，写前脱敏，受设置开关控制），开关文案不再虚设；删除 `AppDispatchers.kt`、`SettingsRepository` 中 5 个零引用键（`crashPending/languageMode/fontSizeScale/gridColumns/resetToDefaults`）；README / PRIVACY 按实际实现重写（去揉 INTERNET、去揉 Hitokoto/xiuyang 来源说法）。
  - **新增回归测试**：`ReviewFixesTest` 8 例（Tetris next 往返与未知 next 容忍、扫雷非法雷数/雷数不一致、五子棋与象棋非法 turn/winner、象棋 AI 着法合法与能走完）。
- **未改动（保留为已知限制）**：帧循环空转 / 每帧整屏重组（P1-11，改动大且需逐帧验证，本轮未动）；`music_state` / `token_usage` 两张表仍为空表（P1-16，删表需新迁移，保留 schema v3）；`HomeScreen` 长按拖拽与 `combinedClickable` 手势（P2-33，未改）；`GameSaveEntity` 主键改为 `gameType`（P2-31，需迁移，未改）；倒数日定时提醒调度、在线 AI/Token 统计、占位工具仍同 1.0.10。
- **版本与文档**：`AppInfo` 12 / 1.0.11（`app/build.gradle.kts` 与 `update_notes.json` 均从它同步）；README 功能/权限/构建段重写，PRIVACY 权限表删去 INTERNET / ACCESS_NETWORK_STATE 并标注第三方接口当前未使用。
- **验证**：`./gradlew assembleDebug testDebugUnitTest` → BUILD SUCCESSFUL；单测 **66/66**、0 失败（新增 8 例）；`./gradlew :app:lintDebug` → BUILD SUCCESSFUL，**6 warning / 0 error**（UnusedAttribute×1、NewerVersionAvailable×2、DataExtractionRules×1、ObsoleteSdkInt×1、UseKtx×1）；`aapt2 dump badging` → `versionCode='12' versionName='1.0.11'`。
- **真机验证**（`install_app` 覆盖安装，数据保留）：
  - 首屏公告显示「更新公告（versionCode 12）」+ 1.0.11 说明；EDX 加载页 → 主页正常，主页显示 `v1.0.11`、「每日一言」正常（欲穷千里目，更上一层楼）、迷你音乐条文案已是新文案；
  - 2048 开始门读到升级前存档「当前 4428 分 · 最大方块 512 · 4×4 棋盘」→ 「继续上次存档」→ 点「←」得分 4428→4440、出现「新纪录」徒标与 +12 飘字、棋盘合并为 8 → 返回主页 → 再次进入 2048，开始门显示「当前 4440 分 · 最大方块 512」→ 证明新 `GameSaveWriter` 的落库生效；
  - 设置页正常渲染（权限状态、深色模式等）；`MainActivity` 改 `exported=false` 后仍能从前桌面图标正常启动。
- **APK**：`/sdcard/Download/ds-toolbox-1.0.11-debug.apk`（18,724,259 字节，MD5 `833893079091f99a208e8c6d23c1409b`）；回退包 `ds-toolbox-1.0.10-debug.apk` 保留。
- **未验证 / 待真机确认**：本地日志文件是否真的写出（proot 里访问不到 app 私有目录，且本轮无失败事件不会写日志）；深色/浅色主题补齐后的实际配色观感；悬浮窗新一轮行为（先入前台再校验权限、退出前落库、音乐按钮去抖）与各游戏暂停/退出存档的逐项实测（本轮以代码审阅 + 单测 + 2048 全链路真机验证为主）；CI 云端构建结果需在 GitHub Actions 查看。

## 23. 增量迭代记录（versionCode 13 / 1.0.12）

- **需求**：用户「修改一下，连接mcp，大更新。」——把应用接到 MCP（Model Context Protocol），做成一次大更新。
- **新增模块 `:feature:ai`**（模块数 9 → 10）：
  - `Json.kt`：极简 JSON 解析/生成（纯 Kotlin，无第三方依赖；解析结果 `Map/List/String/Long/Double/Boolean/null`），提供 `asObj/asArr/asText/asInt/asBool` 取值扩展。
  - `Http.kt`：`HttpTransport` 抽象 + `UrlConnectionTransport`（`HttpURLConnection`，连接 15s / 读取 60s，响应头键统一小写）。不新增 okhttp/ktor 依赖。
  - `McpClient.kt`：`McpServerConfig(id,name,url,token,enabled)`、`McpTool`、`McpToolResult`、`McpConfigCodec`（DataStore 存 JSON）；`McpClient` 实现 Streamable HTTP + JSON-RPC 2.0：`initialize`（带 `protocolVersion=2025-06-18` / `clientInfo`）→ `notifications/initialized`（失败忽略）→ `tools/list` → `tools/call`；记住 `Mcp-Session-Id`（后续请求回传），可选 `Authorization: Bearer <token>`；响应体兼容 `application/json`、SSE（`data:` 行累积）与空体（202）；HTTP 非 2xx 或 JSON-RPC `error` 抛 `McpException`。
  - `AiApi.kt`：`AiConfig(baseUrl,apiKey,model)`（`endpoint` 自动补 `/chat/completions`）、`AiMessage/AiToolCall/AiUsage/AiCompletion`；OpenAI 兼容 `POST /chat/completions`（`stream=false`，`tools` + `tool_choice=auto`），解析 `choices[0].message.content` / `tool_calls[]` / `usage`（含 `prompt_tokens_details.cached_tokens`），非 2xx 把服务端 `error.message` 抛为 `AiException`。
  - `AiChatEngine.kt`：`BoundTool` / `McpConn` / `AiChatResult` / `McpToolNaming`（`m{服务器序号}_{工具名}`，非法字符换 `_`）；对话循环：带工具定义请求 → 若有 `tool_calls` 则逐个调 MCP `tools/call`（结果截断 8000 字符）回填 `role=tool` → 再请求，最多 4 轮；每轮 usage 通过 `onUsage` 回调交给调用方落库，`onStep` 回调更新状态文字；工具未找到/调用失败都以文本告诉模型而不中断。
  - `ChatHistory.kt`：`ChatLine(role,text)` + `ChatHistoryCodec`（只存 user/assistant 文本，最多 40 条；错误提示行不入记录）。
  - `AiChatScreen.kt`：三个卡片——对话（气泡列表 / 输入框 / 发送 / 清空 / 状态行 / 「工具：N 个服务器 M 个工具；累计 Token」）、AI 接口配置（Base URL / API Key（密码掩码）/ 模型 + 保存）、MCP 服务器（列表含启用开关与删除、连接/重新连接全部、新增三字段：名称 / 地址 / 可选 Bearer 令牌）；未连接启用的服务器在首次发送时自动连接；每次 usage 写 `token_usage` 并刷新累计。
- **接入与配置**：
  - `SettingsKeys` 与 `SettingsRepository` 新增 `aiApiBase / aiApiKey / aiModel / mcpServers / aiChatHistory`（全部只存本机 DataStore，不入日志）；`Route.AI_CHAT = "ai_chat"`。
  - 入口：首页「★ 推荐」新增卡片「AI 助手（MCP）」（`HomeCatalog`，glyph `AI`），工具页 `ToolsHubScreen` 顶部新增同名按钮；`MainActivity` 新增 `composable(Route.AI_CHAT)` 并注入 `app.settings` 与 `app.database.tokenUsageDao()`。
  - `AndroidManifest.xml`：恢复 `INTERNET` 权限（注释说明只在用户填写地址后才请求）；`usesCleartextTraffic` 改为 `true`（部分局域网 MCP 服务器只有 `http://`，README / PRIVACY 已提示优先 https）。没有新增任何第三方依赖。
  - `OverlayScreen` 的 Token 卡片说明从「当前版本未接入在线 AI 对话，因此显示 0」改为「1.0.12 起在「AI 助手（MCP）」页对话后这里会累加」——`token_usage` 表与 `TokenUsageDao` 从空表变为真实写入。
- **版本与文档**：`AppInfo` 13 / 1.0.12；`update_notes.json` versionCode 13 + 1.0.12 中英文说明；README（模块数 10、AI 助手小节、进度/测试数字、权限表加 INTERNET 与明文提示）；PRIVACY（生效版本 1.0.12、权限表加 INTERNET、改写「不申请 INTERNET」段、第三方接口表加「AI 接口」「MCP 服务器」两行、API Key/令牌与对话记录的本地存储说明）。
- **新增回归测试**：`feature/ai/src/test/.../AiMcpTest.kt` 10 例——JSON 往返与转义/非法输入、`McpConfigCodec` 往返与丢弃无效记录、`McpToolNaming` 清洗、`McpClient` 握手/tools/list/tools/call（SSE 与 JSON 两种响应体、session id 与 Bearer 令牌回传）、JSON-RPC error 与 HTTP 401、`AiConfig.endpoint`、`AiException` 带服务端错误信息、对话循环（工具调用→回填→回答、usage 回调两次）、轮次上限与缺失工具、对话记录编解码（丢 info 行、保留最近 40 条）。全部用假 `HttpTransport`，不联网。
- **验证（实际输出）**：
  - `./gradlew assembleDebug testDebugUnitTest` → `BUILD SUCCESSFUL in 28s`；15 个测试 XML 合计 **73 个用例、0 失败、0 错误**（其中 `AiMcpTest` 10 例）。
  - `./gradlew :app:lintDebug` → `BUILD SUCCESSFUL in 1m 24s`；SARIF `total 6`，全部 warning、0 error（`UnusedAttribute`、`NewerVersionAvailable`×2、`DataExtractionRules`、`ObsoleteSdkInt`、`UseKtx`，与 1.0.11 相同，无新增）。
  - `aapt2 dump badging` → `versionCode='13' versionName='1.0.12'`；APK 18,805,991 字节，MD5 `5df4a4f235a385413eab82544a0ef14c`。
- **真机验证**（`install_app` 覆盖安装，未卸载、数据保留）：
  - 首屏公告显示「更新公告（versionCode 13）」+ 1.0.12 说明；点「我已知晓」→ EDX 加载页 → 主页显示 `v1.0.12`，迷你音乐条、每日一言正常；
  - 主页 FAB「<>」→ 工具 → 工具页顶部出现「AI 助手（MCP）」→ 进入页面：三个卡片均渲染，显示「工具：0 个服务器 / 0 个；本应用累计 Token：0」；
  - MCP 服务器区填「DeepWiki / https://mcp.deepwiki.com/mcp」→ 「添加服务器」→ 列表出现 DeepWiki（URL、未连接、开关开）→ 「连接 / 重新连接全部」→ 页面顶部变为「已连接 1 个服务器，共 3 个工具」「工具：1 个服务器 / 3 个」（与同日用 curl 直调同一服务器 `tools/list` 得到的 3 个工具一致，证明真机联网、SSE 解析与工具计数都正常）；
  - `stop_app` 后重新启动并再次进入 AI 页：DeepWiki 服务器仍在列表（名称 / 地址 / 开关状态从 DataStore 恢复），状态为「未连接」（连接态为会话内内存态，符合设计）；
  - 验证完毕删除这条测试服务器（列表回到「还没有服务器」），保持设备干净。真机未安装前已有的存档、设置、主题均未受影响。
- **未验证（原因）**：真实 AI 接口对话——没有用户提供的 API Key，所以「发送消息 → 模型返回 → token_usage 落库 → 悬浮窗 Token 卡片累加」整条链路只在单测（假 transport）验证，未在真机调真实模型；MCP `tools/call` 的真机链路同样未跑（只验证了 initialize 与 tools/list）；Bearer 令牌鉴权、局域网 `http://` 服务器也未真机验证；CI 云端结果需在 GitHub Actions 查看。
- **已知限制**：只支持 Streamable HTTP 传输（未实现 2024-11-05 的 GET `/sse` 旧版传输）；对话非流式（无打字机效果）；对话记录只保留文本（不保留工具调用中间消息，重开后不能接着调工具链）；MCP 服务器只在「连接」或首次发送时建立会话，App 重启后需重新连接；`feature:ai` 未做独立持久化的多会话管理。

## 24. 增量迭代记录（versionCode 14 / 1.0.13）

- **需求**：用户「DS工具箱里软件里不需要mcp，或者将mcp功能放在悬浮窗功能里面的，做桌宠功能。连接mt管理器的mcp，查看里面文件夹里的开源代码，和软件安装包完整一下计算器和翻译和字典。」
- **MT 管理器 MCP 核验（实际执行）**：本机 127.0.0.1:9932 上发现 MT MCP（`serverInfo.name = MT MCP`、version 2.26.14，Streamable HTTP + JSON-RPC 2.0，`/mcp` 端点）；调 `tools/list` 返回 **95 个工具**（`mt_file_*` / `mt_apk_*` / `mt_zip_*` / `mt_codec_*` 等）。用它 + 本机只读访问查看了 `/sdcard/MT2/mcp` 里的开源包：`数学计算器.zip`（SuperCalculator，GPL-3.0，引擎走 Symja）、`数学计算器（主要）.zip`（microMathematics，GPL-3.0）、`symja_android_library-master.zip`、`读数.zip`（SudokuGame）、`小游戏.zip` 等，以及一个 `Translator_*.apk`（**未解包/未反编译**）。两个闭源工具箱 APK 未动。
- **桌宠（另一并行会话已落地，本轮核验并补齐）**：`feature/overlay` 新增 `PetState.kt`（等级/饱食/心情 + 按小时衰减 + 编解码）、`PetView.kt`（Canvas 自绘、眨眼、互动跳跃 + 气泡）、`PetService.kt`（specialUse 前台服务：拖动、单击抚摸、双击喂食、位置与状态存文件），`AndroidManifest` 注册服务，`OverlayScreen` 新增桌宠卡片（运行状态、等级/饱食/心情、开启/关闭/喂食/抚摸）并每 1.5s 轮询读数；本轮补了 `PetStateTest` 5 例。
- **MCP 从应用主功能移到悬浮窗**：`HomeCatalog` 删掉「AI 助手（MCP）」首页卡片、`ToolsHubScreen` 删掉对应入口；`OverlayScreen(onOpenAi=…)` 新增「AI 助手（MCP）」卡片，`MainActivity` 在悬浮窗路由把 `onOpenAi` 接到 `Route.AI_CHAT`。**AI 助手页本身保留**（MCP 配置/对话/Token 落库不变），只是不再从首页与工具页暴露。
- **数学计算机（`feature:tools`）**：新增 `CalcEngine.kt`（纯 Kotlin 递归下降求值器）与 `CalculatorScreen.kt`；支持 `+ - * / ^ %`、括号、隐式乘法（`2π` / `3(1+2)`）、后缀 `%`（百分号）与 `!`（阶乘 0–170）、函数 `sin/cos/tan/asin/acos/atan/sinh/cosh/tanh/ln/log/log2/sqrt/cbrt/abs/exp/floor/ceil/round/sign/pow/mod/gcd/lcm/max/min/ncr/npr`、常数 `pi/e/tau/phi`、角/弧度切换、边敲边算与历史 20 条；错误文案直白（除数为 0、括号不匹配、未知符号、阶乘范围等）；结果格式用 `BigDecimal` 保留 12 位有效数字并去尾零（0.1+0.2 → 0.3，1/3 → 0.333333333333）。**不引入 Symja**（应用体积与依赖不变）。
- **翻译（`feature:tools`）**：新增 `TranslateApi.kt` + `TranslateScreen.kt`。顺序：① 内置短语整句匹配（离线，40 句）② `clients5.google.com/translate_a/t?client=dict-chrome-ex`（公开非官方端点，JSON `[[译文, 检测语言]]`，已实测可用）③ MyMemory（免费额度用尽时识别 `MYMEMORY WARNING` 当失败）→ 都失败时 `TranslateFailure` 把所有失败原因拼在提示里。目标语言与自动检测一致时直接返回「无需翻译」，不发网络请求。界面支持源/目标语言选择（自动 + 中英日韩法德西俄）、互换、复制译文、结果标来源。
- **字典（`feature:tools`）**：新增 `DictApi.kt` + `DictionaryScreen.kt` + `OfflineTexts.kt`（内置 150 词常用词表 + 40 句常用短语）。顺序：离线词表 → `dict.youdao.com/suggest`（英汉简释，返回多条）→ `api.dictionaryapi.dev`（英英释义/音标/例句，仅英文单词）；每个结果带 `source` 标签，完全查不到时明说「没查到」而不编造。界面有最近查询记录。
- **工程改动**：`Json.kt` 与 `Http.kt` 从 `feature:ai` 移到 `core:common`（`Http.kt` 追加 `httpGetText()` GET 助手），`feature:ai` 各文件同步 import；删除已无用的 `ToolPlaceholderScreen.kt`；`feature:tools/build.gradle.kts` 显式加 `kotlinx-coroutines-android`；`MainActivity` 三个占位路由改成 `CalculatorScreen` / `TranslateScreen` / `DictionaryScreen`；`HomeCatalog` 与 `ToolsHubScreen` 去掉「（下一阶段）」并更新副标题；`AppInfo` 14 / 1.0.13；`update_notes.json` versionCode 14。
- **新增回归测试**：`feature:tools/ToolsFeatureTest` 9 例（计算器：优先级、0.1+0.2、1/3、2^3^2、5!、50%、√9、3(1+2)、2pi、角度制 sin(30)=0.5、asin(1)=90、log/ln/sqrt/mod/gcd/ncr/npr、8 类错误文案、format 边界；离线词表命中/未命中；Google 响应三种形态与 HTML 实体、detect；translate 离线优先/在线成功/双源失败报错；有道与 Free Dictionary 解析；lookup 合并离线与在线 + 接口全失败仍拿离线结果 + 查不到返回空）；`feature:overlay/PetStateTest` 5 例（等级经验、按整小时衰减与 24 小时封顶、互动 clamp、编解码与垃圾数据、表情/心情文案）。
- **验证（实际输出）**：
  - `./gradlew assembleDebug testDebugUnitTest` → `BUILD SUCCESSFUL in 26s`；**17 个测试 XML 合计 90 个用例、0 失败、0 错误**（`ToolsFeatureTest` 9、`PetStateTest` 5、`AiMcpTest` 10、`CoreCommonTest` 3、其余 63）。
  - `./gradlew :app:lintDebug` → `BUILD SUCCESSFUL in 1m 30s`；SARIF `total 6`，全 warning、**0 error**（与 1.0.12 相同，无新增）。
  - `aapt2 dump badging` → `versionCode='14' versionName='1.0.13'`；APK 18,904,703 字节。
- **外部接口实测（本机 curl）**：`clients5.google.com/translate_a/t?client=dict-chrome-ex&sl=auto&tl=zh-CN&q=hello%20world` → `[["你好世界","en"]]`；`dict.youdao.com/suggest?num=3&doctype=json&q=apple` → `entries[{entry,explain}]`；`api.dictionaryapi.dev/api/v2/entries/en/hello` → 音标/释义 JSON；`api.mymemory.translated.net` → 「今日免费额度已用完」警告（已在代码里当失败处理）；`edge.microsoft.com/translate/auth`（Bing）→ 空 token（未采用）。
- **未验证 / 已知限制**：真机上的翻译与字典在线请求未逐个实测（依赖设备当时网络）；计算器只做数值求值，不做符号求导/解方程/画图（不引 Symja）；翻译离线只能是 40 句短语；字典离线词表 150 词；桌宠的窗口拖拽/喂食/抚摸手感与前台服务通知未逐个真机实测（本轮以单测 + 编译 + 覆盖安装为主）；CI 云端结果需在 GitHub Actions 查看。

## 25. 增量迭代记录（versionCode 15 / 1.0.14）

- **目标**：把「自定义」分区里只做了一半或没有入口的项目补完。
- **改动（实际执行）**：
  - `core:designsystem` 新增 `HexColors.kt`：纯 Kotlin 的十六进制颜色解析（接 `RRGGBB` / `#RRGGBB` / `AARRGGBB` / `#AARRGGBB`，`normalize()` 转大写、非法返回 null，`parse()` 返回 Compose `Color`），不依赖 `android.graphics.Color.parseColor`，可直接 JVM 单测。
  - `ThemePreset.kt` 新增 `ThemePresets.customPrimaryChoices`（10 色板：红/粉/紫/蓝/青/绿松/绿/橙/黄/灰）与 `withCustomPrimary(preset, hex)`：**只覆盖** `lightPrimary`（直接用）与 `darkPrimary`（`lerp(color, White, 0.35)` 保证暗底可读），次色/背景不变；空串或非法值原样返回预设。
  - `DsTheme` 新增 `customPrimaryHex: String = ""` 参数，`MainActivity` 从 `settings.customPrimary` 传入。
  - `SettingsKeys.CUSTOM_PRIMARY = "custom_primary"`（已加入 `ALL`）；`SettingsRepository` 新增 `customPrimary` Flow 与 `setCustomPrimary()`。
  - `feature:home` 新增 `AlbumBackground.kt`：`pickIndex(count, seed)`（纯函数，空相册 -1、负/极值 seed 安全）+ `pickRandom(context, seed)`（MediaStore 按 `DATE_MODIFIED DESC` 取最近 400 张图片的 `_ID`，随机挑一张返回 `content://` URI；无权限/相册为空/查询异常返回 null）。`MainActivity` 用 `LaunchedEffect(randomAlbum, imagesGranted, dateKey, resumeTick)` 在每次回到前台重抽（`ON_RESUME` 时 `resumeTick += 1`），主页背景优先级：**随机相册图 → 已选背景图 → 背景纯色 → 主题背景**。
  - `CustomizationScreen.kt` 重写：副标题（可一键恢复默认）、8 套预设 + **自定义主色**（色板选中 / 取消）、背景纯色（7 个预设 + 自定义 `#RRGGBB` 输入，非法仅提示、不写入）、背景图（Photo Picker 不变）、随机相册图（文案改为真实行为）、**自定义每日一言**（输入≤120 字 + 添加 + 列表逐条删除）、桌面图标切换；新增 `CustomQuoteItem(id, text)` 供 `MainActivity` 从 Room `quote_custom` 映射，并通过 `QuoteRepository.addCustom/removeCustom` 写入/删除。
  - `AppInfo` 15 / 1.0.14；`update_notes.json` versionCode 15（中英）；`README.md`、`PRIVACY.md`（生效版本 1.0.14、图片权限说明改为“随机取一张相册图作背景、不上传”）同步。
- **新增回归测试**：`feature:home/CustomizationTest` 6 例（十六进制规范化与非法值、ARGB 解析、自定义主色只改主色且空/非法回退、色板全部合法、相册下标边界、`SettingsKeys.ALL` 包含 `custom_primary`）。
- **验证（实际输出）**：
  - `./gradlew assembleDebug testDebugUnitTest` → `BUILD SUCCESSFUL`；**18 个测试 XML 合计 93 用例、0 失败、0 错误**。
  - `./gradlew :app:lintDebug` → `BUILD SUCCESSFUL`；SARIF 共 **6 条**（全部 warning、0 error；曾因 `resumeTick` 用 `mutableStateOf(0)` 出现过第 7 条 `AutoboxingStateCreation`，改为 `mutableIntStateOf(0)` 后消除）。
  - `aapt2 dump badging` → `versionCode='15' versionName='1.0.14'`；最终覆盖安装的 APK 19,182,477 字节（MD5 `b142dd777f1f4a7226d0d22f2d913b59`）。
  - 真机验证中发现的问题已修：自定义页的操作反馈原本在页面顶部（改动多在下半部，切完看不到），改为固定浮在底部的胶囊提示（不跟随滚动，点一下关闭）。
- **真机验证（实际输出）**：覆盖安装后 `mt_apk_list_installed_apps` 读到 `versionName=1.0.14 / versionCode=15 / size=19182477`；自定义页出现「自定义主色」10 色板与「取消自定义主色」；点「红」→ 提示「主色已改为「红」（次色与背景仍用当前预设）」；自定义颜色填非法值仅提示不写入，填 `#112233` → 提示「背景纯色已设为 #112233」；自定义每日一言添加「慢慢来，比较快。」→ 列表显示「已添加 1 条（仅存本机）」+ 条目 + 删除按钮，点删除后回到空列表并提示已删除；「随机相册图」开关为开且有图片权限时，主页截图确认背景已是相册图片；测完已把背景恢复为「默认」并取消自定义主色、删除测试条目，并重新开启桌宠（覆盖安装会停掉其前台服务）。
- **未验证 / 已知限制**：自定义主色的实际配色观感只靠代码与截图粗看（截图确认主题已换成主色，但没有逐套对比）；相册图取图只验证了“能取到并显示”，未逐个验证权限被拒/相册为空/图片解码失败的回退分支（已写 runCatching 回退，未真机触发）；在线音乐账号源、倒数日提醒调度仍为已知缺口。

## 26. 增量迭代记录（versionCode 16 / 1.0.15）

- **目标**：① 悬浮窗全部功能的开关搬进设置，关总开关后没有悬浮窗功能；② 随机照片默认关闭且可自定义随机照片；③ 用 MT 管理器目录里的图片做软件图标；④ 自定义颜色改成色盘点选。
- **改动（实际执行）**：
  - **设置页新增「悬浮窗功能」卡**（`SettingsScreen` 新增参数 `overlayEnabled / onOverlayEnabledChange / panelRunning / onPanelToggle / petRunning / onPetToggle`）：总开关（默认开）+ 桌面悬浮窗面板 + 桌宠；没悬浮窗权限时打开开关会先跳系统授权页；两个子开关的状态由 `MainActivity` 轮询真实服务回查（`serviceRunning(ActivityManager)` / `PetService.running`，1.5s 一次）。
  - `SettingsKeys` 新增 `OVERLAY_ENABLED = "overlay_enabled"`（默认 true）与 `RANDOM_PHOTOS = "random_photos"`；`SettingsRepository` 新增 `overlayEnabled`、`randomPhotos` 与 setter。
  - **总开关关闭 = 没有悬浮窗功能**：`MainActivity` 的 `LaunchedEffect(overlayEnabled)` 立即给 `OverlayService` / `PetService` 发 STOP 并 `stopService`；`OverlayScreen(overlayEnabled=…)` 顶部显示「悬浮窗功能已在「设置」里关闭」并隐藏权限/悬浮窗/桌宠卡片；`OverlayScreen` 里的「开启悬浮窗/关闭悬浮窗/开启桌宠/关闭桌宠」按钮删除，改为只显示运行状态并提示「开关在设置」；保留喂食/抚摸、刷新、AI 助手（MCP）与 Token 用量。
  - **自定义随机照片**：`AlbumBackground` 新增 `MAX_CUSTOM_PHOTOS = 30`、`joinPhotoUris / parsePhotoUris / pickFromList`，`pickRandom(context, seed, customUris)` 先看自定义列表、再回退 MediaStore 相册；`CustomizationScreen` 用 `PickMultipleVisualMedia(30)` 多选并 `takePersistableUriPermission`，可「清除已选」；已有自定义照片时打开开关不申请图片权限。开关默认关闭（`K_ALBUM ?: false`）。
  - **自定义颜色改色盘**：新增 `core:designsystem/ColorPalette`（8×8 = 64 色：红橙黄绿青蓝紫各 8 级 + 黑白灰一行）；`CustomizationScreen` 的主色与背景色都改成「打开色盘选…」+ 64 个圆点色块（选中带 3dp 描边），删掉原十六进制输入框；删除已被取代的 `ThemePresets.customPrimaryChoices`。
  - **软件图标**：从 MT 管理器目录 `/sdcard/MT2/mcp/桌面图标.jpg`（MT MCP `mt_file_list` 读到，320×320）用 JDK `ImageIO` 生成 5 个密度 `app/src/main/res/mipmap-{m,h,xh,xxh,xxxh}dpi/ic_launcher_art_foreground.png`（108dp 画布内 78dp 图、最近邻缩放保持像素感）；`mipmap-anydpi-v26/ic_launcher.xml` 改为 `background=@color/ic_launcher_art_background(#FFFFFF)` + `foreground=@mipmap/ic_launcher_art_foreground`，`monochrome` 仍用原矢量；`ic_launcher_alt.xml`（备选图标）不动。同步删除已无用的 `colors.xml/ic_launcher_background`，把 3 处 `Uri.parse` 改成 `toUri()`。
  - `AppInfo` 16 / 1.0.15；`update_notes.json` versionCode 16（中英）；README / PRIVACY / 本节；设置页权限文案里的「随机相册图」改为「随机照片」并说清申请时机。
- **新增测试**：`CustomizationTest` 扩到 8 例（新增：色盘 64 色合法且去重、自定义随机照片编码/解码/去重/封顶/抽签）。
- **验证（实际输出）**：
  - `./gradlew assembleDebug testDebugUnitTest` → `BUILD SUCCESSFUL`；**18 个测试 XML 合计 95 用例、0 失败、0 错误**。
  - `./gradlew :app:lintDebug` → `BUILD SUCCESSFUL`；SARIF **5 条**（全 warning、0 error；1.0.14 是 6 条，本轮把 3 处 `Uri.parse` 改 `toUri()` 去掉了 UseKtx，因换图标删掉无用的 `ic_launcher_background` 去掉 UnusedResources）。
  - `aapt2 dump badging` → `versionCode='16' versionName='1.0.15'`；APK 19,671,182 字节（MD5 `ed34aad17cd1afbc24efedc4261b54f4`）；`aapt2 dump resources` 确认 `mipmap/ic_launcher_art_foreground` 有 mdpi/hdpi/xhdpi/xxhdpi/xxxhdpi 五份 PNG。
- **真机验证（实际输出）**：设置页出现「悬浮窗功能」卡，三个开关默认状态为：总开关开、面板未开、桌宠未开；打开桌宠开关 → 卡片变「桌宠：运行中」且 `list_windows` 出现独立小窗口（341×341）；关掉总开关 → 卡片变「已关闭」提示，桌宠窗口从 `list_windows` 消失；此时悬浮窗页只显示「悬浮窗功能已在「设置」里关闭」+ AI 助手（MCP）+ Token 用量；再次打开总开关 → 两个子开关回来，重新开桌宠后又出现桌宠窗口。自定义页：主色与背景色都是「打开色盘选…」按钮，打开后无障碍树里有 64 个色块（8 行×8 列），点蓝色块 → 「当前：#3B6EF5」+ 提示「主色已改为 #3B6EF5」，点「取消自定义主色」恢复；随机照片段开关为关（默认关），有「选择自定义随机照片」按钮与说明；桌面图标段「默认图标」已切到新图标（`activityName` 从「DS 工具」变回「DS 工具箱」）。
- **未验证 / 已知限制**：没有在真机上用系统照片选择器实际多选自定义随机照片（开关与按钮存在、编码/解码与抽签有单测）；没有在真机桌面上截图看到新图标（只验证了资源打进 APK、默认别名生效）；相册随机取图仍依赖图片权限。

## 27. 增量迭代记录（versionCode 17 / 1.0.16）

- **目标**：① 设置里也可以自定义；② 优化自定义（加返回按钮）；③ 把 `docs/screenshots/` 里补上部分真机截图。
- **改动（实际执行）**：
  - **设置页新增「自定义」卡**（`SettingsScreen` 新增参数 `presetName / customPrimary / backgroundColor / randomPhotosEnabled / customPhotoCount / onOpenCustomization`，均为默认值参数）：显示当前主题、主色、背景色与随机照片状态（未开 / 从相册随机 / 自定义 N 张），点「打开自定义（配色 / 背景 / 随机照片 / 每日一言 / 图标）」走 `navController.navigate(Route.CUSTOMIZATION)`（与主页「换背景」同一个页面，入栈而不替换）。
  - **自定义页加「← 返回」**（`CustomizationScreen` 新增 `onBack: () -> Unit = {}`，`MainActivity` 传 `navController.popBackStack()`）：这页不在 `TAB_ROUTES`，底部导航不显示，原先只能靠系统返回手势。
  - **真机截图入仓**：用 `Automatic_ui_base:get_page_screenshot_image` 实际截屏 → `docs/screenshots/02_home_default/02_home_default.png`、`docs/screenshots/04_customization/04_customization.png`（8×8 色盘展开）、`docs/screenshots/09_settings/09_settings.png`（含「自定义」卡），删除这三个目录的占位 README；其余 6 个目录仍为占位。README 的截图表与进度标题同步。
  - `AppInfo` 17 / 1.0.16；`update_notes.json` versionCode 17（中英）。
- **验证（实际输出）**：
  - `ANDROID_HOME=/root/android-sdk ./gradlew assembleDebug testDebugUnitTest :app:lintDebug` → `BUILD SUCCESSFUL`；单测 **95 用例、0 失败、0 错误**；lint SARIF **5 条**（`NewerVersionAvailable`×2、`UnusedAttribute`、`DataExtractionRules`、`ObsoleteSdkInt`，全警告 0 error）。
  - APK 19,171,656 字节（MD5 `f783142f24ccc6834353f45866d19c29`）；覆盖安装用 `mt_apk_install`（MT MCP 只能读 Home `/sdcard/MT2/mcp`，先把 APK 拷进去，装完已删除），`mt_apk_list_installed_apps` 读到 `versionName=1.0.16 / versionCode=17 / size=19171656`。
  - 真机 UI：更新公告显示「更新公告（versionCode 17）」+ 1.0.16 文案；设置页滑到「自定义」卡 → 读到「当前主题：樱粉 / Sakura｜主色：跟随预设｜背景色：#EEF4FF」与「随机照片：已关闭（默认关闭）」；点「打开自定义（…）」→ 进入自定义页，无障碍树顶部出现「← 返回」+「自定义」；打开主色色盘 → 64 个色块（8×8）；点「浅蓝」→ 「当前：#EEF4FF」；点「← 返回」→ 回到设置页且卡片显示背景色 #EEF4FF（返回已生效）。验完后把「悬浮窗功能」总开关重新打开（两个子开关保持未开启），并把误触的浅灰背景改回浅蓝。
- **未验证 / 已知限制**：剩下 6 张截图仍为占位（未拍）；自定义主色未逐色看观感；本轮未新增单测（只是入口与返回按钮等 UI 连接改动）；`ANDROID_HOME` 需在命令行里显式给（仓库未写 `local.properties`）。
