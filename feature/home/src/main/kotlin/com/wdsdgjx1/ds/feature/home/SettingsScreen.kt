package com.wdsdgjx1.ds.feature.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.wdsdgjx1.ds.core.common.AppInfo

const val OPEN_SOURCE_URL = "https://github.com/HaiYanXian/DS"
const val CONTACT_EMAIL = "a2158025652@Outlook.com"

@Composable
fun SettingsScreen(
    darkModeValue: Int,
    onDarkModeChange: (Int) -> Unit,
    logEnabled: Boolean,
    onLogEnabledChange: (Boolean) -> Unit,
    onResetStartup: () -> Unit,
    notificationGranted: Boolean = false,
    overlayGranted: Boolean = false,
    imagesGranted: Boolean = false,
    onRequestNotification: () -> Unit = {},
    onOpenOverlaySettings: () -> Unit = {},
    onOpenCacheCleaner: () -> Unit = {},
    overlayEnabled: Boolean = true,
    onOverlayEnabledChange: (Boolean) -> Unit = {},
    panelRunning: Boolean = false,
    onPanelToggle: (Boolean) -> Unit = {},
    petRunning: Boolean = false,
    onPetToggle: (Boolean) -> Unit = {},
    presetName: String = "",
    customPrimary: String = "",
    backgroundColor: String = "",
    randomPhotosEnabled: Boolean = false,
    customPhotoCount: Int = 0,
    onOpenCustomization: () -> Unit = {},
) {
    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("设置", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)

        // 权限与授权状态：显示系统实际状态，不假称已授予
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("权限与授权状态", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text("通知（POST_NOTIFICATIONS）：${if (notificationGranted) "已授予" else "未授予"}", color = if (notificationGranted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error)
                Text("申请时机：首次播放音乐；拒绝不影响播放。", style = MaterialTheme.typography.bodySmall)
                Text("悬浮窗（SYSTEM_ALERT_WINDOW）：${if (overlayGranted) "已授予" else "未授予"}", color = if (overlayGranted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error)
                Text("申请时机：在「悬浮窗功能」里开启面板/桌宠但未授权时跳系统授权页，需用户手动打开开关。", style = MaterialTheme.typography.bodySmall)
                Text("图片/存储（随机照片）：${if (imagesGranted) "已授予" else "未授予（自己指定随机照片 / 背景图走 Photo Picker，无需权限）"}", color = if (imagesGranted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                Text("申请时机：仅在自定义页打开「随机照片」开关且没有自己指定照片时。", style = MaterialTheme.typography.bodySmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onRequestNotification, modifier = Modifier.weight(1f)) { Text("申请通知权限") }
                    OutlinedButton(onClick = onOpenOverlaySettings, modifier = Modifier.weight(1f)) { Text("悬浮窗授权页") }
                }
                Text("以上状态为系统实际查询结果；拒绝后功能降级，不崩溃、不重复弹窗。", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        // 悬浮窗全部功能的开关集中在设置页；总开关关掉后桌面上不会有任何悬浮窗/桌宠
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("悬浮窗功能", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Switch(checked = overlayEnabled, onCheckedChange = onOverlayEnabledChange)
                    Text(
                        "总开关（默认开；关闭后桌面悬浮窗、桌宠全部停止且无法开启）",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(start = 8.dp),
                    )
                }
                if (overlayEnabled) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Switch(checked = panelRunning, onCheckedChange = onPanelToggle)
                        Text(
                            "桌面悬浮窗面板：${if (panelRunning) "运行中" else "未开启"}",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(start = 8.dp),
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Switch(checked = petRunning, onCheckedChange = onPetToggle)
                        Text(
                            "桌宠：${if (petRunning) "运行中" else "未开启"}",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(start = 8.dp),
                        )
                    }
                    Text(
                        "悬浮窗面板与桌宠都需要系统悬浮窗权限（见上方权限卡）；没授权时打开开关会先跳系统授权页。开关状态按真实服务回查。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    Text(
                        "已关闭：桌面悬浮窗与桌宠既不会显示，也不能从其他页面开启；悬浮窗页只保留 AI 助手（MCP）与 Token 用量。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("深色模式", style = MaterialTheme.typography.titleMedium)
                Text(
                    when (darkModeValue) {
                        1 -> "当前：开启"
                        2 -> "当前：关闭"
                        else -> "当前：跟随系统"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = darkModeValue == 0, onClick = { onDarkModeChange(0) }, label = { Text("跟随系统") })
                    FilterChip(selected = darkModeValue == 1, onClick = { onDarkModeChange(1) }, label = { Text("开") })
                    FilterChip(selected = darkModeValue == 2, onClick = { onDarkModeChange(2) }, label = { Text("关") })
                }
            }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("本地日志写入", style = MaterialTheme.typography.titleMedium)
                Switch(checked = logEnabled, onCheckedChange = onLogEnabledChange)
                Text("关闭后不再写本地日志文件。", style = MaterialTheme.typography.bodySmall)
            }
        }

        // 自定义入口：和主页「换背景」进的是同一个自定义页，设置里也能直接改
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("自定义", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    "当前主题：${presetName.ifBlank { "未读取" }}｜主色：${customPrimary.ifBlank { "跟随预设" }}｜背景色：${backgroundColor.ifBlank { "默认" }}",
                    style = MaterialTheme.typography.bodySmall,
                )
                Text(
                    when {
                        !randomPhotosEnabled -> "随机照片：已关闭（默认关闭）"
                        customPhotoCount > 0 -> "随机照片：已开启（只从你选的 $customPhotoCount 张里抽）"
                        else -> "随机照片：已开启（从相册随机，需图片权限）"
                    },
                    style = MaterialTheme.typography.bodySmall,
                )
                Text(
                    "色盘选主色与背景色、背景图、随机照片、每日一言、桌面图标都在自定义页里改；这里和主页「自定义」是同一个页面。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedButton(onClick = onOpenCustomization, modifier = Modifier.fillMaxWidth()) {
                    Text("打开自定义（配色 / 背景 / 随机照片 / 每日一言 / 图标）")
                }
            }
        }

        OutlinedButton(onClick = onOpenCacheCleaner, modifier = Modifier.fillMaxWidth()) {
            Text("应用缓存数据清理")
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("关于", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text("开源地址：$OPEN_SOURCE_URL", style = MaterialTheme.typography.bodyMedium)
                Text("隐私政策：本应用不收集、不上传任何个人信息；无埋点、无统计、无广告、无崩溃上报。", style = MaterialTheme.typography.bodyMedium)
                Text("建议箱：$CONTACT_EMAIL（仅调起系统邮件客户端）", style = MaterialTheme.typography.bodyMedium)
                Text("协议：GPL-3.0", style = MaterialTheme.typography.bodyMedium)
                Text("版本：${AppInfo.VERSION_NAME} (versionCode ${AppInfo.VERSION_CODE})", style = MaterialTheme.typography.bodyMedium)
            }
        }

        OutlinedButton(onClick = onResetStartup, modifier = Modifier.fillMaxWidth()) {
            Text("重新体验首次启动流程（清除启动标记）")
        }
    }
}
