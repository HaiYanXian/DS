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
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.wdsdgjx1.ds.core.data.db.GameDao
import com.wdsdgjx1.ds.core.data.db.GameHighscoreEntity
import com.wdsdgjx1.ds.core.data.db.GameSaveEntity
import com.wdsdgjx1.ds.feature.games.domain.Aircraft
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

private const val AIR_TYPE = "aircraft"

/** 飞机大战：开始门（三款战机 + 存档位）+ 自动存档 + 帧循环推进。 */
@Composable
fun AircraftScreen(dao: GameDao, onBack: () -> Unit) {
    val scope = rememberCoroutineScope()
    var game by remember { mutableStateOf<Aircraft?>(null) }
    var best by remember { mutableIntStateOf(0) }
    var paused by remember { mutableStateOf(false) }
    val rev = remember { mutableIntStateOf(0) }
    var started by remember { mutableStateOf(false) }
    var shipOption by remember { mutableIntStateOf(0) }
    var savedState by remember { mutableStateOf<String?>(null) }
    var savedInfo by remember { mutableStateOf<String?>(null) }
    var canvasW by remember { mutableIntStateOf(0) }

    fun describe(g: Aircraft): String = "${g.shipName()} · 分数 ${g.score} · 第 ${g.wave} 波 · ${g.lives} 命"

    LaunchedEffect(Unit) {
        best = dao.highscore(AIR_TYPE)?.highScore ?: 0
        val s = dao.save(AIR_TYPE)
        savedState = s?.board
        savedInfo = s?.board?.let { Aircraft.restore(it) }?.takeIf { it.status == Aircraft.Status.RUNNING }?.let { describe(it) }
    }

    // force=false 时节流到 3s 一次（帧循环用）；退出/暂停/新局/结束用 force=true 立即写
    fun persist(g: Aircraft, force: Boolean = false) {
        val prevBest = best
        val newBest = maxOf(prevBest, g.score)
        best = newBest
        val finished = g.status == Aircraft.Status.GAME_OVER
        val now = System.currentTimeMillis()
        GameSaveWriter.save(
            dao = dao,
            save = if (finished) null else GameSaveEntity(gameType = AIR_TYPE, board = g.exportState(), progress = g.score, savedAt = now),
            highscore = if (newBest > prevBest) GameHighscoreEntity(AIR_TYPE, newBest, now) else null,
            throttle = !force,
        )
        if (finished) GameSaveWriter.clear(dao, AIR_TYPE)
    }

    // 帧循环：只启动一次，每帧读取最新状态
    LaunchedEffect(Unit) {
        var last = 0L
        var lastCheck = 0L
        var lastSnapshot = ""
        while (isActive) {
            val now = withFrameNanos { it }
            val g = game
            if (g == null || !started || paused || g.status != Aircraft.Status.RUNNING) {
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
        savedState = g?.takeIf { it.status == Aircraft.Status.RUNNING }?.exportState()
        savedInfo = g?.takeIf { it.status == Aircraft.Status.RUNNING }?.let { describe(it) }
    }

    fun restoreFrom(state: String): Boolean {
        val g = Aircraft.restore(state) ?: return false
        game = g
        paused = false
        rev.intValue++
        started = true
        return true
    }

    val slotStore = rememberGameSlots(dao, AIR_TYPE)

    if (!started) {
        GameStartGate(
            title = "飞机大战",
            subtitle = "选好战机再起飞，或打开上次存档继续。战机自动射击，拖动屏幕移动。",
            optionLabel = "选择战机",
            options = listOf(
                "苍隼（均衡）",
                "蝰蛇（高速 · 双联弹）",
                "守卫（高伤 · 5 条命）",
            ),
            selected = shipOption,
            onSelect = { shipOption = it },
            saveSummary = savedInfo,
            onContinue = { savedState?.let { restoreFrom(it) } },
            onStartNew = {
                val g = Aircraft(ship = shipOption)
                game = g
                paused = false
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
                    val prog = Aircraft.restore(state)?.score ?: 0
                    scope.launch {
                        dao.addSlot(AIR_TYPE, state, prog, "飞机大战 · ${savedInfo ?: "已保存进度"}")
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
            title = "飞机大战",
            onBack = {
                game?.let { if (it.status == Aircraft.Status.RUNNING) persist(it, force = true) }
                onBack()
            },
        )
        if (g == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("加载中…") }
            return@Column
        }
        val tick = rev.intValue
        val view = remember(tick) {
            AirView(
                px = g.px,
                py = g.py,
                enemies = g.enemies.map { it.copy() },
                shots = g.shots.map { it.copy() },
                foeShots = g.foeShots.map { it.copy() },
                powers = g.powers.map { it.copy() },
                invuln = g.invulnMs > 0,
                shield = g.shieldMs > 0,
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text("分数 ${g.score}", fontWeight = FontWeight.Bold)
            Text("生命 ${g.lives}")
            Text("第 ${g.wave} 波")
            Text("最高 $best")
        }
        Text(
            text = when {
                g.status == Aircraft.Status.GAME_OVER -> "已结束"
                paused -> "已暂停"
                g.shieldMs > 0 -> "护盾剩 ${(g.shieldMs + 999) / 1000}s"
                g.rapidMs > 0 -> "连射剩 ${(g.rapidMs + 999) / 1000}s"
                else -> "${g.shipName()} · 拖动屏幕或直接移动手指操纵"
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
                val ratio = Aircraft.HEIGHT / Aircraft.WIDTH
                val fieldW = if (maxWidth < maxHeight / ratio) maxWidth else maxHeight / ratio
                val fieldH = fieldW * ratio
                Canvas(
                    modifier = Modifier
                        .size(width = fieldW, height = fieldH)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFF0B1020))
                        .semantics { contentDescription = "飞机大战战场" }
                        .onSizeChanged { canvasW = it.width }
                        .pointerInput(g) {
                            detectDragGestures(
                                onDrag = { change, amount ->
                                    change.consume()
                                    val scale = if (canvasW > 0) Aircraft.WIDTH / canvasW else 1f
                                    g.movePlayer(amount.x * scale, amount.y * scale)
                                    rev.intValue++
                                },
                            )
                        },
                ) {
                    // 用居中留边的固定比例战场，保证逻辑坐标与像素等比
                    val scale = size.width / Aircraft.WIDTH
                    val offX = 0f
                    val offY = 0f
                    // 道具
                    for (p in view.powers) {
                        val color = when (p.kind) { 0 -> Color(0xFF38BDF8); 1 -> Color(0xFF818CF8); else -> Color(0xFF34D399) }
                        drawCircle(color, 4.5f * scale, Offset(offX + p.x * scale, offY + p.y * scale))
                    }
                    // 敌机
                    for (e in view.enemies) {
                        val cx = offX + e.x * scale
                        val cy = offY + e.y * scale
                        val color = when (e.kind) { 1 -> Color(0xFFFB923C); 2 -> Color(0xFFA855F7); else -> Color(0xFFEF4444) }
                        val path = Path().apply {
                            moveTo(cx, cy + 6f * scale)
                            lineTo(cx - 6f * scale, cy - 5f * scale)
                            lineTo(cx + 6f * scale, cy - 5f * scale)
                            close()
                        }
                        drawPath(path, color)
                        if (e.elite) {
                            drawCircle(Color(0xFFFACC15), 8f * scale, Offset(cx, cy), style = androidx.compose.ui.graphics.drawscope.Stroke(1.5f * scale))
                        }
                    }
                    // 双方弹幕
                    for (s in view.shots) {
                        drawRoundRect(
                            Color(0xFF7DD3FC),
                            Offset(offX + s.x * scale - 1.2f * scale, offY + s.y * scale - 4f * scale),
                            Size(2.4f * scale, 7f * scale),
                            CornerRadius(1.5f * scale),
                        )
                    }
                    for (s in view.foeShots) {
                        drawCircle(Color(0xFFFB7185), 2.4f * scale, Offset(offX + s.x * scale, offY + s.y * scale))
                    }
                    // 玩家战机
                    val pcx = offX + view.px * scale
                    val pcy = offY + view.py * scale
                    val blink = view.invuln && (tick / 6) % 2 == 0
                    if (!blink) {
                        val path = Path().apply {
                            moveTo(pcx, pcy - 8f * scale)
                            lineTo(pcx - 6f * scale, pcy + 6f * scale)
                            lineTo(pcx + 6f * scale, pcy + 6f * scale)
                            close()
                        }
                        drawPath(path, if (g.ship == Aircraft.SHIP_VIPER) Color(0xFF22D3EE) else if (g.ship == Aircraft.SHIP_GUARD) Color(0xFF34D399) else Color(0xFF60A5FA))
                    }
                    if (view.shield) {
                        drawCircle(Color(0xFF818CF8), 12f * scale, Offset(pcx, pcy), style = androidx.compose.ui.graphics.drawscope.Stroke(2f * scale))
                    }
                }
            }
        }

        if (g.status == Aircraft.Status.GAME_OVER) {
            AlertDialog(
                onDismissRequest = { },
                title = { Text("游戏结束") },
                text = { Text("分数：${g.score}，波次：${g.wave}，最高分：$best") },
                confirmButton = {
                    TextButton(onClick = {
                        val ng = Aircraft(ship = shipOption)
                        game = ng
                        paused = false
                        rev.intValue++
                        persist(ng, force = true)
                    }) { Text("再来一局") }
                },
                dismissButton = { TextButton(onClick = { persist(g, force = true); backToGate() }) { Text("返回开始页") } },
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Button(
                onClick = { paused = !paused; if (paused && g.status == Aircraft.Status.RUNNING) persist(g, force = true) },
                modifier = Modifier.weight(1f).height(48.dp),
                shape = RoundedCornerShape(12.dp),
                enabled = g.status == Aircraft.Status.RUNNING,
            ) { Text(if (paused) "继续" else "暂停") }
            Button(
                onClick = { if (g.status == Aircraft.Status.RUNNING) persist(g, force = true); backToGate() },
                modifier = Modifier.weight(1f).height(48.dp),
                shape = RoundedCornerShape(12.dp),
            ) { Text("新局/存档") }
        }
    }
}

private data class AirView(
    val px: Float,
    val py: Float,
    val enemies: List<Aircraft.Enemy>,
    val shots: List<Aircraft.Shot>,
    val foeShots: List<Aircraft.Shot>,
    val powers: List<Aircraft.Power>,
    val invuln: Boolean,
    val shield: Boolean,
)
