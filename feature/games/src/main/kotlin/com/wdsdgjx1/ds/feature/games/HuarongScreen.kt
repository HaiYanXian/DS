package com.wdsdgjx1.ds.feature.games

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wdsdgjx1.ds.core.data.db.GameDao
import com.wdsdgjx1.ds.core.data.db.GameHighscoreEntity
import com.wdsdgjx1.ds.core.data.db.GameSaveEntity
import com.wdsdgjx1.ds.core.designsystem.tactileClick
import com.wdsdgjx1.ds.feature.games.domain.HuarongPuzzle
import kotlinx.coroutines.launch
import kotlin.random.Random

private const val HUARONG_TYPE = "huarong"

/** 华容道滑块（3×3 / 4×4，从目标态逆推生成保证可解）。 */
@Composable
fun HuarongScreen(dao: GameDao, onBack: () -> Unit) {
    val scope = rememberCoroutineScope()
    var size by remember { mutableIntStateOf(3) }
    var seed by remember { mutableIntStateOf(1) }
    var puzzle by remember { mutableStateOf<HuarongPuzzle?>(null) }
    var tick by remember { mutableIntStateOf(0) }
    var best by remember { mutableStateOf<Int?>(null) }
    var showWin by remember { mutableStateOf(false) }
    var started by remember { mutableStateOf(false) }
    var difficulty by remember { mutableIntStateOf(0) }
    var savedState by remember { mutableStateOf<String?>(null) }
    var savedInfo by remember { mutableStateOf<String?>(null) }

    fun describe(pz: HuarongPuzzle): String = "${pz.size}×${pz.size} · 已走 ${pz.moves} 步"

    LaunchedEffect(Unit) {
        val s = dao.save(HUARONG_TYPE)
        savedState = s?.board
        savedInfo = s?.board?.let { HuarongPuzzle.restore(it) }?.let { describe(it) }
    }

    suspend fun loadBest(sz: Int) {
        best = dao.highscore("huarong_$sz")?.highScore?.takeIf { it > 0 }
    }

    fun persist(pz: HuarongPuzzle, solved: Boolean = false) {
        val sz = pz.size
        val mv = pz.moves
        if (!solved) {
            GameSaveWriter.save(
                dao = dao,
                save = GameSaveEntity(gameType = HUARONG_TYPE, board = pz.exportState(), progress = sz, savedAt = System.currentTimeMillis()),
                throttle = false,
            )
            return
        }
        GameSaveWriter.clear(dao, HUARONG_TYPE)
        scope.launch {
            val prev = dao.highscore("huarong_$sz")?.highScore?.takeIf { it > 0 }
            if (prev == null || mv < prev) {
                GameSaveWriter.save(dao, save = null, highscore = GameHighscoreEntity("huarong_$sz", mv, System.currentTimeMillis()))
            }
        }
    }

    fun restoreFrom(state: String): Boolean {
        val pz = HuarongPuzzle.restore(state) ?: return false
        puzzle = pz
        size = pz.size
        showWin = false
        tick++
        started = true
        scope.launch { loadBest(pz.size) }
        return true
    }

    val slotStore = rememberGameSlots(dao, HUARONG_TYPE)

    if (!started) {
        GameStartGate(
            title = "华容道",
            subtitle = "目标：把数字按 1→n²-1 顺序排好（右下角留空）。局面由目标态逆推打乱，保证可解。",
            optionLabel = "选择难度",
            options = listOf("3×3（入门）", "4×4（挑战）"),
            selected = difficulty,
            onSelect = { difficulty = it },
            saveSummary = savedInfo,
            onContinue = { savedState?.let { restoreFrom(it) } },
            onStartNew = {
                size = if (difficulty == 1) 4 else 3
                seed = 1
                val pz = HuarongPuzzle(size, Random(seed.toLong() * 7919 + size))
                puzzle = pz
                showWin = false
                tick++
                started = true
                persist(pz)
                scope.launch { loadBest(size) }
            },
            onBack = onBack,
            slots = slotStore.slots,
            canSaveSlot = savedState != null,
            onSaveSlot = {
                val state = savedState
                val pz = puzzle
                if (state != null) {
                    scope.launch {
                        dao.addSlot(HUARONG_TYPE, state, pz?.size ?: size, "华容道 · ${savedInfo ?: "已保存进度"}")
                        slotStore.reload()
                    }
                }
            },
            onLoadSlot = { id ->
                scope.launch {
                    val e = dao.slotEntity(id)
                    if (e != null) {
                        savedState = e.board
                        if (restoreFrom(e.board)) savedInfo = puzzle?.let { describe(it) }
                    }
                    slotStore.reload()
                }
            },
            onDeleteSlot = { id -> scope.launch { dao.deleteArchive(id); slotStore.reload() } },
        )
        return
    }

    Column(modifier = Modifier.fillMaxSize()) {
        GameTopBar(title = "华容道", onBack = onBack)
        val p = puzzle
        if (p == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("加载中…") }
            return@Column
        }
        tick

        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text("${size}×${size} · 步数：${p.moves}", fontWeight = FontWeight.Bold)
            Text("最佳：${best?.let { "$it 步" } ?: "—"}")
        }
        Text(
            "目标：把数字按 1→${size * size - 1} 顺序排好（右下角留空）。局面由目标态逆推打乱，保证可解。",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
        )

        BoxWithConstraints(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            contentAlignment = Alignment.Center,
        ) {
            val boardSide = maxWidth.coerceAtMost(maxHeight) // 受宽度限制为主
            val cell = (boardSide - 6.dp * (size - 1)) / size
            Column(
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                    .padding(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                for (r in 0 until size) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        for (c in 0 until size) {
                            val idx = r * size + c
                            val v = p.tiles[idx]
                            if (v == 0) {
                                Box(
                                    modifier = Modifier
                                        .size(cell)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)),
                                )
                            } else {
                                val hue = (v * 53) % 360
                                val bg = Color.hsl(hue.toFloat(), 0.45f, 0.78f)
                                Box(
                                    modifier = Modifier
                                        .size(cell)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(bg)
                                        .tactileClick(role = Role.Button) {
                                            if (p.moveAt(idx)) {
                                                tick++
                                                if (p.isSolved()) {
                                                    val m = p.moves
                                                    val prev = best
                                                    if (prev == null || m < prev) best = m
                                                    showWin = true
                                                    persist(p, solved = true)
                                                } else {
                                                    persist(p)
                                                }
                                            }
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(v.toString(), fontSize = (cell.value * 0.42f).sp, fontWeight = FontWeight.Bold, color = Color(0xFF212529))
                                }
                            }
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Button(onClick = {
                val pz = puzzle
                if (pz != null && !pz.isSolved()) persist(pz)
                savedState = pz?.takeIf { !it.isSolved() }?.exportState()
                savedInfo = pz?.takeIf { !it.isSolved() }?.let { describe(it) }
                started = false
            }, modifier = Modifier.weight(1f)) { Text("新局/存档") }
        }
    }

    if (showWin) {
        AlertDialog(
            onDismissRequest = { showWin = false },
            title = { Text("完成！") },
            text = { Text("共用 ${puzzle?.moves ?: 0} 步，最佳：${best?.let { "$it 步" } ?: "—"}") },
            confirmButton = { TextButton(onClick = {
                seed += 1
                val pz = HuarongPuzzle(size, Random(seed.toLong() * 7919 + size))
                puzzle = pz
                showWin = false
                tick++
                persist(pz)
            }) { Text("再来一局") } },
            dismissButton = { TextButton(onClick = { showWin = false }) { Text("关闭") } },
        )
    }
}
