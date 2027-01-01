package com.wdsdgjx1.ds.feature.games

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.wdsdgjx1.ds.core.data.db.GameArchiveEntity
import com.wdsdgjx1.ds.core.data.db.GameDao
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** 一个本地存档位（Room `game_archive`，可多个、非缓存）。 */
data class GameSlot(val id: Long, val summary: String, val savedAt: Long)

class GameSlotStore(val slots: List<GameSlot>, val reload: () -> Unit)

fun formatSlotTime(savedAt: Long): String =
    SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()).format(Date(savedAt))

@Composable
fun rememberGameSlots(dao: GameDao, gameType: String): GameSlotStore {
    val scope = rememberCoroutineScope()
    var slots by remember { mutableStateOf(emptyList<GameSlot>()) }
    val reload: () -> Unit = {
        scope.launch {
            slots = dao.archives(gameType).map { GameSlot(it.id, it.summary, it.savedAt) }
        }
    }
    LaunchedEffect(gameType) { reload() }
    return GameSlotStore(slots, reload)
}

suspend fun GameDao.addSlot(gameType: String, board: String, progress: Int, summary: String): Long =
    upsertArchive(GameArchiveEntity(gameType = gameType, board = board, progress = progress, summary = summary, savedAt = System.currentTimeMillis()))

suspend fun GameDao.slotEntity(gameType: String, id: Long): GameArchiveEntity? =
    archives(gameType).firstOrNull { it.id == id }
