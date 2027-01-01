package com.wdsdgjx1.ds.feature.games

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wdsdgjx1.ds.core.data.db.GameDao
import com.wdsdgjx1.ds.core.designsystem.tactileClick
import com.wdsdgjx1.ds.core.data.db.GameSaveEntity
import com.wdsdgjx1.ds.feature.games.domain.SudokuGenerator
import com.wdsdgjx1.ds.feature.games.domain.SudokuRules
import com.wdsdgjx1.ds.feature.games.domain.SudokuSave
import kotlinx.coroutines.launch
import kotlin.random.Random

private const val SUDOKU_TYPE = "sudoku"

@Composable
fun SudokuScreen(dao: GameDao, onBack: () -> Unit) {
    val scope = rememberCoroutineScope()
    var givens by remember { mutableStateOf(List(81) { 0 }) }
    var solution by remember { mutableStateOf(List(81) { 0 }) }
    val user = remember { mutableStateListOf<Int>().also { it.addAll(List(81) { 0 }) } }
    var selected by remember { mutableStateOf<Int?>(null) }
    var difficulty by remember { mutableIntStateOf(2) }
    var loading by remember { mutableStateOf(true) }
    var message by remember { mutableStateOf<String?>(null) }
    var tick by remember { mutableStateOf(0) }
    var started by remember { mutableStateOf(false) }
    var savedState by remember { mutableStateOf<String?>(null) }
    var savedInfo by remember { mutableStateOf<String?>(null) }

    fun levelName(d: Int): String = when (d) { 1 -> "简单"; 2 -> "中等"; 3 -> "困难"; else -> "中等" }

    fun currentCells(): List<Int> = List(81) { i -> if (givens[i] != 0) givens[i] else user[i] }

    fun persist() {
        if (givens.none { it != 0 }) return
        val filled = currentCells().count { it != 0 }
        if (SudokuRules.isComplete(currentCells())) {
            GameSaveWriter.clear(dao, SUDOKU_TYPE)
        } else {
            GameSaveWriter.save(
                dao = dao,
                save = GameSaveEntity(
                    gameType = SUDOKU_TYPE,
                    board = SudokuSave.encode(difficulty, givens, user.toList(), solution),
                    progress = filled,
                    savedAt = System.currentTimeMillis(),
                ),
                throttle = false,
            )
        }
    }

    LaunchedEffect(Unit) {
        val s = dao.save(SUDOKU_TYPE)
        savedState = s?.board
        savedInfo = s?.board?.let { SudokuSave.decode(it) }?.let { d ->
            val filled = List(81) { i -> if (d.givens[i] != 0) d.givens[i] else d.user[i] }.count { it != 0 }
            "${levelName(d.difficulty)} · 已填 $filled/81"
        }
    }

    fun newGame(d: Int) {
        loading = true
        message = null
        selected = null
        scope.launch {
            val p = SudokuGenerator.generate(d, Random.Default)
            givens = p.givens
            solution = p.solution
            for (i in 0 until 81) user[i] = 0
            loading = false
            tick++
            persist()
        }
    }

    fun backToGate() {
        val filled = currentCells().count { it != 0 }
        savedState = if (givens.any { it != 0 }) SudokuSave.encode(difficulty, givens, user.toList(), solution) else null
        savedInfo = savedState?.let { "${levelName(difficulty)} · 已填 $filled/81" }
        started = false
    }

    fun restoreFrom(state: String): Boolean {
        val d = SudokuSave.decode(state) ?: return false
        difficulty = d.difficulty
        givens = d.givens
        solution = d.solution
        for (i in 0 until 81) user[i] = d.user[i]
        selected = null
        message = null
        loading = false
        tick++
        started = true
        return true
    }

    val slotStore = rememberGameSlots(dao, SUDOKU_TYPE)

    if (!started) {
        GameStartGate(
            title = "数独",
            subtitle = "选择难度生成新题，或打开上次存档继续填。",
            optionLabel = "选择难度",
            options = listOf("简单", "中等", "困难"),
            selected = difficulty - 1,
            onSelect = { difficulty = it + 1 },
            saveSummary = savedInfo,
            onContinue = { savedState?.let { restoreFrom(it) } },
            onStartNew = {
                started = true
                newGame(difficulty)
            },
            onBack = onBack,
            slots = slotStore.slots,
            canSaveSlot = savedState != null,
            onSaveSlot = {
                val state = savedState
                if (state != null) {
                    val filled = currentCells().count { it != 0 }
                    scope.launch {
                        dao.addSlot(SUDOKU_TYPE, state, filled, "数独 · ${savedInfo ?: "已保存进度"}")
                        slotStore.reload()
                    }
                }
            },
            onLoadSlot = { id ->
                scope.launch {
                    val e = dao.slotEntity(id)
                    if (e != null) {
                        savedState = e.board
                        if (restoreFrom(e.board)) {
                            val filled = currentCells().count { it != 0 }
                            savedInfo = "${levelName(difficulty)} · 已填 $filled/81"
                        }
                    }
                    slotStore.reload()
                }
            },
            onDeleteSlot = { id -> scope.launch { dao.deleteArchive(id); slotStore.reload() } },
        )
        return
    }

    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        GameTopBar(title = "数独", onBack = onBack)
        tick
        val cells = currentCells()
        val conflicts = if (loading) emptySet() else SudokuRules.conflicts(cells)

        Text(
            "难度：${levelName(difficulty)}（已自动存档）",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
        )
        if (loading) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("生成中…（回溯在后台线程，可取消）") }
            return@Column
        }
        message?.let {
            Text(it, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 14.dp, vertical = 2.dp))
        }

        BoxWithConstraints(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 4.dp),
        ) {
            val cell = maxWidth / 9
            Column(modifier = Modifier.fillMaxWidth().aspectRatio(1f).background(MaterialTheme.colorScheme.surface)) {
                for (r in 0 until 9) {
                    Row {
                        for (c in 0 until 9) {
                            val i = r * 9 + c
                            val v = cells[i]
                            val isGiven = givens[i] != 0
                            val conflict = i in conflicts
                            val bg = when {
                                selected == i -> MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
                                conflict -> Color(0xFFFFE3E3)
                                isGiven -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                                else -> MaterialTheme.colorScheme.surface
                            }
                            val borderColor = MaterialTheme.colorScheme.outline.copy(alpha = if (c % 3 == 0 || r % 3 == 0) 0.65f else 0.18f)
                            Box(
                                modifier = Modifier
                                    .size(cell)
                                    .background(bg)
                                    .border((if (c % 3 == 0 || r % 3 == 0) 1.2.dp else 0.5.dp), borderColor)
                                    .tactileClick(enabled = !isGiven, pressedScale = 0.92f, role = Role.Button) { selected = i },
                                contentAlignment = Alignment.Center,
                            ) {
                                if (v != 0) {
                                    Text(
                                        text = v.toString(),
                                        fontSize = 18.sp,
                                        fontWeight = if (isGiven) FontWeight.Bold else FontWeight.Normal,
                                        color = if (conflict) Color(0xFFC92A2A) else MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            for (d in 1..9) {
                OutlinedButton(
                    onClick = {
                        val s = selected
                        if (s != null && givens[s] == 0) {
                            user[s] = if (user[s] == d) 0 else d
                            val now = currentCells()
                            message = when {
                                SudokuRules.isComplete(now) -> "已完成，全部正确！"
                                now.any { it == 0 } -> null
                                else -> "还有填错，检查红字格"
                            }
                            tick++
                            persist()
                        }
                    },
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 0.dp, vertical = 8.dp),
                    modifier = Modifier.weight(1f),
                ) { Text(d.toString(), fontSize = 14.sp) }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedButton(
                onClick = {
                    val idx = SudokuRules.hintIndex(givens, user, solution)
                    if (idx != null) {
                        user[idx] = solution[idx]
                        selected = idx
                        message = "已提示第 ${idx / 9 + 1} 行第 ${idx % 9 + 1} 列"
                        tick++
                        persist()
                    } else {
                        message = "已全部填入正确"
                    }
                },
                modifier = Modifier.weight(1f),
            ) { Text("提示") }
            OutlinedButton(
                onClick = {
                    for (i in 0 until 81) user[i] = 0
                    selected = null
                    message = "已重置到初始题目"
                    tick++
                    persist()
                },
                modifier = Modifier.weight(1f),
            ) { Text("重置") }
            Button(onClick = { backToGate() }, modifier = Modifier.weight(1f)) { Text("新游戏") }
        }
    }
}
