package com.wdsdgjx1.ds.core.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        QuoteCacheEntity::class,
        QuoteCustomEntity::class,
        CountdownEventEntity::class,
        GameHighscoreEntity::class,
        GameSaveEntity::class,
        TokenUsageEntity::class,
        MusicStateEntity::class,
        OverlayPositionEntity::class,
        GameArchiveEntity::class,
    ],
    version = 3,
    exportSchema = true,
)
abstract class DsDatabase : RoomDatabase() {
    abstract fun quoteCacheDao(): QuoteCacheDao
    abstract fun quoteCustomDao(): QuoteCustomDao
    abstract fun countdownDao(): CountdownDao
    abstract fun gameDao(): GameDao
    abstract fun tokenUsageDao(): TokenUsageDao
    abstract fun musicStateDao(): MusicStateDao
    abstract fun overlayDao(): OverlayDao

    companion object {
        /** v1 -> v2：新增多存档位表（不破坏旧数据）。 */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `game_archive` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`gameType` TEXT NOT NULL, `board` TEXT NOT NULL, " +
                        "`progress` INTEGER NOT NULL, `summary` TEXT NOT NULL, `savedAt` INTEGER NOT NULL)",
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_game_archive_gameType` ON `game_archive` (`gameType`)")
            }
        }

        /** v2 -> v3：悬浮窗记录新增收起/展开标记。 */
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `overlay_position` ADD COLUMN `collapsed` INTEGER NOT NULL DEFAULT 0")
            }
        }

        fun create(context: Context): DsDatabase =
            Room.databaseBuilder(context.applicationContext, DsDatabase::class.java, "ds.db")
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                .build()
    }
}
