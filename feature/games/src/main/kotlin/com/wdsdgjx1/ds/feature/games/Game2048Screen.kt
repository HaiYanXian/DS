package com.wdsdgjx1.ds.feature.games

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import com.wdsdgjx1.ds.core.data.db.GameDao
import com.wdsdgjx1.ds.core.data.db.GameHighscoreEntity
import com.wdsdgjx1.ds.core.data.db.GameSaveEntity
import com.wdsdgjx1.ds.core.designsystem.tactileClick
import com.wdsdgjx1.ds.feature.games.domain.Game2048
import kotlinx.coroutines.launch
import kotlin.math.abs

private const val GAME_TYPE = "game2048"
private val BOARD_BG = Color(0xFFBBADA0)
private val EMPTY_TILE = Color(0xFFCDC1B4)
private val TEXT_DARK = Color(0xFF776E65)
private val GLOW_COLOR = Color(0xFFEDC22E)

private fun tileColor(v: Int): Color = when (v) {
    0 -> EMPTY_TILE
    2 -> Color(0xFFEEE4DA)
    4 -> Color(0xFFEDE0C8)
    8 -> Color(0xFFF2B179)
    16 -> Color(0xFFF59563)
    32 -> Color(0xFFF67C5F)
    64 -> Color(0xFFF65E3B)
    128 -> Color(0xFFEDCF72)
    256 -> Color(0xFFEDCC61)
    512 -> Color(0xFFEDC850)
    1024 -> Color(0xFFEDC53F)
    2048 -> Color(0xFFEDC22E)
    else -> Color(0xFF3C3A32)
}

