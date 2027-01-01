package com.wdsdgjx1.ds.core.data.pref

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStoreFile
import com.wdsdgjx1.ds.core.common.AppInfo
import com.wdsdgjx1.ds.core.common.SettingsKeys
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** DataStore 唯一负责：应用偏好、自定义配置、首次启动标记、公告已读版本、崩溃提示标记。 */
class SettingsRepository(private val ds: DataStore<Preferences>) {

    val disclaimerAccepted: Flow<Boolean> = ds.data.map { it[K_DISCLAIMER] ?: false }
    val gatePassed: Flow<Boolean> = ds.data.map { it[K_GATE] ?: false }
    val updateNotesSeenVersion: Flow<Int> = ds.data.map { it[K_NOTES] ?: 0 }
    val crashPending: Flow<Boolean> = ds.data.map { it[K_CRASH] ?: false }
    val themePreset: Flow<String> = ds.data.map { it[K_THEME] ?: "default" }
    /** 0 跟随系统 / 1 开 / 2 关 */
    val darkMode: Flow<Int> = ds.data.map { it[K_DARK] ?: 0 }
    val languageMode: Flow<String> = ds.data.map { it[K_LANG] ?: "system" }
    val fontSizeScale: Flow<Float> = ds.data.map { it[K_FONT] ?: 1f }
    val logEnabled: Flow<Boolean> = ds.data.map { it[K_LOG] ?: true }
    val gridColumns: Flow<Int> = ds.data.map { it[K_GRID] ?: 4 }
    val iconOrderLocked: Flow<Boolean> = ds.data.map { it[K_LOCK] ?: false }
    val randomAlbumEnabled: Flow<Boolean> = ds.data.map { it[K_ALBUM] ?: false }
    val recommendOrder: Flow<String> = ds.data.map { it[K_ORDER] ?: "" }
    val fabAction: Flow<String> = ds.data.map { it[K_FAB] ?: AppInfo.FAB_ACTION_TOOLS }
    val homeSubtitle: Flow<String> = ds.data.map { it[K_SUBTITLE] ?: AppInfo.DEFAULT_HOME_SUBTITLE }
    val backgroundColor: Flow<String> = ds.data.map { it[K_BG_COLOR] ?: "" }
    val backgroundImage: Flow<String> = ds.data.map { it[K_BG_IMAGE] ?: "" }
    val miniPlayerCollapsed: Flow<Boolean> = ds.data.map { it[K_MINI] ?: false }

    suspend fun setDisclaimerAccepted(value: Boolean) = ds.edit { it[K_DISCLAIMER] = value }
    suspend fun setGatePassed(value: Boolean) = ds.edit { it[K_GATE] = value }
    suspend fun setUpdateNotesSeenVersion(value: Int) = ds.edit { it[K_NOTES] = value }
    suspend fun setCrashPending(value: Boolean) = ds.edit { it[K_CRASH] = value }
    suspend fun setThemePreset(value: String) = ds.edit { it[K_THEME] = value }
    suspend fun setDarkMode(value: Int) = ds.edit { it[K_DARK] = value }
    suspend fun setLanguageMode(value: String) = ds.edit { it[K_LANG] = value }
    suspend fun setFontSizeScale(value: Float) = ds.edit { it[K_FONT] = value }
    suspend fun setLogEnabled(value: Boolean) = ds.edit { it[K_LOG] = value }
    suspend fun setGridColumns(value: Int) = ds.edit { it[K_GRID] = value }
    suspend fun setIconOrderLocked(value: Boolean) = ds.edit { it[K_LOCK] = value }
    suspend fun setRandomAlbumEnabled(value: Boolean) = ds.edit { it[K_ALBUM] = value }
    suspend fun setRecommendOrder(value: String) = ds.edit { it[K_ORDER] = value }
    suspend fun setFabAction(value: String) = ds.edit { it[K_FAB] = value }
    suspend fun setHomeSubtitle(value: String) = ds.edit { it[K_SUBTITLE] = value }
    suspend fun setBackgroundColor(value: String) = ds.edit { it[K_BG_COLOR] = value }
    suspend fun setBackgroundImage(value: String) = ds.edit { it[K_BG_IMAGE] = value }
    suspend fun setMiniPlayerCollapsed(value: Boolean) = ds.edit { it[K_MINI] = value }

    suspend fun resetToDefaults() = ds.edit { it.clear() }

    companion object {
        private val K_DISCLAIMER = booleanPreferencesKey(SettingsKeys.DISCLAIMER_ACCEPTED)
        private val K_GATE = booleanPreferencesKey(SettingsKeys.GATE_PASSED)
        private val K_NOTES = intPreferencesKey(SettingsKeys.UPDATE_NOTES_SEEN_VERSION)
        private val K_CRASH = booleanPreferencesKey(SettingsKeys.CRASH_PENDING)
        private val K_THEME = stringPreferencesKey(SettingsKeys.THEME_PRESET)
        private val K_DARK = intPreferencesKey(SettingsKeys.DARK_MODE)
        private val K_LANG = stringPreferencesKey(SettingsKeys.LANGUAGE_MODE)
        private val K_FONT = floatPreferencesKey(SettingsKeys.FONT_SCALE)
        private val K_LOG = booleanPreferencesKey(SettingsKeys.LOG_ENABLED)
        private val K_GRID = intPreferencesKey(SettingsKeys.GRID_COLUMNS)
        private val K_LOCK = booleanPreferencesKey(SettingsKeys.ICON_ORDER_LOCKED)
        private val K_ALBUM = booleanPreferencesKey(SettingsKeys.RANDOM_ALBUM_ENABLED)
        private val K_ORDER = stringPreferencesKey(SettingsKeys.RECOMMEND_ORDER)
        private val K_FAB = stringPreferencesKey(SettingsKeys.FAB_ACTION)
        private val K_SUBTITLE = stringPreferencesKey(SettingsKeys.HOME_SUBTITLE)
        private val K_BG_COLOR = stringPreferencesKey(SettingsKeys.BACKGROUND_COLOR)
        private val K_BG_IMAGE = stringPreferencesKey(SettingsKeys.BACKGROUND_IMAGE)
        private val K_MINI = booleanPreferencesKey(SettingsKeys.MINI_PLAYER_COLLAPSED)

        fun create(context: Context): SettingsRepository {
            val ds = PreferenceDataStoreFactory.create(
                produceFile = { context.applicationContext.preferencesDataStoreFile("ds_settings") },
            )
            return SettingsRepository(ds)
        }
    }
}
