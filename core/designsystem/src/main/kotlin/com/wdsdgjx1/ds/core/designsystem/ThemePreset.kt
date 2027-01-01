package com.wdsdgjx1.ds.core.designsystem

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

data class ThemePreset(
    val id: String,
    val nameZh: String,
    val nameEn: String,
    val lightPrimary: Color,
    val lightSecondary: Color,
    val lightBackground: Color,
    val lightSurface: Color,
    val darkPrimary: Color,
    val darkSecondary: Color,
    val darkBackground: Color,
    val darkSurface: Color,
)

/** 8 套预设主题（可在自定义分区切换）。 */
object ThemePresets {
    val default = ThemePreset(
        id = "default", nameZh = "蓝粉白", nameEn = "Blue Pink",
        lightPrimary = Color(0xFF3B6EF5), lightSecondary = Color(0xFFF06AA6),
        lightBackground = Color(0xFFF7F9FF), lightSurface = Color(0xFFFFFFFF),
        darkPrimary = Color(0xFF7FA2FF), darkSecondary = Color(0xFFFF9AC5),
        darkBackground = Color(0xFF101220), darkSurface = Color(0xFF1A1D2B),
    )
    val mint = ThemePreset(
        id = "mint", nameZh = "薄荷", nameEn = "Mint",
        lightPrimary = Color(0xFF12A594), lightSecondary = Color(0xFF5CC9B8),
        lightBackground = Color(0xFFF3FBF9), lightSurface = Color(0xFFFFFFFF),
        darkPrimary = Color(0xFF58D3C1), darkSecondary = Color(0xFF8BE6D8),
        darkBackground = Color(0xFF0C1614), darkSurface = Color(0xFF16231F),
    )
    val sunset = ThemePreset(
        id = "sunset", nameZh = "落日橙", nameEn = "Sunset",
        lightPrimary = Color(0xFFE8590C), lightSecondary = Color(0xFFF59F00),
        lightBackground = Color(0xFFFFF8F1), lightSurface = Color(0xFFFFFFFF),
        darkPrimary = Color(0xFFFFA94D), darkSecondary = Color(0xFFFFD43B),
        darkBackground = Color(0xFF1A120B), darkSurface = Color(0xFF261B12),
    )
    val ocean = ThemePreset(
        id = "ocean", nameZh = "海洋", nameEn = "Ocean",
        lightPrimary = Color(0xFF1C7ED6), lightSecondary = Color(0xFF22B8CF),
        lightBackground = Color(0xFFF1F7FD), lightSurface = Color(0xFFFFFFFF),
        darkPrimary = Color(0xFF74C0FC), darkSecondary = Color(0xFF66D9E8),
        darkBackground = Color(0xFF0B1420), darkSurface = Color(0xFF14202F),
    )
    val sakura = ThemePreset(
        id = "sakura", nameZh = "樱粉", nameEn = "Sakura",
        lightPrimary = Color(0xFFD6336C), lightSecondary = Color(0xFFF783AC),
        lightBackground = Color(0xFFFFF5F8), lightSurface = Color(0xFFFFFFFF),
        darkPrimary = Color(0xFFFFA8C5), darkSecondary = Color(0xFFFFC9DB),
        darkBackground = Color(0xFF1A1014), darkSurface = Color(0xFF26171C),
    )
    val forest = ThemePreset(
        id = "forest", nameZh = "墨绿", nameEn = "Forest",
        lightPrimary = Color(0xFF2B8A3E), lightSecondary = Color(0xFF74B816),
        lightBackground = Color(0xFFF4FAF4), lightSurface = Color(0xFFFFFFFF),
        darkPrimary = Color(0xFF8CE99A), darkSecondary = Color(0xFFC0EB75),
        darkBackground = Color(0xFF0E1710), darkSurface = Color(0xFF17241A),
    )
    val violet = ThemePreset(
        id = "violet", nameZh = "紫夜", nameEn = "Violet",
        lightPrimary = Color(0xFF6741D9), lightSecondary = Color(0xFFB197FC),
        lightBackground = Color(0xFFF7F4FF), lightSurface = Color(0xFFFFFFFF),
        darkPrimary = Color(0xFFB197FC), darkSecondary = Color(0xFFD0BFFF),
        darkBackground = Color(0xFF120E1F), darkSurface = Color(0xFF1D1730),
    )
    val graphite = ThemePreset(
        id = "graphite", nameZh = "石墨", nameEn = "Graphite",
        lightPrimary = Color(0xFF495057), lightSecondary = Color(0xFF868E96),
        lightBackground = Color(0xFFF6F7F8), lightSurface = Color(0xFFFFFFFF),
        darkPrimary = Color(0xFFCED4DA), darkSecondary = Color(0xFFADB5BD),
        darkBackground = Color(0xFF121315), darkSurface = Color(0xFF1D1F22),
    )

    val all: List<ThemePreset> = listOf(default, mint, sunset, ocean, sakura, forest, violet, graphite)

    fun byId(id: String): ThemePreset = all.firstOrNull { it.id == id } ?: default

    /** 自定义主色可选色板（选中后覆盖预设的主色，次色与背景不变）。 */
    val customPrimaryChoices: List<Pair<String, String>> = listOf(
        "#E03131" to "红",
        "#F06595" to "粉",
        "#7950F2" to "紫",
        "#3B6EF5" to "蓝",
        "#0C8599" to "青",
        "#12A594" to "绿松",
        "#2B8A3E" to "绿",
        "#E8590C" to "橙",
        "#F59F00" to "黄",
        "#495057" to "灰",
    )

    /**
     * 把自定义主色套到预设上：亮色直接用，深色提亮 35% 保证暗底可读；
     * 传空或格式不对则返回原预设（不报错、不影响已有配置）。
     */
    fun withCustomPrimary(preset: ThemePreset, customPrimaryHex: String): ThemePreset {
        val color = HexColors.parse(customPrimaryHex) ?: return preset
        return preset.copy(
            lightPrimary = color,
            darkPrimary = lerp(color, Color.White, 0.35f),
        )
    }
}
