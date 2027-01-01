package com.wdsdgjx1.ds.feature.games

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wdsdgjx1.ds.core.data.db.GameDao
import com.wdsdgjx1.ds.core.data.db.GameHighscoreEntity
import com.wdsdgjx1.ds.core.data.db.GameSaveEntity
import com.wdsdgjx1.ds.core.designsystem.tactileClick
import com.wdsdgjx1.ds.feature.games.domain.Snake
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.abs

private const val SNAKE_TYPE = "snake"
private val SNAKE_BG = Color(0xFF16324A)
private val SNAKE_GRID = Color(0xFF1E4360)
private val SNAKE_BODY = Color(0xFF4ADE80)
private val SNAKE_HEAD = Color(0xFF22D3EE)
private val SNAKE_WALL = Color(0xFF64748B)
private val SNAKE_FOOD = Color(0xFFF87171)
private val SNAKE_BONUS = Color(0xFFFACC15)

/** 贪吃蛇：开始门（模式/速度 + 存档位）+ 自动存档 + 实时计时推进。 */
@Composable
fun SnakeScreen(dao: GameDao, onBack: () -> Unit) {
    val scope = rememberCoroutineScope()
    var game by remember { mutableStateOf<Snake?>(null) }
    var best by remember { mutableIntStateOf(0) }
    var paused by remember { mutableStateOf(false) }
    var moving by remember { mutableStateOf(false) } // 首次方向输入后才开始跑，避免刚开局就直接撞墙
    val rev = remember { mutableIntStateOf(0) }
    var started by remember { mutableStateOf(false) }
    var option by remember { mutableIntStateOf(1) }
    var savedState by remember { mutableStateOf<String?>(null) }
    var savedInfo by remember { mutableStateOf<String?>(null) }

    fun modeOf(opt: Int): Int = when (opt) { 3 -> Snake.MODE_WRAP; 4 -> Snake.MODE_MAZE; else -> Snake.MODE_CLASSIC }
    fun speedOf(opt: Int): Long = when (opt) { 0 -> Snake.SPEED_SLOW; 2 -> Snake.SPEED_FAST; else -> Snake.SPEED_NORMAL }
    fun describe(g: Snake): String = "分数 ${g.score} · 长度 ${g.body.size} · ${g.modeName()}模式"

    LaunchedEffect(Unit) {
        best = dao.highscore(SNAKE_TYPE)?.highScore ?: 0
        val s = dao.save(SNAKE_TYPE)
        savedState = s?.board
        savedInfo = s?.board?.let { Snake.restore(it) }?.takeIf { it.status == Snake.Status.RUNNING }?.let { describe(it) }
    }

    // force=false 时节流到 3s 一次（帧循环用）；退出/暂停/新局/结束用 force=true 立即写
    fun persist(g: Snake, force: Boolean = false) {
        val prevBest = best
        val newBest = maxOf(prevBest, g.score)
        best = newBest
        val finished = g.status != Snake.Status.RUNNING
        val now = System.currentTimeMillis()
        GameSaveWriter.save(
            dao = dao,
            save = if (finished) null else GameSaveEntity(gameType = SNAKE_TYPE, board = g.exportState(), progress = g.score, savedAt = now),
            highscore = if (newBest > prevBest) GameHighscoreEntity(SNAKE_TYPE, newBest, now) else null,
            throttle = !force,
        )
        if (finished) GameSaveWriter.clear(dao, SNAKE_TYPE)
    }

    // 帧循环：只启动一次，每帧读取最新状态，避免 key 变化反复重启
    LaunchedEffect(Unit) {
        var last = 0L
        var lastCheck = 0L
        var lastSnapshot = ""
        while (isActive) {
            val now = withFrameNanos { it }
            val g = game
            if (g == null || !started || paused || !moving || g.status != Snake.Status.RUNNING) {
                last = now
                continue
            }
            val dt = if (last == 0L) 0L else ((now - last) / 1_000_000L).coerceIn(0L, 80L)
            last = now
            g.update(dt)
            rev.intValue++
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

    fun backToGate() {
        val g = game
        started = false
        savedState = g?.takeIf { it.status == Snake.Status.RUNNING }?.exportState()
        savedInfo = g?.takeIf { it.status == Snake.Status.RUNNING }?.let { describe(it) }
    }

    fun restoreFrom(state: String): Boolean {
        val g = Snake.restore(state) ?: return false
        game = g
        paused = false
        moving = false
        rev.intValue++
        started = true
        return true
    }

    val slotStore = rememberGameSlots(dao, SNAKE_TYPE)

    if (!started) {
        GameStartGate(
            title = "贪吃蛇",
            subtitle = "选好模式与速度再开始，或打开上次存档接着玩。",
            optionLabel = "选择模式 / 速度",
            options = listOf(
                "经典 · 慢速（撞墙结束）",
                "经典 · 中速",
                "经典 · 快速",
                "穿墙 · 中速（从对面出现）",
                "迷宫 · 中速（内置墙体）",
            ),
            selected = option,
            onSelect = { option = it },
            saveSummary = savedInfo,
            onContinue = { savedState?.let { restoreFrom(it) } },
            onStartNew = {
                val g = Snake(mode = modeOf(option), speedMs = speedOf(option))
                game = g
                paused = false
                moving = false
                rev.intValue++
                started = true
                persist(g, force = true)
            },
            onBack = onBack,
            slots = slotStore.slots,
            canSaveSlot = savedState != null,
            onSaveSlot = {
                val state = savedState
                if (state != null) {
                    val prog = Snake.restore(state)?.score ?: 0
                    scope.launch {
                        dao.addSlot(SNAKE_TYPE, state, prog, "贪吃蛇 · ${savedInfo ?: "已保存进度"}")
                        slotStore.reload()
                    }
                }
            },
            onLoadSlot = { id ->
                scope.launch {
                    val e = dao.slotEntity(id)
                    if (e != null) {
                        savedState = e.board
                        if (restoreFrom(e.board)) savedInfo = game?.let { describe(it) }
                    }
                    slotStore.reload()
                }
            },
            onDeleteSlot = { id -> scope.launch { dao.deleteArchive(id); slotStore.reload() } },
        )
        return
    }

    val g = game
    Column(modifier = Modifier.fillMaxSize()) {
        GameTopBar(
            title = "贪吃蛇",
            onBack = {
                game?.let { if (it.status == Snake.Status.RUNNING) persist(it, force = true) }
                onBack()
            },
        )
        if (g == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("加载中…") }
            return@Column
        }
        val tick = rev.intValue
        val body = remember(tick) { g.body.toList() }
        val food = remember(tick) { g.food }
        val bonus = remember(tick) { g.bonus }
        val walls = remember(g.size, g.mode) { g.walls }
        val bonusLeftMs = remember(tick) { g.bonusLeftMs }

        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text("分数 ${g.score}", fontWeight = FontWeight.Bold)
            Text("长度 ${body.size}")
            Text("最高 $best")
            Text("${g.modeName()}模式")
        }
        Text(
            text = when {
                g.status == Snake.Status.WIN -> "占满棋盘，胜利！"
                g.status == Snake.Status.GAME_OVER -> "已结束（撞到${if (g.mode == Snake.MODE_MAZE) "墙" else "自己或墙"}）"
                paused -> "已暂停"
                !moving -> "按方向键或滑动一下开始"
                bonus >= 0 -> "奖励食物还剩 ${(bonusLeftMs + 999) / 1000}s"
                else -> "滑动或按方向键控制"
            },
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 14.dp).height(20.dp),
        )

        Box(
            modifier = Modifier.fillMaxWidth().weight(1f).padding(10.dp),
            contentAlignment = Alignment.Center,
        ) {
            BoxWithConstraints(contentAlignment = Alignment.Center) {
                val side = if (maxWidth < maxHeight) maxWidth else maxHeight
                val density = LocalDensity.current
                val thresholdPx = with(density) { 28.dp.toPx() }
                Canvas(
                    modifier = Modifier
                        .size(side)
                        .clip(RoundedCornerShape(14.dp))
                        .background(SNAKE_BG)
                        .semantics { contentDescription = "贪吃蛇棋盘" }
                        .pointerInput(g) {
                            var total = Offset.Zero
                            detectDragGestures(
                                onDragStart = { total = Offset.Zero },
                                onDrag = { change, amount ->
                                    change.consume()
                                    total += amount
                                    if (abs(total.x) > thresholdPx || abs(total.y) > thresholdPx) {
                                        if (abs(total.x) > abs(total.y)) {
                                            g.turn(if (total.x > 0) Snake.RIGHT else Snake.LEFT)
                                        } else {
                                            g.turn(if (total.y > 0) Snake.DOWN else Snake.UP)
                                        }
                                        moving = true
                                        total = Offset.Zero
                                    }
                                },
                                onDragEnd = { total = Offset.Zero },
                            )
                        },
                ) {
                    val n = g.size
                    val cell = size.minDimension / n
                    // 网格
                    for (i in 0..n) {
                        drawLine(SNAKE_GRID, Offset(i * cell, 0f), Offset(i * cell, size.height), 1f)
                        drawLine(SNAKE_GRID, Offset(0f, i * cell), Offset(size.width, i * cell), 1f)
                    }
                    // 墙体
                    for (w in walls) {
                        val wx = (w % n) * cell
                        val wy = (w / n) * cell
                        drawRoundRect(SNAKE_WALL, Offset(wx + 1f, wy + 1f), Size(cell - 2f, cell - 2f), CornerRadius(cell * 0.2f))
                    }
                    // 食物与奖励食物
                    if (food >= 0) {
                        val fx = (food % n) * cell + cell / 2f
                        val fy = (food / n) * cell + cell / 2f
                        drawCircle(SNAKE_FOOD, cell * 0.3f, Offset(fx, fy))
                    }
                    if (bonus >= 0) {
                        val bx = (bonus % n) * cell + cell / 2f
                        val by = (bonus / n) * cell + cell / 2f
                        drawCircle(SNAKE_BONUS, cell * 0.36f, Offset(bx, by))
                    }
                    // 蛇身（头在上色更亮）
                    body.forEachIndexed { index, idx ->
                        val x = (idx % n) * cell
                        val y = (idx / n) * cell
                        drawRoundRect(
                            color = if (index == 0) SNAKE_HEAD else SNAKE_BODY,
                            topLeft = Offset(x + 1f, y + 1f),
                            size = Size(cell - 2f, cell - 2f),
                            cornerRadius = CornerRadius(cell * 0.28f),
                        )
                    }
                }
            }
        }

        if (g.status != Snake.Status.RUNNING) {
            AlertDialog(
                onDismissRequest = { },
                title = { Text(if (g.status == Snake.Status.WIN) "胜利！" else "游戏结束") },
                text = { Text("分数：${g.score}，长度：${body.size}，最高分：$best") },
                confirmButton = {
                    TextButton(onClick = {
                        val ng = Snake(mode = modeOf(option), speedMs = speedOf(option))
                        game = ng
                        paused = false
                        moving = false
                        rev.intValue++
                        persist(ng, force = true)
                    }) { Text("再来一局") }
                },
                dismissButton = { TextButton(onClick = { persist(g, force = true); backToGate() }) { Text("返回开始页") } },
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SnakePadButton("←", "向左", Modifier.weight(1f), enabled = !paused) { g.turn(Snake.LEFT); moving = true; rev.intValue++ }
            SnakePadButton("↑", "向上", Modifier.weight(1f), enabled = !paused) { g.turn(Snake.UP); moving = true; rev.intValue++ }
            SnakePadButton("↓", "向下", Modifier.weight(1f), enabled = !paused) { g.turn(Snake.DOWN); moving = true; rev.intValue++ }
            SnakePadButton("→", "向右", Modifier.weight(1f), enabled = !paused) { g.turn(Snake.RIGHT); moving = true; rev.intValue++ }
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Button(
                onClick = { paused = !paused; if (paused && g.status == Snake.Status.RUNNING) persist(g, force = true) },
                modifier = Modifier.weight(1f).height(48.dp),
                shape = RoundedCornerShape(12.dp),
                enabled = g.status == Snake.Status.RUNNING,
            ) { Text(if (paused) "继续" else "暂停") }
            Button(
                onClick = { if (g.status == Snake.Status.RUNNING) persist(g, force = true); backToGate() },
                modifier = Modifier.weight(1f).height(48.dp),
                shape = RoundedCornerShape(12.dp),
            ) { Text("新局/存档") }
        }
    }
}

@Composable
private fun SnakePadButton(text: String, desc: String, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) {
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
            Text(text, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        }
    }
}