/** 休闲小游戏 2048：开始门（难度/存档）+ 动态效果（滑行/合并回弹/新块缩放/得分飘字/高分发光/纪录徽标）。 */
@Composable
fun Game2048Screen(dao: GameDao, onBack: () -> Unit) {
    val scope = rememberCoroutineScope()
    var game by remember { mutableStateOf<Game2048?>(null) }
    var best by remember { mutableIntStateOf(0) }
    var tick by remember { mutableIntStateOf(0) }
    var showSettings by remember { mutableStateOf(false) }
    var gameOverDismissed by remember { mutableStateOf(false) }
    var started by remember { mutableStateOf(false) }
    var difficulty by remember { mutableIntStateOf(0) }
    var savedState by remember { mutableStateOf<String?>(null) }
    var savedInfo by remember { mutableStateOf<String?>(null) }

    // 动态效果状态
    // 滑行进度：必须在 move() 里同步归零，否则会先显示一帧落位后的结果，再跳回起点重播动画
    var slideProgress by remember { mutableStateOf(1f) }
    var slideRecords by remember { mutableStateOf(emptyList<Game2048.MoveRecord>()) }
    var mergeTargets by remember { mutableStateOf(emptySet<Int>()) }
    var spawnIndex by remember { mutableIntStateOf(-1) }
    var moveSeq by remember { mutableIntStateOf(0) }
    var scoreBump by remember { mutableIntStateOf(0) }
    var gainInfo by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var newRecord by remember { mutableStateOf(false) }

    fun describe(g: Game2048): String =
        "当前 ${g.score} 分 · 最大方块 ${g.maxTile} · ${g.size}×${g.size} 棋盘"

    LaunchedEffect(Unit) {
        best = dao.highscore(GAME_TYPE)?.highScore ?: 0
        val s = dao.save(GAME_TYPE)?.board
        savedState = s
        savedInfo = s?.let { Game2048.restore(it) }?.let { describe(it) }
    }

    LaunchedEffect(moveSeq) {
        if (moveSeq > 0 && slideRecords.isNotEmpty()) {
            val anim = Animatable(0f)
            anim.animateTo(1f, tween(150, easing = FastOutSlowInEasing)) {
                slideProgress = value
            }
            slideProgress = 1f
        }
    }

    // 存档与最高分进统一的串行队列；只有刷新纪录时才写最高分
    fun persist(g: Game2048) {
        val prevBest = best
        val newBest = maxOf(prevBest, g.score)
        best = newBest
        val now = System.currentTimeMillis()
        GameSaveWriter.save(
            dao = dao,
            save = GameSaveEntity(gameType = GAME_TYPE, board = g.exportState(), progress = g.score, savedAt = now),
            highscore = if (newBest > prevBest) GameHighscoreEntity(GAME_TYPE, newBest, now) else null,
        )
    }

    fun clearAnim() {
        slideProgress = 1f
        slideRecords = emptyList()
        mergeTargets = emptySet()
        spawnIndex = -1
        gainInfo = null
    }

    fun newGame(size: Int = game?.size ?: if (difficulty == 1) 5 else 4) {
        val g = Game2048(size = size)
        game = g
        gameOverDismissed = false
        newRecord = false
        clearAnim()
        moveSeq++
        tick++
        persist(g)
    }

    fun move(dir: Game2048.Direction) {
        val g = game ?: return
        if (!g.move(dir)) return
        gameOverDismissed = false
        slideProgress = 0f
        slideRecords = g.lastMoves
        mergeTargets = g.lastMoves.filter { it.merged }.map { it.toIndex }.toSet()
        spawnIndex = g.lastSpawnIndex
        gainInfo = if (g.lastGain > 0) (mergeTargets.lastOrNull() ?: spawnIndex) to g.lastGain else null
        moveSeq++
        scoreBump++
        val prevBest = best
        if (g.score > prevBest) newRecord = prevBest > 0
        tick++
        persist(g)
        if (g.isGameOver()) GameSaveWriter.clear(dao, GAME_TYPE)
    }

    fun undo() {
        val g = game ?: return
        if (!g.undo()) return
        clearAnim()
        moveSeq++
        scoreBump++
        newRecord = false
        tick++
        persist(g)
    }

    fun backToGate() {
        val g = game
        savedState = g?.exportState()
        savedInfo = g?.let { describe(it) }
        clearAnim()
        started = false
    }

    fun restoreFrom(state: String): Boolean {
        val g = Game2048.restore(state) ?: return false
        game = g
        gameOverDismissed = false
        clearAnim()
        moveSeq++
        tick++
        started = true
        return true
    }

    val slotStore = rememberGameSlots(dao, GAME_TYPE)

    if (!started) {
        GameStartGate(
            title = "2048",
            subtitle = "合并相同方块，得到 2048 的方块获胜！",
            optionLabel = "选择难度",
            options = listOf("经典 4×4（标准棋盘）", "挑战 5×5（大盘，难度更高）"),
            selected = difficulty,
            onSelect = { difficulty = it },
            saveSummary = savedInfo,
            onContinue = { savedState?.let { restoreFrom(it) } },
            onStartNew = {
                newGame(if (difficulty == 1) 5 else 4)
                started = true
            },
            onBack = onBack,
            slots = slotStore.slots,
            canSaveSlot = savedState != null,
            onSaveSlot = {
                val state = savedState
                if (state != null) {
                    val summary = "2048 · ${savedInfo ?: "已保存进度"}"
                    val prog = game?.score ?: 0
                    scope.launch {
                        dao.addSlot(GAME_TYPE, state, prog, summary)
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

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp)) {
        GameTopBar(title = "休闲小游戏2048", onBack = onBack)
        val g = game
        if (g == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("加载中…") }
            return@Column
        }
        tick // 触发重读状态

        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("2048", fontSize = 46.sp, fontWeight = FontWeight.Bold, color = TEXT_DARK)
            Spacer(Modifier.weight(1f))
            ScoreCard(label = "当前成绩", value = g.score, bumpKey = scoreBump)
            Spacer(Modifier.size(8.dp))
            ScoreCard(label = "历史最佳", value = best, bumpKey = scoreBump, badge = newRecord)
        }
        Text(
            text = "合并相同方块，得到2048的方块获胜！",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 6.dp, bottom = 8.dp),
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .semantics { contentDescription = "设置" }
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                    .tactileClick(role = Role.Button) { showSettings = true },
                contentAlignment = Alignment.Center,
            ) { Text("⚙", fontSize = 20.sp) }
            OutlinedButton(
                onClick = { undo() },
                enabled = g.canUndo(),
                modifier = Modifier.weight(1f),
            ) { Text("后退一步") }
            Button(onClick = { backToGate() }, modifier = Modifier.weight(1f)) { Text("新游戏/存档") }
        }

        // 棋盘：按可用高度收缩，底部方向键不被挤出屏幕
        val density = LocalDensity.current
        val thresholdPx = with(density) { 36.dp.toPx() }
        BoxWithConstraints(
            modifier = Modifier.fillMaxWidth().weight(1f).padding(top = 10.dp),
            contentAlignment = Alignment.Center,
        ) {
            val boardSize = if (maxHeight < maxWidth) maxHeight else maxWidth
            Board2048(
                game = g,
                boardSize = boardSize,
                slideProgress = slideProgress,
                slideRecords = slideRecords,
                mergeTargets = mergeTargets,
                spawnIndex = spawnIndex,
                moveSeq = moveSeq,
                gainInfo = gainInfo,
                modifier = Modifier.pointerInput(g, tick) {
                    var total = Offset.Zero
                    detectDragGestures(
                        onDragStart = { total = Offset.Zero },
                        onDrag = { change, amount ->
                            change.consume()
                            total += amount
                        },
                        onDragEnd = {
                            if (abs(total.x) < thresholdPx && abs(total.y) < thresholdPx) return@detectDragGestures
                            val dir = if (abs(total.x) > abs(total.y)) {
                                if (total.x > 0) Game2048.Direction.RIGHT else Game2048.Direction.LEFT
                            } else {
                                if (total.y > 0) Game2048.Direction.DOWN else Game2048.Direction.UP
                            }
                            move(dir)
                        },
                    )
                },
            )
        }

        // 方向按钮（辅助操作，与滑动等效）
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            DirectionButton("←", "向左移动", Modifier.weight(1f)) { move(Game2048.Direction.LEFT) }
            DirectionButton("↑", "向上移动", Modifier.weight(1f)) { move(Game2048.Direction.UP) }
            DirectionButton("↓", "向下移动", Modifier.weight(1f)) { move(Game2048.Direction.DOWN) }
            DirectionButton("→", "向右移动", Modifier.weight(1f)) { move(Game2048.Direction.RIGHT) }
        }
    }

    if (showSettings) {
        AlertDialog(
            onDismissRequest = { showSettings = false },
            title = { Text("2048 设置") },
            text = {
                Text("最高分：$best\n进度会自动保存到本机（Room 数据库），重新进入后恢复。")
            },
            confirmButton = {
                TextButton(onClick = { showSettings = false }) { Text("关闭") }
            },
            dismissButton = {
                TextButton(onClick = {
                    GameSaveWriter.clear(dao, GAME_TYPE)
                    GameSaveWriter.save(dao, save = null, highscore = GameHighscoreEntity(GAME_TYPE, 0, System.currentTimeMillis()))
                    best = 0
                    newRecord = false
                    game = Game2048()
                    clearAnim()
                    moveSeq++
                    tick++
                    showSettings = false
                }) { Text("重置进度与最高分") }
            },
        )
    }

    val cur = game
    if (cur != null && cur.winPending) {
        AlertDialog(
            onDismissRequest = { },
            title = { Text("恭喜！合成 2048") },
            text = { Text("当前成绩：${cur.score}。可以继续游戏挑战 4096 及更高。") },
            confirmButton = {
                TextButton(onClick = { cur.continueAfterWin(); tick++; persist(cur) }) { Text("继续游戏") }
            },
            dismissButton = { TextButton(onClick = { newGame() }) { Text("重新开始") } },
        )
    } else if (cur != null && cur.isGameOver() && !gameOverDismissed) {
        AlertDialog(
            onDismissRequest = { gameOverDismissed = true },
            title = { Text("游戏结束") },
            text = { Text("本局成绩：${cur.score}，历史最佳：$best") },
            confirmButton = { TextButton(onClick = { newGame() }) { Text("再来一局") } },
            dismissButton = { TextButton(onClick = { gameOverDismissed = true }) { Text("查看棋盘") } },
        )
    }
}

