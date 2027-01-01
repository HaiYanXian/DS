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
                Text("申请时机：仅在“悬浮窗”页主动开启时跳系统授权页，需用户手动打开开关。", style = MaterialTheme.typography.bodySmall)
                Text("图片/存储（随机相册图）：${if (imagesGranted) "已授予" else "未授予（Photo Picker 选背景图无需权限）"}", color = if (imagesGranted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                Text("申请时机：仅在自定义页主动打开“随机相册图”开关时。", style = MaterialTheme.typography.bodySmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onRequestNotification, modifier = Modifier.weight(1f)) { Text("申请通知权限") }
                    OutlinedButton(onClick = onOpenOverlaySettings, modifier = Modifier.weight(1f)) { Text("悬浮窗授权页") }
                }
                Text("以上状态为系统实际查询结果；拒绝后功能降级，不崩溃、不重复弹窗。", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
