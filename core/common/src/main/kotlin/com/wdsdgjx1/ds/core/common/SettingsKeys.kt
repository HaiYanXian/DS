package com.wdsdgjx1.ds.core.common

/** DataStore 键名集中定义（纯字符串，供 :core:data 映射为 Preferences.Key）。 */
object SettingsKeys {
    const val DISCLAIMER_ACCEPTED = "disclaimer_accepted"
    const val GATE_PASSED = "gate_passed"
    const val UPDATE_NOTES_SEEN_VERSION = "update_notes_seen_version"
    const val THEME_PRESET = "theme_preset"
    const val CUSTOM_PRIMARY = "custom_primary"
    const val DARK_MODE = "dark_mode"
    const val LOG_ENABLED = "log_enabled"
    const val ICON_ORDER_LOCKED = "icon_order_locked"
    const val RANDOM_ALBUM_ENABLED = "random_album_enabled"
    const val RANDOM_PHOTOS = "random_photos"
    const val OVERLAY_ENABLED = "overlay_enabled"
    const val RECOMMEND_ORDER = "recommend_order"
    const val FAB_ACTION = "fab_action"
    const val HOME_SUBTITLE = "home_subtitle"
    const val BACKGROUND_COLOR = "background_color"
    const val BACKGROUND_IMAGE = "background_image"
    const val MINI_PLAYER_COLLAPSED = "mini_player_collapsed"
    const val AI_API_BASE = "ai_api_base"
    const val AI_API_KEY = "ai_api_key"
    const val AI_MODEL = "ai_model"
    const val MCP_SERVERS = "mcp_servers"
    const val AI_CHAT_HISTORY = "ai_chat_history"

    val ALL: List<String> = listOf(
        DISCLAIMER_ACCEPTED, GATE_PASSED, UPDATE_NOTES_SEEN_VERSION,
        THEME_PRESET, CUSTOM_PRIMARY, DARK_MODE, LOG_ENABLED,
        ICON_ORDER_LOCKED, RANDOM_ALBUM_ENABLED, RANDOM_PHOTOS, OVERLAY_ENABLED, RECOMMEND_ORDER, FAB_ACTION, HOME_SUBTITLE,
        BACKGROUND_COLOR, BACKGROUND_IMAGE, MINI_PLAYER_COLLAPSED,
        AI_API_BASE, AI_API_KEY, AI_MODEL, MCP_SERVERS, AI_CHAT_HISTORY,
    )
}
