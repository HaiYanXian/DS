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
import androidx.compose.foundation.border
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
import com.wdsdgjx1.ds.core.designsystem.ColorPalette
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
    randomPhotos: List<String>,
    customPrimary: String,
    customQuotes: List<CustomQuoteItem>,
    onSelectPreset: (String) -> Unit,
    onSubtitleChange: (String) -> Unit,
    onBackgroundColorChange: (String) -> Unit,
    onBackgroundImageChange: (String) -> Unit,
    onRandomAlbumChange: (Boolean) -> Unit,
    onRandomPhotosChange: (List<String>) -> Unit,
    onCustomPrimaryChange: (String) -> Unit,
    onAddQuote: (String) -> Unit,
    onRemoveQuote: (Long) -> Unit,
    onBack: () -> Unit = {},
) {
    val context = LocalContext.current
    var message by remember { mutableStateOf<String?>(null) }
    var altIcon by remember { mutableStateOf(readAltIconEnabled(context)) }
    var quoteDraft by remember { mutableStateOf("") }
    var showPrimaryPalette by remember { mutableStateOf(false) }
    var showBgPalette by remember { mutableStateOf(false) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            onBackgroundImageChange(uri.toString())
        }
    }

    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(AlbumBackground.MAX_CUSTOM_PHOTOS),
    ) { uris ->
        if (uris.isNotEmpty()) {
            uris.forEach { uri ->
                runCatching {
                    context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
            }
            onRandomPhotosChange(uris.map { it.toString() })
            message = "已选 ${uris.size} 张自定义随机照片"
        }
    }

    val storagePermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        onRandomAlbumChange(granted)
        message = if (granted) "已授予图片权限，随机照片已开启" else "未授予图片权限，随机照片保持关闭（不影响 Photo Picker 选图）"
    }

    fun hasImagePermission(): Boolean = imagePermissionGranted(context)

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // 这页没有底部导航（从主页、设置都能进），留一个看得见的返回，不用非得靠系统手势
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(onClick = onBack) { Text("← 返回") }
                Text("自定义", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            }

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

            // 自定义主色：从色盘点选，不用输入颜色代码
            Text("自定义主色", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(onClick = { showPrimaryPalette = !showPrimaryPalette }) {
                    Text(if (showPrimaryPalette) "收起色盘" else "打开色盘选主色")
                }
                if (customPrimary.isNotBlank()) {
                    Text(
                        text = "当前：$customPrimary",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
            if (showPrimaryPalette) {
                PaletteGrid(selectedHex = customPrimary) { hex ->
                    onCustomPrimaryChange(hex)
                    message = "主色已改为 $hex（次色与背景仍用当前预设）"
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
                OutlinedButton(onClick = { showBgPalette = !showBgPalette }) {
                    Text(if (showBgPalette) "收起色盘" else "打开色盘选背景色")
                }
                if (backgroundColor.isNotBlank()) {
                    Text(
                        text = "当前：$backgroundColor",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
            if (showBgPalette) {
                PaletteGrid(selectedHex = backgroundColor) { hex ->
                    onBackgroundColorChange(hex)
                    message = "背景纯色已设为 $hex"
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

            // 随机照片：默认关闭；可自己指定参与随机的照片
            Text("随机照片（默认关闭）", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Switch(
                    checked = randomAlbumEnabled,
                    onCheckedChange = { want ->
                        if (!want) {
                            onRandomAlbumChange(false)
                        } else if (randomPhotos.isNotEmpty()) {
                            onRandomAlbumChange(true)
                            message = "随机照片已开启（只从你选的 ${randomPhotos.size} 张里抽）"
                        } else if (hasImagePermission()) {
                            onRandomAlbumChange(true)
                            message = "随机照片已开启（从相册最近 ${AlbumBackground.MAX_CANDIDATES} 张里抽）"
                        } else {
                            val perm = if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_IMAGES else Manifest.permission.READ_EXTERNAL_STORAGE
                            storagePermission.launch(perm)
                        }
                    },
                )
                Text(
                    "开启后在主页随机展示一张照片作背景（默认关闭）；关闭时用上面的背景图 / 纯色 / 主题背景",
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(start = 8.dp),
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(onClick = {
                    photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }) { Text(if (randomPhotos.isEmpty()) "选择自定义随机照片" else "重选自定义随机照片（已选 ${randomPhotos.size} 张）") }
                if (randomPhotos.isNotEmpty()) {
                    OutlinedButton(onClick = {
                        onRandomPhotosChange(emptyList())
                        message = "已清除自定义随机照片，改为从相册随机"
                    }) { Text("清除已选") }
                }
            }
            Text(
                if (randomPhotos.isNotEmpty()) {
                    "随机时只从这 ${randomPhotos.size} 张里抽（Photo Picker 授权，不需要图片权限）；每次回到应用重新抽一张。"
                } else {
                    "未指定照片时从相册最近 ${AlbumBackground.MAX_CANDIDATES} 张里随机抽（需图片权限）；抽不到自动回退。"
                },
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
                    message = "已切换到默认图标（桌面可能需要几秒刷新）"
                }, label = { Text("默认图标") })
                FilterChip(selected = altIcon, onClick = {
                    setLauncherAlias(context, alt = true)
                    altIcon = true
                    message = "已切换到备选图标「DS 工具」（桌面可能需要几秒刷新）"
                }, label = { Text("备选图标") })
            }

            Text(
                "提示：推荐卡片的拖动排序与排序锁定在主页「★ 推荐」右侧切换；深色模式与悬浮窗功能的开关在设置页。",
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

/** 色盘（8×8）：自定义主色与自定义背景色都从这里点选。 */
@Composable
private fun PaletteGrid(selectedHex: String, onPick: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ColorPalette.colors.chunked(ColorPalette.COLUMNS).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { hex ->
                    val selected = selectedHex.equals(hex, ignoreCase = true)
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(50))
                            .background(HexColors.parse(hex) ?: Color.Gray)
                            .border(
                                width = if (selected) 3.dp else 1.dp,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                shape = RoundedCornerShape(50),
                            )
                            .clickable { onPick(hex) },
                    )
                }
            }
        }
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
