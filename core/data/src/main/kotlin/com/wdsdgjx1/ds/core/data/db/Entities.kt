package com.wdsdgjx1.ds.core.data.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** 1. 每日一言同日缓存 */
@Entity(tableName = "quote_cache")
data class QuoteCacheEntity(
    @PrimaryKey val date: String,
    val content: String,
    val source: String,
    val shown: Boolean = false,
)

/** 2. 自定义每日一言 */
@Entity(tableName = "quote_custom")
data class QuoteCustomEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val content: String,
    val createdAt: Long,
)

/** 3. 倒数日 */
@Entity(tableName = "countdown_event", indices = [Index("targetDate")])
data class CountdownEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val targetDate: Long,
    val remindEnabled: Boolean = false,
    val remindLeadDays: Int = 0,
)

/** 4. 游戏最高分 */
@Entity(tableName = "game_highscore")
data class GameHighscoreEntity(
    @PrimaryKey val gameType: String,
    val highScore: Int,
    val updatedAt: Long,
)

/** 5. 游戏存档 */
@Entity(tableName = "game_save", indices = [Index(value = ["gameType"], unique = true)])
data class GameSaveEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val gameType: String,
    val board: String,
    val progress: Int = 0,
    val savedAt: Long,
)

/** 6. Token 用量（仅本应用 AI API 调用） */
@Entity(tableName = "token_usage", indices = [Index("timestamp")])
data class TokenUsageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val inputTokens: Int,
    val outputTokens: Int,
    val cacheTokens: Int,
    val model: String,
    val timestamp: Long,
)

/** 7. 音乐播放状态（单行） */
@Entity(tableName = "music_state")
data class MusicStateEntity(
    @PrimaryKey val id: Int = 1,
    val playlistUri: String? = null,
    val currentIndex: Int = 0,
    val positionMs: Long = 0,
    val isPlaying: Boolean = false,
)

/** 8. 悬浮窗位置与尺寸（单行；width/height 为展开态尺寸，collapsed 为收起态） */
@Entity(tableName = "overlay_position")
data class OverlayPositionEntity(
    @PrimaryKey val id: Int = 1,
    val x: Int = 0,
    val y: Int = 0,
    val edge: String = "left",
    val width: Int = 0,
    val height: Int = 0,
    val alpha: Float = 1f,
    val collapsed: Boolean = false,
)

/** 9. 游戏多存档位（本地持久化，同一游戏可保存多个，不参与缓存清理） */
@Entity(tableName = "game_archive", indices = [Index("gameType")])
data class GameArchiveEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val gameType: String,
    val board: String,
    val progress: Int = 0,
    val summary: String,
    val savedAt: Long,
)