/** 带滑行 / 合并回弹 / 新块缩放 / 得分飘字的棋盘。 */
@Composable
private fun Board2048(
    game: Game2048,
    boardSize: Dp,
    slideProgress: Float,
    slideRecords: List<Game2048.MoveRecord>,
    mergeTargets: Set<Int>,
    spawnIndex: Int,
    moveSeq: Int,
    gainInfo: Pair<Int, Int>?,
    modifier: Modifier = Modifier,
) {
    val n = game.size
    val gap = 8.dp
    val pad = 8.dp
    val cell = (boardSize - pad * 2 - gap * (n - 1)) / n

    fun xOf(index: Int): Dp = pad + (cell + gap) * (index % n)
    fun yOf(index: Int): Dp = pad + (cell + gap) * (index / n)

    Box(
        modifier = modifier
            .size(boardSize)
            .clip(RoundedCornerShape(18.dp))
            .background(BOARD_BG),
    ) {
        // 空格底格
        for (idx in 0 until n * n) {
            Box(
                modifier = Modifier
                    .offset(x = xOf(idx), y = yOf(idx))
                    .size(cell)
                    .clip(RoundedCornerShape(10.dp))
                    .background(EMPTY_TILE.copy(alpha = 0.55f)),
            )
        }

        val progress = slideProgress
        val sliding = progress < 0.999f && slideRecords.isNotEmpty()
        // 只有真正换格的方块才走滑行层：原地不动的方块继续由静止层绘制，滑行期间数字不会消失
        val movingTiles = if (sliding) slideRecords.filter { it.fromIndex != it.toIndex } else emptyList()
        val movingTargets = movingTiles.map { it.toIndex }.toSet()

        // 静止方块
        for (idx in 0 until n * n) {
            val v = game.tiles[idx]
            if (v == 0 || idx in movingTargets) continue
            BoardTile(
                value = v,
                cell = cell,
                x = xOf(idx),
                y = yOf(idx),
                appear = idx == spawnIndex,
                pop = idx in mergeTargets,
                animKey = moveSeq,
            )
        }

        // 滑行层：旧方块（带数字）从起点滑向终点，合并时两块滑到同一格
        for (rec in movingTiles) {
            val x = lerp(xOf(rec.fromIndex), xOf(rec.toIndex), progress)
            val y = lerp(yOf(rec.fromIndex), yOf(rec.toIndex), progress)
            Box(
                modifier = Modifier
                    .offset(x = x, y = y)
                    .size(cell)
                    .clip(RoundedCornerShape(10.dp))
                    .background(tileColor(rec.value)),
                contentAlignment = Alignment.Center,
            ) {
                TileFace(value = rec.value, cell = cell)
            }
        }

        // 合并得分飘字
        gainInfo?.let { (idx, gain) ->
            GainPop(gain = gain, x = xOf(idx), y = yOf(idx), cell = cell, animKey = moveSeq)
        }
    }
}

