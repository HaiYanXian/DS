package com.wdsdgjx1.ds.feature.games

import com.wdsdgjx1.ds.core.common.AppLog
import com.wdsdgjx1.ds.core.data.db.GameDao
import com.wdsdgjx1.ds.core.data.db.GameHighscoreEntity
import com.wdsdgjx1.ds.core.data.db.GameSaveEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch

/**
 * 小游戏存档 / 最高分的唯一落库入口。
 *
 * - **串行**：所有写操作进同一条 FIFO 队列，由单一协程顺序执行；`persist()` 后紧跟的 `clear()`
 *   一定排在它后面，不会出现「刚清完又被旧协程写回存档」。
 * - **不随页面销毁丢写**：队列跑在进程级 scope 上，页面 `rememberCoroutineScope()` 被取消后排队中的写入仍会落库。
 * - **节流**：`throttle = true` 时同一游戏 [MIN_INTERVAL_MS] 内最多写一次存档；最高分与 `clear` 不受节流影响，
 *   退出 / 暂停 / 游戏结束用 `throttle = false` 强制写。
 */
object GameSaveWriter {
    const val MIN_INTERVAL_MS = 3_000L

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val queue = Channel<suspend () -> Unit>(Channel.UNLIMITED)
    private val lastWriteAt = HashMap<String, Long>()

    init {
        scope.launch {
            for (task in queue) {
                runCatching { task() }.onFailure { AppLog.e(TAG, "存档写入失败", it) }
            }
        }
    }

    /**
     * 写入存档与（或）最高分。两者均可为 null。
     * 返回是否真的入队（被节流跳过时返回 false）。
     */
    @Synchronized
    fun save(
        dao: GameDao,
        save: GameSaveEntity?,
        highscore: GameHighscoreEntity? = null,
        throttle: Boolean = false,
    ): Boolean {
        val key = save?.gameType ?: highscore?.gameType ?: return false
        val now = System.currentTimeMillis()
        val last = lastWriteAt[key] ?: 0L
        val allowSave = save != null && (!throttle || now - last >= MIN_INTERVAL_MS)
        if (!allowSave && highscore == null) return false
        lastWriteAt[key] = now
        queue.trySend {
            if (allowSave) dao.upsertSave(save!!)
            if (highscore != null) dao.upsertHighscore(highscore)
        }
        return true
    }

    /** 清存档；同样进 FIFO 队列，保证排在之前的 save 之后。 */
    @Synchronized
    fun clear(dao: GameDao, gameType: String) {
        lastWriteAt[gameType] = 0L
        queue.trySend { dao.clearSave(gameType) }
    }

    private const val TAG = "GameSave"
}
