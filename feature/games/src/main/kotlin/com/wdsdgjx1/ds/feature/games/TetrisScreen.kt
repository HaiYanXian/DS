package com.wdsdgjx1.ds.feature.games

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wdsdgjx1.ds.core.data.db.GameDao
import com.wdsdgjx1.ds.core.designsystem.tactileClick
import com.wdsdgjx1.ds.core.data.db.GameHighscoreEntity
import com.wdsdgjx1.ds.core.data.db.GameSaveEntity
import com.wdsdgjx1.ds.feature.games.domain.Tetris
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.min

private const val TETRIS_TYPE = "tetris"
private val PIECE_COLORS = listOf(
    Color.Transparent,
    Color(0xFF22B8CF), // I
    Color(0xFFFCC419), // O
    Color(0xFFAE3EC9), // T
    Color(0xFF51CF66), // S
    Color(0xFFFF6B6B), // Z
    Color(0xFF4DABF7), // J
    Color(0xFFFF922B), // L
)

@Composable
fun TetrisScreen(dao: GameDao, onBack: () -> Unit) {
    val scope = rememberCoroutineScope()
    var game by remember { mutableStateOf<Tetris?>(null) }
    var best by remember { mutableIntStateOf(0) }
    var paused by remember { mutableStateOf(false) }
    val frameState = remember { mutableIntStateOf(0) }
    var lastSavedScore by remember { mutableIntStateOf(-1) }
    var started by remember { mutableStateOf(false) }
    var difficulty by remember { mutableIntStateOf(1) } // 0=轻松 1=标准 2=极速
    var savedState by remember { mutableStateOf<String?>(null) }
    var savedInfo by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        best = dao.highscore(TETRIS_TYPE)?.highScore ?: 0
        val s = dao.save(TETRIS_TYPE)
        savedState = s?.board
        savedInfo = s?.board?.let { Tetris.restore(it) }?.let { "分数 ${it.score} · 消行 ${it.lines} · 等级 ${it.level}" }
    }

    fun persist(g: Tetris, force: Boolean = false) {
        if (!force && g.score == lastSavedScore && g.status != Tetris.Status.GAME_OVER) return
        lastSavedScore = g.score
        val prevBest = best
        val newBest = maxOf(prevBest, g.score)
        best = newBest
        val over = g.status == Tetris.Status.GAME_OVER
        val now = System.currentTimeMillis()
        GameSaveWriter.save(
            dao = dao,
            save = if (over) null else GameSaveEntity(gameType = TETRIS_TYPE, board = g.exportState(), progress = g.score, savedAt = now),
            highscore = if (newBest > prevBest) GameHighscoreEntity(TETRIS_TYPE, newBest, now) else null,
            throttle = !force,
        )
        if (over) GameSaveWriter.clear(dao, TETRIS_TYPE)
    }

    fun startLines(d: Int): Int = when (d) { 0 -> 0; 2 -> 50; else -> 20 }

    fun backToGate() {
        val g = game
        savedState = g?.takeIf { it.status != Tetris.Status.GAME_OVER }?.exportState()
        savedInfo = g?.takeIf { it.status != Tetris.Status.GAME_OVER }?.let { "分数 ${it.score} · 消行 ${it.lines} · 等级 ${it.level}" }
        started = false
    }

    DisposableEffect(Unit) {
        onDispose {
            // 用进程级队列写入：onDispose 时 rememberCoroutineScope 已取消，scope.launch 不会执行
            game?.let { g ->
                if (g.status != Tetris.Status.GAME_OVER) {
                    GameSaveWriter.save(
                        dao = dao,
                        save = GameSaveEntity(gameType = TETRIS_TYPE, board = g.exportState(), progress = g.score, savedAt = System.currentTimeMillis()),
                        throttle = false,
                    )
                }
            }
        }
    }

    // 帧循环：重力 + 锁定延迟（逻辑在 domain，不阻塞主线程）
    // 只启动一次，并在每一帧读取最新的 game / paused / started，避免 key 变化反复重启循环
    LaunchedEffect(Unit) {
        var last = 0L
        var lastCheck = 0L
        var lastSnapshot = ""
        while (isActive) {
            val now = withFrameNanos { it }
            val g = game
            if (g == null || !started || paused || g.status != Tetris.Status.RUNNING) {
                last = now
                continue
            }
            val dt = if (last == 0L) 0L else ((now - last) / 1_000_000L).coerceIn(0L, 80L)
            last = now
            g.update(dt)
            frameState.intValue++
            if (g.score != lastSavedScore) persist(g)
            if (now - lastCheck > 400_000_000L) {
                lastCheck = now
                val snapshot = g.exportState()
                if (snapshot != lastSnapshot) {
                    lastSnapshot = snapshot
                    persist(g)
                }
            }
        }
    }

    fun newGame() {
        val g = Tetris(initialLines = startLines(difficulty))
        game = g
        paused = false
        lastSavedScore = -1
        frameState.intValue++
        persist(g, force = true)
    }

    fun restoreFrom(state: String): Boolean {
        val g = Tetris.restore(state) ?: return false
        game = g
        paused = false
        lastSavedScore = -1
        frameState.intValue++
        started = true
        return true
    }

    val slotStore = rememberGameSlots(dao, TETRIS_TYPE)

    if (!started) {
        GameStartGate(
            title = "俄罗斯方块",
            subtitle = "选择起始速度后开始，或打开上次存档继续。",
            optionLabel = "选择难度",
            options = listOf("轻松（从 1 级开始）", "标准（从 3 级开始）", "极速（从 6 级开始）"),
            selected = difficulty,
            onSelect = { difficulty = it },
            saveSummary = savedInfo,
            onContinue = { savedState?.let { restoreFrom(it) } },
            onStartNew = {
                newGame()
                started = true
            },
            onBack = onBack,
            slots = slotStore.slots,
            canSaveSlot = savedState != null,
            onSaveSlot = {
                val state = savedState
                if (state != null) {
                    val prog = Tetris.restore(state)?.score ?: 0
                    scope.launch {
                        dao.addSlot(TETRIS_TYPE, state, prog, "俄罗斯方块 · ${savedInfo ?: "已保存进度"}")
                        slotStore.reload()
                    }
                }
            },
            onLoadSlot = { id ->
                scope.launch {
                    val e = dao.slotEntity(id)
                    if (e != null) {
                        savedState = e.board
                        if (restoreFrom(e.board)) savedInfo = game?.let { "分数 ${it.score} · 消行 ${it.lines} · 等级 ${it.level}" }
                    }
                    slotStore.reload()
                }
            },
            onDeleteSlot = { id -> scope.launch { dao.deleteArchive(id); slotStore.reload() } },
        )
        return
    }

    Column(modifier = Modifier.fillMaxSize()) {
        GameTopBar(
            title = "俄罗斯方块",
            onBack = {
                game?.let { persist(it, force = true) }
                onBack()
            },
        )
        val g = game
        if (g == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("加载中…") }
            return@Column
        }
        // 在组合阶段快照棋盘与活动块：Canvas 的 onDraw 读取的是快照而不是可变对象，
        // 否则 Compose 会跳过重绘，看上去就像方块“不会自动下落”。
        val rev = frameState.intValue
        val cells = remember(rev) { g.grid.copyOf() }
        val activeCells = remember(rev) { g.active?.let { g.shapeCells(it) } }
        val activeColor = remember(rev) { g.active?.type?.index ?: 0 }

        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text("分数 ${g.score}", fontWeight = FontWeight.Bold)
            Text("消行 ${g.lines} · 等级 ${g.level}")
            Text("最高 $best")
            Text("下一个 ${g.next.name}", fontWeight = FontWeight.SemiBold)
        }

        Box(
            modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .semantics { contentDescription = "俄罗斯方块棋盘" },
            ) {
                val cell = min(size.width / Tetris.COLS, size.height / Tetris.ROWS)
                val boardW = cell * Tetris.COLS
                val boardH = cell * Tetris.ROWS
                val ox = (size.width - boardW) / 2f
                val oy = (size.height - boardH) / 2f
                drawRoundRect(
                    color = Color(0xFF1E1E28),
                    topLeft = Offset(ox, oy),
                    size = Size(boardW, boardH),
                    cornerRadius = CornerRadius(12f, 12f),
                )
                for (y in 0 until Tetris.ROWS) {
                    for (x in 0 until Tetris.COLS) {
                        val v = cells[y * Tetris.COLS + x]
                        if (v != 0) drawBlock(ox + x * cell, oy + y * cell, cell, PIECE_COLORS.getOrElse(v) { Color.Gray })
                    }
                }
                if (activeCells != null) {
                    for ((gx, gy) in activeCells) {
                        if (gy >= 0) drawBlock(ox + gx * cell, oy + gy * cell, cell, PIECE_COLORS.getOrElse(activeColor) { Color.Gray })
                    }
                }
            }
        }

        if (g.status == Tetris.Status.GAME_OVER) {
            AlertDialog(
                onDismissRequest = { },
                title = { Text("游戏结束") },
                text = { Text("分数：${g.score}，消行：${g.lines}，最高分：$best") },
                confirmButton = { TextButton(onClick = { newGame() }) { Text("再来一局") } },
                dismissButton = { TextButton(onClick = onBack) { Text("返回") } },
            )
        }

        if (paused && g.status != Tetris.Status.GAME_OVER) {
            Text("已暂停", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 14.dp))
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ControlButton("◀", "左移", Modifier.weight(1f), enabled = !paused) { g.moveLeft(); frameState.intValue++ }
            ControlButton("⟳", "旋转", Modifier.weight(1f), enabled = !paused) { g.rotate(); frameState.intValue++ }
            ControlButton("▶", "右移", Modifier.weight(1f), enabled = !paused) { g.moveRight(); frameState.intValue++ }
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ControlButton("▼ 软降", "软降落", Modifier.weight(1f), enabled = !paused) { g.softDrop(); frameState.intValue++ }
            ControlButton("⤓ 硬降", "硬降落", Modifier.weight(1f), enabled = !paused) { g.hardDrop(); frameState.intValue++; persist(g) }
            OutlinedButtonCompat("暂停/继续", if (paused) "继续" else "暂停") { paused = !paused; if (paused) game?.let { persist(it, force = true) } }
            Button(onClick = { if (game != null) persist(game!!, force = true); backToGate() }, modifier = Modifier.height(48.dp), shape = RoundedCornerShape(12.dp)) { Text("新局/存档") }
        }
    }
}

private fun DrawScope.drawBlock(x: Float, y: Float, cell: Float, color: Color) {
    val pad = cell * 0.06f
    drawRoundRect(
        color = color,
        topLeft = Offset(x + pad, y + pad),
        size = Size(cell - pad * 2, cell - pad * 2),
        cornerRadius = CornerRadius(cell * 0.18f, cell * 0.18f),
    )
}

@Composable
private fun ControlButton(text: String, desc: String, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (enabled) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f),
        modifier = modifier
            .height(48.dp)
            .semantics { contentDescription = desc }
            .clip(RoundedCornerShape(12.dp))
            .tactileClick(enabled = enabled, role = Role.Button, onClick = onClick),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(text, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f))
        }
    }
}

@Composable
private fun OutlinedButtonCompat(a: String, b: String, onClick: () -> Unit) {
    Button(onClick = onClick, modifier = Modifier.height(48.dp), shape = RoundedCornerShape(12.dp)) { Text(b) }
}