@Composable
private fun BoardTile(
    value: Int,
    cell: Dp,
    x: Dp,
    y: Dp,
    appear: Boolean,
    pop: Boolean,
    animKey: Int,
) {
    val scale = remember { Animatable(1f) }
    LaunchedEffect(animKey) {
        when {
            appear -> {
                scale.snapTo(0.25f)
                scale.animateTo(1.08f, tween(130))
                scale.animateTo(1f, tween(110))
            }
            pop -> {
                scale.snapTo(1f)
                scale.animateTo(1.18f, tween(90))
                scale.animateTo(1f, tween(130))
            }
            else -> scale.snapTo(1f)
        }
    }
    val glow = value >= 2048
    Box(
        modifier = Modifier
            .offset(x = x, y = y)
            .size(cell)
            .graphicsLayer {
                scaleX = scale.value
                scaleY = scale.value
            }
            .then(
                if (glow) Modifier.shadow(14.dp, RoundedCornerShape(10.dp), ambientColor = GLOW_COLOR, spotColor = GLOW_COLOR)
                else Modifier,
            )
            .clip(RoundedCornerShape(10.dp))
            .background(tileColor(value)),
        contentAlignment = Alignment.Center,
    ) {
        TileFace(value = value, cell = cell, glow = glow)
    }
}

