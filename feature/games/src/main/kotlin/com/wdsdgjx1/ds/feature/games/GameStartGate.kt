package com.wdsdgjx1.ds.feature.games

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wdsdgjx1.ds.core.designsystem.tactileClick

/**
 * 小游戏开始门：进入游戏后先选难度/模式，或打开上次存档，才正式开始。
 * 选择与按钮均带触觉反馈与按压回弹。
 */
@Composable
fun GameStartGate(
    title: String,
    subtitle: String,
    optionLabel: String,
    options: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    saveSummary: String?,
    onContinue: () -> Unit,
    onStartNew: () -> Unit,
    onBack: () -> Unit,
    slots: List<GameSlot> = emptyList(),
    canSaveSlot: Boolean = false,
    onSaveSlot: () -> Unit = {},
    onLoadSlot: (Long) -> Unit = {},
    onDeleteSlot: (Long) -> Unit = {},
) {
    Column(modifier = Modifier.fillMaxSize()) {
        GameTopBar(title = title, onBack = onBack)
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(title, fontSize = 28.sp, fontWeight = FontWeight.Bold)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        optionLabel,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    options.forEachIndexed { index, label ->
                        val active = index == selected
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                                    else MaterialTheme.colorScheme.surface.copy(alpha = 0.6f),
                                )
                                .tactileClick(role = Role.RadioButton) { onSelect(index) }
                                .padding(horizontal = 14.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = if (active) "●" else "○",
                                color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 15.sp,
                            )
                            Text(
                                text = label,
                                modifier = Modifier.padding(start = 10.dp),
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                                color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }

            if (saveSummary != null) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("上次存档", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            saveSummary,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        FilledTonalButton(onClick = onContinue, modifier = Modifier.fillMaxWidth()) {
                            Text("继续上次存档")
                        }
                    }
                }
            }

            Button(onClick = onStartNew, modifier = Modifier.fillMaxWidth().height(52.dp)) {
                Text("开始新游戏", fontWeight = FontWeight.Bold)
            }

            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("本地存档位（可多个·不随缓存清理删除）", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    if (slots.isEmpty()) {
                        Text(
                            "暂无手动存档。先开始一局，再回到这里点“保存当前进度到存档位”。",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        slots.forEach { slot ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(slot.summary, style = MaterialTheme.typography.bodyMedium)
                                    Text(
                                        formatSlotTime(slot.savedAt),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Text(
                                    "读取",
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .tactileClick(role = Role.Button) { onLoadSlot(slot.id) }
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                )
                                Text(
                                    "删除",
                                    color = MaterialTheme.colorScheme.error,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .tactileClick(role = Role.Button) { onDeleteSlot(slot.id) }
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                )
                            }
                        }
                    }
                    FilledTonalButton(
                        onClick = onSaveSlot,
                        enabled = canSaveSlot,
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("保存当前进度到存档位") }
                }
            }
            Text(
                "游戏进行中每次操作都会自动存档，退出后可从这里继续。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(8.dp))
        }
    }
}
