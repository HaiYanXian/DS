import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

// 版本号单一来源：:core:common 的 AppInfo.kt（避免 gradle / AppInfo / update_notes 三处手改漏改）
val appInfoText = file("../core/common/src/main/kotlin/com/wdsdgjx1/ds/core/common/AppInfo.kt").readText()
fun appInfoConst(name: String): String {
    val pattern = Regex("""const val $name = "?([^"\n]+)"?""")
    return pattern.find(appInfoText)?.groupValues?.get(1)?.trim() ?: error("AppInfo.$name 未找到")
}

val dsVersionCode = appInfoConst("VERSION_CODE").toInt()
val dsVersionName = appInfoConst("VERSION_NAME")

// 更新公告里的 versionCode 必须与 AppInfo 一致，不一致直接让构建失败
val notesVersionCode = Regex(""""versionCode"\s*:\s*(\d+)""")
    .find(file("src/main/res/raw/update_notes.json").readText())?.groupValues?.get(1)?.toInt()
require(notesVersionCode == dsVersionCode) {
    "update_notes.json 的 versionCode=$notesVersionCode 与 AppInfo.VERSION_CODE=$dsVersionCode 不一致"
}

// release 签名：只有本机存在 keystore.properties 时才配置（该文件与 .jks 不入库）
val keystoreProps = Properties().apply {
    val f = rootProject.file("keystore.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}

android {
    namespace = "com.wdsdgjx1.ds"
    compileSdk = 37
    compileSdkMinor = 1

    defaultConfig {
        applicationId = "com.wdsdgjx1.ds"
        minSdk = 26
        targetSdk = 37
        versionCode = dsVersionCode
        versionName = dsVersionName
    }

    signingConfigs {
        if (!keystoreProps.isEmpty) {
            create("release") {
                storeFile = file(keystoreProps.getProperty("storeFile"))
                storePassword = keystoreProps.getProperty("storePassword")
                keyAlias = keystoreProps.getProperty("keyAlias")
                keyPassword = keystoreProps.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            if (!keystoreProps.isEmpty) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }

    buildFeatures { compose = true }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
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
    implementation(project(":feature:ai"))

    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.material3)
    implementation(libs.compose.foundation)
    implementation(libs.compose.animation)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.room.runtime)

    testImplementation(libs.junit)
}
