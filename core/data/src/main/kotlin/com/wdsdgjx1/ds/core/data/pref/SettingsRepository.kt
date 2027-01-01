package com.wdsdgjx1.ds.core.data.pref

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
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
    val themePreset: Flow<String> = ds.data.map { it[K_THEME] ?: "default" }
    /** 自定义主色（"#RRGGBB"），空串表示沿用预设主色。 */
    val customPrimary: Flow<String> = ds.data.map { it[K_CUSTOM_PRIMARY] ?: "" }
    /** 0 跟随系统 / 1 开 / 2 关 */
    val darkMode: Flow<Int> = ds.data.map { it[K_DARK] ?: 0 }
    val logEnabled: Flow<Boolean> = ds.data.map { it[K_LOG] ?: true }
    val iconOrderLocked: Flow<Boolean> = ds.data.map { it[K_LOCK] ?: false }
    val randomAlbumEnabled: Flow<Boolean> = ds.data.map { it[K_ALBUM] ?: false }
    /** 自定义随机照片（每行一个 URI）；空串表示未自定义，开启随机时改从相册抽。 */
    val randomPhotos: Flow<String> = ds.data.map { it[K_RANDOM_PHOTOS] ?: "" }
    /** 悬浮窗功能总开关（默认开）；关闭后桌面悬浮窗与桌宠都不可用。 */
    val overlayEnabled: Flow<Boolean> = ds.data.map { it[K_OVERLAY_ENABLED] ?: true }
    val recommendOrder: Flow<String> = ds.data.map { it[K_ORDER] ?: "" }
    val fabAction: Flow<String> = ds.data.map { it[K_FAB] ?: AppInfo.FAB_ACTION_TOOLS }
    val homeSubtitle: Flow<String> = ds.data.map { it[K_SUBTITLE] ?: AppInfo.DEFAULT_HOME_SUBTITLE }
    val backgroundColor: Flow<String> = ds.data.map { it[K_BG_COLOR] ?: "" }
    val backgroundImage: Flow<String> = ds.data.map { it[K_BG_IMAGE] ?: "" }
    val miniPlayerCollapsed: Flow<Boolean> = ds.data.map { it[K_MINI] ?: false }
    // AI 助手（MCP）：接口配置 / MCP 服务器列表 / 对话记录，全部只存本机
    val aiApiBase: Flow<String> = ds.data.map { it[K_AI_BASE] ?: "" }
    val aiApiKey: Flow<String> = ds.data.map { it[K_AI_KEY] ?: "" }
    val aiModel: Flow<String> = ds.data.map { it[K_AI_MODEL] ?: "" }
    val mcpServers: Flow<String> = ds.data.map { it[K_MCP] ?: "" }
    val aiChatHistory: Flow<String> = ds.data.map { it[K_AI_HISTORY] ?: "" }

    suspend fun setDisclaimerAccepted(value: Boolean) = ds.edit { it[K_DISCLAIMER] = value }
    suspend fun setGatePassed(value: Boolean) = ds.edit { it[K_GATE] = value }
    suspend fun setUpdateNotesSeenVersion(value: Int) = ds.edit { it[K_NOTES] = value }
    suspend fun setThemePreset(value: String) = ds.edit { it[K_THEME] = value }
    suspend fun setCustomPrimary(value: String) = ds.edit { it[K_CUSTOM_PRIMARY] = value }
    suspend fun setDarkMode(value: Int) = ds.edit { it[K_DARK] = value }
    suspend fun setLogEnabled(value: Boolean) = ds.edit { it[K_LOG] = value }
    suspend fun setIconOrderLocked(value: Boolean) = ds.edit { it[K_LOCK] = value }
    suspend fun setRandomAlbumEnabled(value: Boolean) = ds.edit { it[K_ALBUM] = value }
    suspend fun setRandomPhotos(value: String) = ds.edit { it[K_RANDOM_PHOTOS] = value }
    suspend fun setOverlayEnabled(value: Boolean) = ds.edit { it[K_OVERLAY_ENABLED] = value }
    suspend fun setRecommendOrder(value: String) = ds.edit { it[K_ORDER] = value }
    suspend fun setFabAction(value: String) = ds.edit { it[K_FAB] = value }
    suspend fun setHomeSubtitle(value: String) = ds.edit { it[K_SUBTITLE] = value }
    suspend fun setBackgroundColor(value: String) = ds.edit { it[K_BG_COLOR] = value }
    suspend fun setBackgroundImage(value: String) = ds.edit { it[K_BG_IMAGE] = value }
    suspend fun setMiniPlayerCollapsed(value: Boolean) = ds.edit { it[K_MINI] = value }
    suspend fun setAiApiBase(value: String) = ds.edit { it[K_AI_BASE] = value }
    suspend fun setAiApiKey(value: String) = ds.edit { it[K_AI_KEY] = value }
    suspend fun setAiModel(value: String) = ds.edit { it[K_AI_MODEL] = value }
    suspend fun setMcpServers(value: String) = ds.edit { it[K_MCP] = value }
    suspend fun setAiChatHistory(value: String) = ds.edit { it[K_AI_HISTORY] = value }

    companion object {
        private val K_DISCLAIMER = booleanPreferencesKey(SettingsKeys.DISCLAIMER_ACCEPTED)
        private val K_GATE = booleanPreferencesKey(SettingsKeys.GATE_PASSED)
        private val K_NOTES = intPreferencesKey(SettingsKeys.UPDATE_NOTES_SEEN_VERSION)
        private val K_THEME = stringPreferencesKey(SettingsKeys.THEME_PRESET)
        private val K_CUSTOM_PRIMARY = stringPreferencesKey(SettingsKeys.CUSTOM_PRIMARY)
        private val K_DARK = intPreferencesKey(SettingsKeys.DARK_MODE)
        private val K_LOG = booleanPreferencesKey(SettingsKeys.LOG_ENABLED)
        private val K_LOCK = booleanPreferencesKey(SettingsKeys.ICON_ORDER_LOCKED)
        private val K_ALBUM = booleanPreferencesKey(SettingsKeys.RANDOM_ALBUM_ENABLED)
        private val K_RANDOM_PHOTOS = stringPreferencesKey(SettingsKeys.RANDOM_PHOTOS)
        private val K_OVERLAY_ENABLED = booleanPreferencesKey(SettingsKeys.OVERLAY_ENABLED)
        private val K_ORDER = stringPreferencesKey(SettingsKeys.RECOMMEND_ORDER)
        private val K_FAB = stringPreferencesKey(SettingsKeys.FAB_ACTION)
        private val K_SUBTITLE = stringPreferencesKey(SettingsKeys.HOME_SUBTITLE)
        private val K_BG_COLOR = stringPreferencesKey(SettingsKeys.BACKGROUND_COLOR)
        private val K_BG_IMAGE = stringPreferencesKey(SettingsKeys.BACKGROUND_IMAGE)
        private val K_MINI = booleanPreferencesKey(SettingsKeys.MINI_PLAYER_COLLAPSED)
        private val K_AI_BASE = stringPreferencesKey(SettingsKeys.AI_API_BASE)
        private val K_AI_KEY = stringPreferencesKey(SettingsKeys.AI_API_KEY)
        private val K_AI_MODEL = stringPreferencesKey(SettingsKeys.AI_MODEL)
        private val K_MCP = stringPreferencesKey(SettingsKeys.MCP_SERVERS)
        private val K_AI_HISTORY = stringPreferencesKey(SettingsKeys.AI_CHAT_HISTORY)

        fun create(context: Context): SettingsRepository {
            val ds = PreferenceDataStoreFactory.create(
                produceFile = { context.applicationContext.preferencesDataStoreFile("ds_settings") },
            )
            return SettingsRepository(ds)
        }
    }
}
