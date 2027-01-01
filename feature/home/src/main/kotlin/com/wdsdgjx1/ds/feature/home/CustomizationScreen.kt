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
import androidx.compose.material3.Surface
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
import com.wdsdgjx1.ds.core.designsystem.HexColors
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

/** 自定义每日一言条目（由 MainActivity 从 Room 的 quote_custom 映射而来）。 */
data class CustomQuoteItem(val id: Long, val text: String)

@Composable
fun CustomizationScreen(
    presetId: String,
    subtitle: String,
    backgroundColor: String,
    backgroundImage: String,
    randomAlbumEnabled: Boolean,
    customPrimary: String,
    customQuotes: List<CustomQuoteItem>,
    onSelectPreset: (String) -> Unit,
    onSubtitleChange: (String) -> Unit,
    onBackgroundColorChange: (String) -> Unit,
    onBackgroundImageChange: (String) -> Unit,
    onRandomAlbumChange: (Boolean) -> Unit,
    onCustomPrimaryChange: (String) -> Unit,
    onAddQuote: (String) -> Unit,
    onRemoveQuote: (Long) -> Unit,
) {
    val context = LocalContext.current
    var message by remember { mutableStateOf<String?>(null) }
    var altIcon by remember { mutableStateOf(readAltIconEnabled(context)) }
    var customBgInput by remember { mutableStateOf("") }
    var quoteDraft by remember { mutableStateOf("") }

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

    fun hasImagePermission(): Boolean = imagePermissionGranted(context)

    Box(modifier = Modifier.fillMaxSize()) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("自定义", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)

        Text("主页副标题", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        OutlinedTextField(
            value = subtitle,
            onValueChange = onSubtitleChange,
            singleLine = true,
            label = { Text("副标题（默认：${AppInfo.DEFAULT_HOME_SUBTITLE}）") },
            modifier = Modifier.fillMaxWidth(),
        )
        if (subtitle != AppInfo.DEFAULT_HOME_SUBTITLE) {
            OutlinedButton(onClick = {
                onSubtitleChange(AppInfo.DEFAULT_HOME_SUBTITLE)
                message = "副标题已恢复默认"
            }) { Text("恢复默认副标题") }
        }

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

        Text("自定义主色", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        ThemePresets.customPrimaryChoices.chunked(5).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                row.forEach { (hex, name) ->
                    SwatchChip(hex = hex, name = name, selected = customPrimary == hex) {
                        onCustomPrimaryChange(hex)
                        message = "主色已改为「$name」（次色与背景仍用当前预设）"
                    }
                }
            }
        }
        if (customPrimary.isNotBlank()) {
            OutlinedButton(onClick = {
                onCustomPrimaryChange("")
                message = "已取消自定义主色，恢复预设主色"
            }) { Text("取消自定义主色（用预设主色）") }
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
                                .background(HexColors.parse(hex) ?: MaterialTheme.colorScheme.background),
                        )
                        Text(name, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = customBgInput,
                onValueChange = { customBgInput = it },
                singleLine = true,
                label = { Text("自定义颜色 #RRGGBB") },
                modifier = Modifier.weight(1f),
            )
            OutlinedButton(onClick = {
                val hex = HexColors.normalize(customBgInput)
                if (hex == null) {
                    message = "颜色格式不对：请填 #RRGGBB（例如 #334455）"
                } else {
                    onBackgroundColorChange(hex)
                    customBgInput = ""
                    message = "背景纯色已设为 $hex"
                }
            }) { Text("应用") }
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
            Text("开启后从相册最近 ${AlbumBackground.MAX_CANDIDATES} 张图片里随机取一张作主页背景（仅此项会申请图片/存储权限）", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(start = 8.dp))
        }
        Text(
            "开启时优先用随机相册图，否则用上面选的背景图 / 纯色 / 主题背景；每次回到应用会重新抽一张，抽不到就自动回退。",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Text("自定义每日一言", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = quoteDraft,
                onValueChange = { if (it.length <= 120) quoteDraft = it },
                label = { Text("新增一句（最多 120 字）") },
                modifier = Modifier.weight(1f),
            )
            OutlinedButton(onClick = {
                val text = quoteDraft.trim()
                if (text.isEmpty()) {
                    message = "先写一句要加进每日一言的话"
                } else {
                    onAddQuote(text)
                    quoteDraft = ""
                    message = "已加入自定义每日一言（主页点「换一句」后会出现）"
                }
            }) { Text("添加") }
        }
        if (customQuotes.isEmpty()) {
            Text(
                "还没有自定义条目；加入后会和内置的 ${com.wdsdgjx1.ds.core.data.repo.LocalQuotes.list.size} 条一起参与每日一言与「换一句」。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            Text("已添加 ${customQuotes.size} 条（仅存本机）", style = MaterialTheme.typography.bodySmall)
            customQuotes.forEach { item ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(item.text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    OutlinedButton(onClick = {
                        onRemoveQuote(item.id)
                        message = "已删除这条自定义每日一言"
                    }) { Text("删除") }
                }
            }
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
            "提示：推荐卡片的拖动排序与排序锁定在主页「★ 推荐」右侧切换；深色模式在设置页切换。",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    // 操作反馈固定浮在底部，不跟随滚动（改动多在页面下半部，置顶部会看不到）
    message?.let { msg ->
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp).fillMaxWidth().clickable { message = null },
        ) {
            Text(
                text = msg,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.padding(12.dp),
            )
        }
    }
    }
}

/** 自定义主色的色块胶囊。 */
@Composable
private fun SwatchChip(hex: String, name: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(
                if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .size(16.dp)
                .clip(RoundedCornerShape(50))
                .background(HexColors.parse(hex) ?: Color.Gray),
        )
        Text(name, style = MaterialTheme.typography.labelMedium)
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
