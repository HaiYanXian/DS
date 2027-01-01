package com.wdsdgjx1.ds.feature.games

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wdsdgjx1.ds.core.data.db.GameDao
import com.wdsdgjx1.ds.core.data.db.GameSaveEntity
import com.wdsdgjx1.ds.feature.games.domain.Xiangqi
import kotlinx.coroutines.launch

private const val XIANGQI_TYPE = "xiangqi"
private val BOARD_WOOD = Color(0xFFF0D9B5)
private val BOARD_LINE = Color(0xFF8B6B45)
private val RED_COLOR = Color(0xFFC92A2A)
private val BLACK_COLOR = Color(0xFF212529)

@Composable
fun XiangqiScreen(dao: GameDao, onBack: () -> Unit) {
    val scope = rememberCoroutineScope()
    var game by remember { mutableStateOf<Xiangqi?>(null) }
    var vsAi by remember { mutableStateOf(true) }
    var level by remember { mutableIntStateOf(2) }
    var tick by remember { mutableIntStateOf(0) }
    var selected by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var aiThinking by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var started by remember { mutableStateOf(false) }
    var difficulty by remember { mutableIntStateOf(1) } // 0/1/2 = 人机入门/中等/大师，3 = 双人
    var savedState by remember { mutableStateOf<String?>(null) }
    var savedInfo by remember { mutableStateOf<String?>(null) }
    var savedProgress by remember { mutableIntStateOf(0) }

    fun levelName(l: Int): String = when (l) { 1 -> "入门"; 2 -> "中等"; 3 -> "大师"; else -> "中等" }

    fun describe(g: Xiangqi): String =
        "轮到${if (g.turn == Xiangqi.RED) "红方" else "黑方"} · ${if (vsAi) "人机（${levelName(level)}）" else "双人"}"

    LaunchedEffect(Unit) {
        val s = dao.save(XIANGQI_TYPE)
        savedState = s?.board
        val g = s?.board?.let { Xiangqi.restore(it) }
        if (g != null) {
            val p = s?.progress ?: 0
            savedProgress = p
            vsAi = p / 10 == 1
            level = (p % 10).takeIf { it in 1..3 } ?: level
            difficulty = if (!vsAi) 3 else level - 1
            savedInfo = describe(g)
        }
    }

    fun persist(g: Xiangqi) {
        val prog = (if (vsAi) 1 else 0) * 10 + level
        if (g.winner != 0) {
            GameSaveWriter.clear(dao, XIANGQI_TYPE)
        } else {
            GameSaveWriter.save(
                dao = dao,
                save = GameSaveEntity(gameType = XIANGQI_TYPE, board = g.exportState(), progress = prog, savedAt = System.currentTimeMillis()),
                throttle = false,
            )
        }
    }

    fun reset() {
        val g = Xiangqi()
        game = g
        selected = null
        message = null
        persist(g)
        tick++
    }

    fun backToGate() {
        val g = game
        savedState = g?.exportState()
        savedInfo = g?.takeIf { it.winner == 0 }?.let { describe(it) }
        started = false
    }

    fun restoreFrom(state: String, progress: Int): Boolean {
        val g = Xiangqi.restore(state) ?: return false
        vsAi = progress / 10 == 1
        level = (progress % 10).takeIf { it in 1..3 } ?: level
        difficulty = if (!vsAi) 3 else level - 1
        game = g
        selected = null
        message = null
        tick++
        started = true
        return true
    }

    val slotStore = rememberGameSlots(dao, XIANGQI_TYPE)

    if (!started) {
        GameStartGate(
            title = "中国象棋",
            subtitle = "选好模式和难度再开始，或打开上次存档接着下。",
            optionLabel = "选择模式 / 难度",
            options = listOf("人机 · 入门", "人机 · 中等", "人机 · 大师", "双人同屏"),
            selected = difficulty,
            onSelect = { difficulty = it },
            saveSummary = savedInfo,
            onContinue = { savedState?.let { restoreFrom(it, savedProgress) } },
            onStartNew = {
                vsAi = difficulty != 3
                level = if (difficulty == 3) 2 else difficulty + 1
                reset()
                started = true
            },
            onBack = onBack,
            slots = slotStore.slots,
            canSaveSlot = savedState != null,
            onSaveSlot = {
                val state = savedState
                if (state != null) {
                    scope.launch {
                        dao.addSlot(XIANGQI_TYPE, state, savedProgress, "象棋 · ${savedInfo ?: "已保存进度"}")
                        slotStore.reload()
                    }
                }
            },
            onLoadSlot = { id ->
                scope.launch {
                    val e = dao.slotEntity(id)
                    if (e != null) {
                        savedState = e.board
                        savedProgress = e.progress
                        if (restoreFrom(e.board, e.progress)) savedInfo = game?.let { describe(it) }
                    }
                    slotStore.reload()
                }
            },
            onDeleteSlot = { id -> scope.launch { dao.deleteArchive(id); slotStore.reload() } },
        )
        return
    }

    // AI 回合：在 Dispatchers.Default 计算，不阻塞主线程，并带时间上限
    LaunchedEffect(tick, vsAi, level, game?.winner, game?.turn) {
        val g = game ?: return@LaunchedEffect
        if (vsAi && g.winner == 0 && g.turn == Xiangqi.BLACK) {
            aiThinking = true
            val mv = try {
                g.aiMove(level)
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                null
            }
            if (mv != null && g.winner == 0 && g.turn == Xiangqi.BLACK) {
                g.makeMove(mv.fromX, mv.fromY, mv.toX, mv.toY)
                persist(g)
            }
            aiThinking = false
            tick++
        }
    }

    fun onCell(x: Int, y: Int) {
        val g = game ?: return
        if (g.winner != 0 || aiThinking) return
        if (vsAi && g.turn == Xiangqi.BLACK) return
        val sel = selected
        if (sel == null) {
            val p = g.pieceAt(x, y)
            if (p != 0 && Xiangqi.sideOf(p) == g.turn) {
                selected = x to y
                message = null
            }
        } else {
            if (sel.first == x && sel.second == y) {
                selected = null
                return
            }
            val p = g.pieceAt(x, y)
            if (p != 0 && Xiangqi.sideOf(p) == g.turn) {
                selected = x to y
                return
            }
            if (g.makeMove(sel.first, sel.second, x, y)) {
                selected = null
                message = null
                persist(g)
                tick++
            } else {
                message = "该位置不能走"
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        GameTopBar(title = "中国象棋", onBack = onBack)
        val g = game
        if (g == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("加载中…") }
            return@Column
        }
        tick

        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "模式：${if (vsAi) "人机 · ${levelName(level)}" else "双人同屏"}（已自动存档）",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        val status = when {
            g.winner == Xiangqi.RED -> "红方胜！"
            g.winner == Xiangqi.BLACK -> "黑方胜！"
            aiThinking -> "AI 思考中…"
            else -> "轮到：${if (g.turn == Xiangqi.RED) "红方" else "黑方"}" + (message?.let { "（$it）" } ?: "")
        }
        Text(
            text = status,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
        )

        val legalTargets = if (selected != null) {
            g.legalMoves().filter { it.fromX == selected!!.first && it.fromY == selected!!.second }.map { it.toX to it.toY }.toSet()
        } else emptySet()

        // 棋盘按可用高度收缩，底部「悔棋 / 重新开始」始终可见
        Box(
            modifier = Modifier.fillMaxWidth().weight(1f).padding(horizontal = 10.dp),
            contentAlignment = Alignment.Center,
        ) {
        BoxWithConstraints {
            val cell = minOf(maxWidth / 9, maxHeight / 10)
            Column(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(BOARD_WOOD)
                    .padding(2.dp),
            ) {
                for (y in 0 until 10) {
                    Row {
                        for (x in 0 until 9) {
                            val p = g.pieceAt(x, y)
                            val isSelected = selected == (x to y)
                            val isTarget = (x to y) in legalTargets
                            Box(
                                modifier = Modifier
                                    .size(cell)
                                    .border(0.5.dp, BOARD_LINE.copy(alpha = 0.35f))
                                    .background(
                                        when {
                                            isSelected -> Color(0xFFFFE066)
                                            isTarget -> Color(0xFFB2F2BB)
                                            else -> Color.Transparent
                                        },
                                    )
                                    .clickable { onCell(x, y) },
                                contentAlignment = Alignment.Center,
                            ) {
                                if (p != 0) {
                                    val side = Xiangqi.sideOf(p)
                                    val glyph = pieceGlyph(side, Xiangqi.typeOf(p))
                                    val color = if (side == Xiangqi.RED) RED_COLOR else BLACK_COLOR
                                    Box(
                                        modifier = Modifier
                                            .size(cell * 0.84f)
                                            .clip(CircleShape)
                                            .background(Color(0xFFFFF8E7))
                                            .border(1.5.dp, color.copy(alpha = 0.8f), CircleShape),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(glyph, color = color, fontSize = (cell.value * 0.5f).sp, fontWeight = FontWeight.Bold)
                                    }
                                } else if (isTarget) {
                                    Box(Modifier.size(cell * 0.22f).clip(CircleShape).background(Color(0xFF2F9E44)))
                                }
                            }
                        }
                    }
                }
            }
        }
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedButton(
                onClick = {
                    if (g.canUndo()) {
                        g.undo()
                        if (vsAi && g.turn == Xiangqi.BLACK && g.canUndo()) g.undo()
                        selected = null
                        message = null
                        persist(g)
                        tick++
                    }
                },
                enabled = g.canUndo() && !aiThinking,
                modifier = Modifier.weight(1f),
            ) { Text("悔棋") }
            Button(onClick = { if (game?.winner == 0) persist(game!!); backToGate() }, enabled = !aiThinking, modifier = Modifier.weight(1f)) { Text("新游戏/存档") }
        }
    }

    val cur = game
    if (cur != null && cur.winner != 0) {
        AlertDialog(
            onDismissRequest = { },
            title = { Text(if (cur.winner == Xiangqi.RED) "红方获胜" else "黑方获胜") },
            text = { Text("吃将或困毙获胜（简化棋规）。") },
            confirmButton = { TextButton(onClick = { reset() }) { Text("再来一局") } },
            dismissButton = { TextButton(onClick = onBack) { Text("返回") } },
        )
    }
}

private fun pieceGlyph(side: Int, type: Int): String = if (side == Xiangqi.RED) {
    when (type) {
        Xiangqi.KING -> "帅"
        Xiangqi.ADVISOR -> "仕"
        Xiangqi.ELEPHANT -> "相"
        Xiangqi.HORSE -> "马"
        Xiangqi.ROOK -> "车"
        Xiangqi.CANNON -> "炮"
        else -> "兵"
    }
} else {
    when (type) {
        Xiangqi.KING -> "将"
        Xiangqi.ADVISOR -> "士"
        Xiangqi.ELEPHANT -> "象"
        Xiangqi.HORSE -> "马"
        Xiangqi.ROOK -> "车"
        Xiangqi.CANNON -> "炮"
        else -> "卒"
    }
}
