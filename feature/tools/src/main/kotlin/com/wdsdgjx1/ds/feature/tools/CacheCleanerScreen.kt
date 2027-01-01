package com.wdsdgjx1.ds.feature.tools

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import com.wdsdgjx1.ds.core.designsystem.tactileClick
import androidx.compose.ui.semantics.Role

/** 应用缓存数据清理：异步统计大小，按勾选清理，不碰用户数据/游戏存档。 */
@Composable
fun CacheCleanerScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var categories by remember { mutableStateOf<List<CacheCategory>>(emptyList()) }
    var selected by remember { mutableStateOf(setOf(CacheCleaner.ID_CRASH, CacheCleaner.ID_IMAGE, CacheCleaner.ID_WEB_CACHE, CacheCleaner.ID_DOWNLOADS)) }
    var loading by remember { mutableStateOf(true) }
    var clearing by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }

    suspend fun refresh() {
        loading = true
        categories = CacheCleaner.computeSizes(context)
        loading = false
    }

    LaunchedEffect(Unit) {
        categories = CacheCleaner.computeSizes(context)
        loading = false
    }

    val selectedBytes = categories.filter { it.id in selected }.sumOf { it.sizeBytes }

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .semantics { contentDescription = "返回" }
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                    .tactileClick(role = Role.Button, onClick = onBack),
                contentAlignment = Alignment.Center,
            ) { Text("←", fontSize = 20.sp, fontWeight = FontWeight.Bold) }
            Text("应用缓存数据清理", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 10.dp))
        }

        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 1.dp,
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        ) {
            Column(modifier = Modifier.padding(vertical = 6.dp)) {
                categories.forEach { cat ->
                    val checked = cat.id in selected
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = !clearing) {
                                selected = if (checked) selected - cat.id else selected + cat.id
                            }
                            .padding(horizontal = 10.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(checked = checked, onCheckedChange = { c ->
                            if (!clearing) selected = if (c) selected + cat.id else selected - cat.id
                        })
                        Column(modifier = Modifier.weight(1f)) {
                            Text(cat.label, fontWeight = FontWeight.SemiBold)
                            Text(cat.detail, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(
                            text = if (loading) "…" else CacheCleaner.formatBytes(cat.sizeBytes),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }

        Text(
            text = "不会清理：系统 Download 用户文件、Room 数据库、DataStore 配置、最高分、Token 统计、自定义背景、游戏存档。若“网页存储数据”包含小游戏存档（含 ds_game_save 标记）会自动保留。",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(vertical = 10.dp),
        )
        message?.let {
            Text(it, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
            horizontalArrangement = Arrangement.End,
        ) {
            Button(
                onClick = {
                    if (clearing) return@Button
                    clearing = true
                    val ids = selected
                    scope.launch {
                        val freed = CacheCleaner.clear(context, ids)
                        refresh()
                        clearing = false
                        message = "已清理 ${CacheCleaner.formatBytes(freed)}（已刷新大小）"
                    }
                },
                enabled = !clearing && !loading && selected.isNotEmpty(),
            ) {
                Text(if (clearing) "清理中…" else "确定清理 (${CacheCleaner.formatBytes(selectedBytes)})")
            }
        }
    }
}
