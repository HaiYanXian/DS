package com.wdsdgjx1.ds.feature.games

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.wdsdgjx1.ds.core.data.db.GameDao
import com.wdsdgjx1.ds.core.data.db.GameSaveEntity
import com.wdsdgjx1.ds.core.designsystem.tactileClick
import com.wdsdgjx1.ds.feature.games.domain.Gomoku
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

private const val GOMOKU_TYPE = "gomoku"

@Composable
fun GomokuScreen(dao: GameDao, onBack: () -> Unit) {
    val scope = rememberCoroutineScope()
    var game by remember { mutableStateOf<Gomoku?>(null) }
    var vsAi by remember { mutableStateOf(true) }
    var level by remember { mutableIntStateOf(2) }
    var option by remember { mutableIntStateOf(1) } // 0/1/2 = 人机简单/中等/困难，3 = 双人
    var tick by remember { mutableIntStateOf(0) }
    var aiThinking by remember { mutableStateOf(false) }
    var started by remember { mutableStateOf(false) }
    var savedState by remember { mutableStateOf<String?>(null) }
    var savedInfo by remember { mutableStateOf<String?>(null) }
    var aiJob by remember { mutableStateOf<Job?>(null) }

    fun levelName(l: Int): String = when (l) { 1 -> "简单"; 2 -> "中等"; 3 -> "困难"; else -> "中等" }
    fun describe(g: Gomoku): String =
        "手数 ${g.board.count { it != 0 }} · 当前 ${if (g.current == 1) "黑" else "白"} · ${if (vsAi) "人机（${levelName(level)}）" else "双人"}"

    fun persist(g: Gomoku) {
        val prog = (if (vsAi) 1 else 0) * 10 + level
        if (g.winner != 0) {
            GameSaveWriter.clear(dao, GOMOKU_TYPE)
        } else {
            GameSaveWriter.save(
                dao = dao,
                save = GameSaveEntity(gameType = GOMOKU_TYPE, board = g.exportState(), progress = prog, savedAt = System.currentTimeMillis()),
                throttle = false,
            )
        }
    }

    LaunchedEffect(Unit) {
        val s = dao.save(GOMOKU_TYPE)
        val g = s?.board?.let { Gomoku.restore(it) }
        if (g != null && g.winner == 0) {
            val prog = s?.progress ?: 0
            vsAi = prog / 10 == 1
            level = (prog % 10).takeIf { it in 1..3 } ?: 2
            option = if (!vsAi) 3 else level - 1
            savedState = s?.board
            savedInfo = describe(g)
        }
    }

    fun backToGate() {
        aiJob?.cancel()
        aiJob = null
        aiThinking = false
        val g = game
        started = false
        savedState = g?.takeIf { it.winner == 0 }?.exportState()
        savedInfo = g?.takeIf { it.winner == 0 }?.let { describe(it) }
    }

    fun restoreFrom(state: String, progress: Int): Boolean {
        val g = Gomoku.restore(state) ?: return false
        vsAi = progress / 10 == 1
        level = (progress % 10).takeIf { it in 1..3 } ?: level
        option = if (!vsAi) 3 else level - 1
        aiJob?.cancel()
        aiJob = null
        game = g
        aiThinking = false
        tick++
        started = true
        return true
    }

    val slotStore = rememberGameSlots(dao, GOMOKU_TYPE)

    if (!started) {
        GameStartGate(
            title = "五子棋",
            subtitle = "选好模式和 AI 难度再开始，或打开上次存档接着下。",
            optionLabel = "选择模式 / 难度",
            options = listOf("人机 · 简单", "人机 · 中等", "人机 · 困难", "双人同屏"),
            selected = option,
            onSelect = { option = it },
            saveSummary = savedInfo,
            onContinue = {
                val prog = (if (vsAi) 1 else 0) * 10 + level
                savedState?.let { restoreFrom(it, prog) }
            },
            onStartNew = {
                vsAi = option != 3
                level = if (option == 3) 2 else option + 1
                val g = Gomoku(15)
                aiJob?.cancel()
                aiJob = null
                game = g
                aiThinking = false
                tick++
                started = true
                persist(g)
            },
            onBack = onBack,
            slots = slotStore.slots,
            canSaveSlot = savedState != null,
            onSaveSlot = {
                val state = savedState
                if (state != null) {
                    val prog = (if (vsAi) 1 else 0) * 10 + level
                    scope.launch {
                        dao.addSlot(GOMOKU_TYPE, state, prog, "五子棋 · ${savedInfo ?: "已保存进度"}")
                        slotStore.reload()
                    }
                }
            },
            onLoadSlot = { id ->
                scope.launch {
                    val e = dao.slotEntity(id)
                    if (e != null) {
                        savedState = e.board
                        if (restoreFrom(e.board, e.progress)) savedInfo = game?.let { describe(it) }
                    }
                    slotStore.reload()
                }
            },
            onDeleteSlot = { id -> scope.launch { dao.deleteArchive(id); slotStore.reload() } },
        )
        return
    }

    val g = game ?: return

    fun refresh() { tick++ }

    fun click(x: Int, y: Int) {
        if (g.winner != 0 || aiThinking) return
        if (!g.place(x, y, 1)) return
        refresh()
        persist(g)
        if (vsAi && g.winner == 0) {
            aiThinking = true
            aiJob?.cancel()
            aiJob = scope.launch {
                val mv = withContext(Dispatchers.Default) {
                    withTimeoutOrNull(1200) { g.aiMove(level) }
                }
                if (mv != null && g.winner == 0) {
                    g.place(mv.first, mv.second, 2)
                    persist(g)
                }
                aiThinking = false
                refresh()
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        GameTopBar(title = "五子棋", onBack = onBack)
        tick
        Text(
            text = when {
                g.winner == 1 -> "黑胜！"
                g.winner == 2 -> "白胜！"
                aiThinking -> "AI 思考中…"
                else -> "进行中（当前 ${if (g.current == 1) "黑" else "白"}）· ${if (vsAi) "人机 ${levelName(level)}" else "双人"}"
            },
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp).fillMaxWidth().height(24.dp),
        )
        Text(
            "每次落子都会自动存档",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 14.dp),
        )

        Box(
            modifier = Modifier.fillMaxWidth().weight(1f).padding(10.dp),
            contentAlignment = Alignment.Center,
        ) {
            BoxWithConstraints(contentAlignment = Alignment.Center) {
                val cell = minOf(maxWidth / g.size, maxHeight / g.size)
                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFFE9C46A))
                        .padding(2.dp),
                ) {
                    for (y in 0 until g.size) {
                        Row {
                            for (x in 0 until g.size) {
                                val v = g.board[g.idx(x, y)]
                                Box(
                                    modifier = Modifier
                                        .size(cell)
                                        .border(0.5.dp, Color(0xFF8B6B45).copy(alpha = 0.35f))
                                        .tactileClick(role = Role.Button, pressedScale = 0.9f) { click(x, y) },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (v != 0) {
                                        Box(
                                            modifier = Modifier
                                                .size(cell * 0.82f)
                                                .clip(CircleShape)
                                                .background(if (v == 1) Color(0xFF212529) else Color(0xFFF8F9FA)),
                                        )
                                    }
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
            Button(onClick = { persist(g); backToGate() }, modifier = Modifier.weight(1f)) { Text("新局/存档") }
        }
    }
}