/** 方块上的数字：静止方块与滑行方块共用，保证滑动过程中的数字不丢失。 */
@Composable
private fun TileFace(value: Int, cell: Dp, glow: Boolean = false) {
    val digits = value.toString().length
    val fontSize = when {
        digits <= 2 -> (cell.value * 0.46f).sp
        digits == 3 -> (cell.value * 0.36f).sp
        digits == 4 -> (cell.value * 0.28f).sp
        else -> (cell.value * 0.22f).sp
    }
    val textColor = if (value <= 4) TEXT_DARK else Color.White
    Text(
        text = value.toString(),
        color = textColor,
        fontSize = fontSize,
        fontWeight = FontWeight.Bold,
        textAlign = TextAlign.Center,
        maxLines = 1,
        modifier = if (glow) Modifier.semantics { contentDescription = "高亮方块 $value" } else Modifier,
    )
}

@Composable
private fun GainPop(gain: Int, x: Dp, y: Dp, cell: Dp, animKey: Int) {
    val anim = remember { Animatable(0f) }
    LaunchedEffect(animKey) {
        anim.snapTo(0f)
        anim.animateTo(1f, tween(620, easing = LinearEasing))
    }
    Box(
        modifier = Modifier
            .offset(x = x, y = y - 52.dp * anim.value)
            .size(cell)
            .graphicsLayer { alpha = (1f - anim.value).coerceIn(0f, 1f) },
        contentAlignment = Alignment.Center,
    ) {
        Text("+$gain", color = Color(0xFFF2B179), fontWeight = FontWeight.ExtraBold, fontSize = 22.sp)
    }
}

@Composable
private fun ScoreCard(label: String, value: Int, bumpKey: Int = 0, badge: Boolean = false) {
    val scale = remember { Animatable(1f) }
    LaunchedEffect(bumpKey) {
        if (bumpKey > 0) {
            scale.snapTo(1f)
            scale.animateTo(1.22f, tween(110))
            scale.animateTo(1f, tween(150))
        }
    }
    Box {
        Column(
            modifier = Modifier
                .graphicsLayer {
                    scaleX = scale.value
                    scaleY = scale.value
                }
                .clip(RoundedCornerShape(12.dp))
                .background(BOARD_BG)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(label, color = Color.White.copy(alpha = 0.85f), fontSize = 11.sp)
            Text(value.toString(), color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        }
        if (badge) {
            Text(
                "新纪录",
                color = Color.White,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 8.dp, y = (-8).dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color(0xFFF65E3B))
                    .padding(horizontal = 6.dp, vertical = 2.dp),
            )
        }
    }
}

@Composable
private fun DirectionButton(text: String, desc: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        modifier = modifier.height(48.dp).semantics { contentDescription = desc }.tactileClick(role = Role.Button, onClick = onClick),
    ) {
        Box(contentAlignment = Alignment.Center) { Text(text, fontSize = 20.sp, fontWeight = FontWeight.Bold) }
    }
}
