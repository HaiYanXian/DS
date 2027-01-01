package com.wdsdgjx1.ds.feature.games

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wdsdgjx1.ds.core.data.db.GameDao
import com.wdsdgjx1.ds.core.data.db.GameSaveEntity
import com.wdsdgjx1.ds.feature.games.domain.Minesweeper
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.random.Random

private const val MINES_TYPE = "mines"
private data class MinesLevel(val label: String, val w: Int, val h: Int, val mines: Int)
private val MINES_LEVELS = listOf(
    MinesLevel("初级 · 9×9 / 10 雷", 9, 9, 10),
    MinesLevel("中级 · 12×12 / 24 雷", 12, 12, 24),
    MinesLevel("高级 · 16×16 / 50 雷", 16, 16, 50),
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MinesScreen(dao: GameDao, onBack: () -> Unit) {
    val scope = rememberCoroutineScope()
    var level by remember { mutableIntStateOf(0) }
    var game by remember { mutableStateOf<Minesweeper?>(null) }
    var tick by remember { mutableIntStateOf(0) }
    var elapsedSec by remember { mutableIntStateOf(0) }
    var started by remember { mutableStateOf(false) }
    var savedState by remember { mutableStateOf<String?>(null) }
    var savedInfo by remember { mutableStateOf<String?>(null) }
    var savedElapsed by remember { mutableIntStateOf(0) }

    fun describe(g: Minesweeper, elapsed: Int): String =
        "${g.width}×${g.height} · ${g.mineCount} 雷 · 已用时 ${elapsed}s"

    // force=false 时节流到 3s 一次（计时循环用）；开局/操作/退出用 force=true
    fun persist(g: Minesweeper, elapsed: Int, force: Boolean = false) {
        if (g.state != Minesweeper.State.PLAYING) {
            GameSaveWriter.clear(dao, MINES_TYPE)
            return
        }
        GameSaveWriter.save(
            dao = dao,
            save = GameSaveEntity(gameType = MINES_TYPE, board = g.exportState(), progress = elapsed, savedAt = System.currentTimeMillis()),
            throttle = !force,
        )
    }

    LaunchedEffect(Unit) {
        val s = dao.save(MINES_TYPE)
        savedState = s?.board
        savedElapsed = s?.progress ?: 0
        val g = s?.board?.let { Minesweeper.restore(it) }
        savedInfo = if (g != null && g.state == Minesweeper.State.PLAYING) describe(g, savedElapsed) else null
        if (savedInfo == null) savedState = null
    }

    fun restoreFrom(state: String, elapsed: Int): Boolean {
        val g = Minesweeper.restore(state) ?: return false
        game = g
        elapsedSec = elapsed
        started = true
        tick++
        return true
    }

    val slotStore = rememberGameSlots(dao, MINES_TYPE)

    if (!started) {
        GameStartGate(
            title = "扫雷",
            subtitle = "选好难度开始排雷，或打开上次存档接着挖。首点不炸、递归展开。",
            optionLabel = "选择难度",
            options = MINES_LEVELS.map { it.label },
            selected = level,
            onSelect = { level = it },
            saveSummary = savedInfo,
            onContinue = { savedState?.let { restoreFrom(it, savedElapsed) } },
            onStartNew = {
                val cfg = MINES_LEVELS[level]
                val g = Minesweeper(cfg.w, cfg.h, cfg.mines, Random.Default)
                game = g
                elapsedSec = 0
                started = true
                tick++
                persist(g, 0, force = true)
            },
            onBack = onBack,
            slots = slotStore.slots,
            canSaveSlot = savedState != null,
            onSaveSlot = {
                val state = savedState
                if (state != null) {
                    scope.launch {
                        dao.addSlot(MINES_TYPE, state, savedElapsed, "扫雷 · ${savedInfo ?: "已保存进度"}")
                        slotStore.reload()
                    }
                }
            },
            onLoadSlot = { id ->
                scope.launch {
                    val e = dao.slotEntity(id)
                    if (e != null) {
                        savedState = e.board
                        savedElapsed = e.progress
                        if (restoreFrom(e.board, e.progress)) savedInfo = game?.let { describe(it, e.progress) }
                    }
                    slotStore.reload()
                }
            },
            onDeleteSlot = { id -> scope.launch { dao.deleteArchive(id); slotStore.reload() } },
        )
        return
    }

    val g = game ?: return

    LaunchedEffect(g, started) {
        while (isActive && started && g.state == Minesweeper.State.PLAYING) {
            delay(1000)
            elapsedSec += 1
            tick++
            persist(g, elapsedSec)
        }
    }

    fun refresh() { tick++ }

    Column(modifier = Modifier.fillMaxSize()) {
        GameTopBar(title = "扫雷", onBack = onBack)
        tick
        Text(
            text = "用时 ${elapsedSec}s · 剩余雷 ${g.mineCount - (0 until g.height).sumOf { y -> (0 until g.width).count { x -> g.isFlagged(x, y) } }} · ${when (g.state) {
                Minesweeper.State.PLAYING -> "进行中（已自动存档）"
                Minesweeper.State.WON -> "胜利！"
                Minesweeper.State.LOST -> "踩雷了"
            }}",
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
        )
        Text(
            "短按翻开 · 长按标记（首点不炸、递归展开）",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 14.dp),
        )

        Box(
            modifier = Modifier.fillMaxWidth().weight(1f).padding(10.dp),
            contentAlignment = Alignment.Center,
        ) {
            BoxWithConstraints(contentAlignment = Alignment.Center) {
                val gap = 2.dp
                val cell = minOf(
                    (maxWidth - gap * (g.width - 1)) / g.width,
                    (maxHeight - gap * (g.height - 1)) / g.height,
                )
                Column(verticalArrangement = Arrangement.spacedBy(gap)) {
                    for (y in 0 until g.height) {
                        Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                            for (x in 0 until g.width) {
                                val revealed = g.isRevealed(x, y)
                                val flagged = g.isFlagged(x, y)
                                val text = when {
                                    flagged -> "⚑"
                                    !revealed -> ""
                                    g.isMine(x, y) -> "✱"
                                    else -> g.neighborMines(x, y).let { if (it == 0) "" else it.toString() }
                                }
                                val bg = when {
                                    flagged -> Color(0xFFFFE066)
                                    !revealed -> MaterialTheme.colorScheme.surfaceVariant
                                    g.isMine(x, y) -> Color(0xFFFF8787)
                                    else -> MaterialTheme.colorScheme.surface
                                }
                                val numColor = when (text) {
                                    "1" -> Color(0xFF1C7ED6)
                                    "2" -> Color(0xFF2B8A3E)
                                    "3" -> Color(0xFFE03131)
                                    else -> MaterialTheme.colorScheme.onSurface
                                }
                                Box(
                                    modifier = Modifier
                                        .size(cell)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(bg)
                                        .border(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f), RoundedCornerShape(6.dp))
                                        .combinedClickable(
                                            onClick = {
                                                g.reveal(x, y)
                                                refresh()
                                                persist(g, elapsedSec, force = true)
                                            },
                                            onLongClick = {
                                                g.toggleFlag(x, y)
                                                refresh()
                                                persist(g, elapsedSec, force = true)
                                            },
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(text, fontSize = (cell.value * 0.45f).sp, fontWeight = FontWeight.Bold, color = numColor)
                                }
                            }
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Button(onClick = {
                persist(g, elapsedSec, force = true)
                savedState = if (g.state == Minesweeper.State.PLAYING) g.exportState() else null
                savedInfo = if (g.state == Minesweeper.State.PLAYING) describe(g, elapsedSec) else null
                savedElapsed = elapsedSec
                started = false
            }, modifier = Modifier.weight(1f)) { Text("新局/存档") }
        }
    }
}
