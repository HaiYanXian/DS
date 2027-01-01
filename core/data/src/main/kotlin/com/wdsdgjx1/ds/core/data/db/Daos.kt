package com.wdsdgjx1.ds.core.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface QuoteCacheDao {
    @Query("SELECT * FROM quote_cache WHERE date = :date LIMIT 1")
    suspend fun getByDate(date: String): QuoteCacheEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: QuoteCacheEntity)

    @Query("DELETE FROM quote_cache")
    suspend fun clear()
}

@Dao
interface QuoteCustomDao {
    @Query("SELECT * FROM quote_custom ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<QuoteCustomEntity>>

    @Query("SELECT * FROM quote_custom ORDER BY createdAt DESC")
    suspend fun all(): List<QuoteCustomEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: QuoteCustomEntity): Long

    @Query("DELETE FROM quote_custom WHERE id = :id")
    suspend fun delete(id: Long)
}

@Dao
interface CountdownDao {
    @Query("SELECT * FROM countdown_event ORDER BY targetDate ASC")
    fun observeAll(): Flow<List<CountdownEventEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: CountdownEventEntity): Long

    @Query("DELETE FROM countdown_event WHERE id = :id")
    suspend fun delete(id: Long)
}

@Dao
interface GameDao {
    @Query("SELECT * FROM game_highscore WHERE gameType = :gameType LIMIT 1")
    suspend fun highscore(gameType: String): GameHighscoreEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHighscore(entity: GameHighscoreEntity)

    @Query("SELECT * FROM game_save WHERE gameType = :gameType LIMIT 1")
    suspend fun save(gameType: String): GameSaveEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSave(entity: GameSaveEntity)

    @Query("DELETE FROM game_save WHERE gameType = :gameType")
    suspend fun clearSave(gameType: String)

    @Query("SELECT * FROM game_archive WHERE gameType = :gameType ORDER BY savedAt DESC")
    suspend fun archives(gameType: String): List<GameArchiveEntity>

    @Query("SELECT * FROM game_archive WHERE id = :id LIMIT 1")
    suspend fun archiveById(id: Long): GameArchiveEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertArchive(entity: GameArchiveEntity): Long

    @Query("DELETE FROM game_archive WHERE id = :id")
    suspend fun deleteArchive(id: Long)
}

@Dao
interface TokenUsageDao {
    @Query("SELECT * FROM token_usage ORDER BY timestamp DESC LIMIT :limit")
    fun observeRecent(limit: Int = 100): Flow<List<TokenUsageEntity>>

    @Insert
    suspend fun insert(entity: TokenUsageEntity)

    @Query("SELECT COALESCE(SUM(inputTokens + outputTokens + cacheTokens), 0) FROM token_usage")
    suspend fun totalTokens(): Int
}

@Dao
interface MusicStateDao {
    @Query("SELECT * FROM music_state WHERE id = 1 LIMIT 1")
    suspend fun get(): MusicStateEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: MusicStateEntity)
}

@Dao
interface OverlayDao {
    @Query("SELECT * FROM overlay_position WHERE id = 1 LIMIT 1")
    suspend fun get(): OverlayPositionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: OverlayPositionEntity)
}
