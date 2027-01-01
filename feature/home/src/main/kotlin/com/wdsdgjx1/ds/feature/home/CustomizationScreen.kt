package com.wdsdgjx1.ds.feature.home

import android.Manifest
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.wdsdgjx1.ds.core.common.AppInfo
import com.wdsdgjx1.ds.core.designsystem.ThemePresets

private val BG_COLOR_OPTIONS: List<Pair<String, String>> = listOf(
    "" to "默认",
    "#FFFFFF" to "纯白",
    "#EEF4FF" to "浅蓝",
    "#FFF1F6" to "浅粉",
    "#FFF8EC" to "米白",
    "#F3F0FF" to "浅紫",
    "#F3F4F6" to "浅灰",
)

@Composable
fun CustomizationScreen(
    presetId: String,
    subtitle: String,
    backgroundColor: String,
    backgroundImage: String,
    randomAlbumEnabled: Boolean,
    onSelectPreset: (String) -> Unit,
    onSubtitleChange: (String) -> Unit,
    onBackgroundColorChange: (String) -> Unit,
    onBackgroundImageChange: (String) -> Unit,
    onRandomAlbumChange: (Boolean) -> Unit,
) {
    val context = LocalContext.current
    var message by remember { mutableStateOf<String?>(null) }
    var altIcon by remember { mutableStateOf(readAltIconEnabled(context)) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            onBackgroundImageChange(uri.toString())
        }
    }

    val storagePermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        onRandomAlbumChange(granted)
        message = if (granted) "已授予图片权限，随机相册图已开启" else "未授予图片权限，随机相册图保持关闭（不影响 Photo Picker 选背景图）"
    }

    fun hasImagePermission(): Boolean {
        val perm = if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_IMAGES else Manifest.permission.READ_EXTERNAL_STORAGE
        return context.checkSelfPermission(perm) == PackageManager.PERMISSION_GRANTED
    }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("自定义", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        message?.let { Text(it, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodySmall) }

        Text("主页副标题", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        OutlinedTextField(
            value = subtitle,
            onValueChange = onSubtitleChange,
            singleLine = true,
            label = { Text("副标题（默认：${AppInfo.DEFAULT_HOME_SUBTITLE}）") },
            modifier = Modifier.fillMaxWidth(),
        )

        Text("主题预设（8 套）", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        ThemePresets.all.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { preset ->
                    FilterChip(
                        selected = preset.id == presetId,
                        onClick = { onSelectPreset(preset.id) },
                        label = { Text("${preset.nameZh} / ${preset.nameEn}") },
                    )
                }
            }
        }

        Text("背景纯色", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        BG_COLOR_OPTIONS.chunked(4).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                row.forEach { (hex, name) ->
                    val selected = backgroundColor == hex
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(
                                if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            )
                            .clickable { onBackgroundColorChange(hex) }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(16.dp)
                                .clip(RoundedCornerShape(50))
                                .background(if (hex.isEmpty()) MaterialTheme.colorScheme.background else Color(android.graphics.Color.parseColor(hex))),
                        )
                        Text(name, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }

        Text("背景图", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedButton(onClick = {
                picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            }) { Text("从相册选择背景图") }
            if (backgroundImage.isNotBlank()) {
                OutlinedButton(onClick = { onBackgroundImageChange("") }) { Text("清除背景图") }
            }
        }
        Text(
            text = if (backgroundImage.isNotBlank()) "已设置背景图（叠加半透明遮罩保证文字可读）。" else "未设置背景图，使用主题背景或背景纯色。Photo Picker 选图无需存储权限。",
            style = MaterialTheme.typography.bodySmall,
        )

        Text("随机相册图", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Switch(
                checked = randomAlbumEnabled,
                onCheckedChange = { want ->
                    if (!want) {
                        onRandomAlbumChange(false)
                    } else if (hasImagePermission()) {
                        onRandomAlbumChange(true)
                        message = "随机相册图已开启（使用已授予的图片权限）"
                    } else {
                        val perm = if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_IMAGES else Manifest.permission.READ_EXTERNAL_STORAGE
                        storagePermission.launch(perm)
                    }
                },
            )
            Text("开启后在主页随机展示相册图片作为背景（仅此项会申请图片/存储权限）", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(start = 8.dp))
        }

        Text("桌面图标", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = !altIcon, onClick = {
                setLauncherAlias(context, alt = false)
                altIcon = false
                message = "已切换到默认图标「DS 工具箱」（桌面可能需要几秒刷新）"
            }, label = { Text("默认图标") })
            FilterChip(selected = altIcon, onClick = {
                setLauncherAlias(context, alt = true)
                altIcon = true
                message = "已切换到备选图标「DS 工具」（桌面可能需要几秒刷新）"
            }, label = { Text("备选图标") })
        }

        Text(
            "提示：推荐卡片的拖动排序与排序锁定在主页「★ 推荐」右侧切换。",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private fun readAltIconEnabled(context: android.content.Context): Boolean {
    return runCatching {
        val comp = ComponentName(context.packageName, "${context.packageName}.LauncherAlt")
        context.packageManager.getComponentEnabledSetting(comp) == PackageManager.COMPONENT_ENABLED_STATE_ENABLED
    }.getOrDefault(false)
}

/** 桌面图标 activity-alias 切换：先启用目标别名，再禁用旧别名（不杀进程）。 */
private fun setLauncherAlias(context: android.content.Context, alt: Boolean) {
    runCatching {
        val pm = context.packageManager
        val defaultAlias = ComponentName(context.packageName, "${context.packageName}.LauncherDefault")
        val altAlias = ComponentName(context.packageName, "${context.packageName}.LauncherAlt")
        val enable = if (alt) altAlias else defaultAlias
        val disable = if (alt) defaultAlias else altAlias
        pm.setComponentEnabledSetting(enable, PackageManager.COMPONENT_ENABLED_STATE_ENABLED, PackageManager.DONT_KILL_APP)
        pm.setComponentEnabledSetting(disable, PackageManager.COMPONENT_ENABLED_STATE_DISABLED, PackageManager.DONT_KILL_APP)
    }
}
