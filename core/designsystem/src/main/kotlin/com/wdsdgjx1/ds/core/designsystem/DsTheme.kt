package com.wdsdgjx1.ds.core.designsystem

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp

/** 统一圆角：卡片/按钮/弹窗均为大圆角（Material 3 Expressive 风格）。 */
private val DsShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun DsTheme(preset: ThemePreset, darkTheme: Boolean, content: @Composable () -> Unit) {
    // 以预设的 primary/secondary/background/surface 为基准派生容器、描边与文字色，
    // 避免剩下十几项回退到 Material 默认紫灰与预设不搭
    val scheme = if (darkTheme) {
        darkColorScheme(
            primary = preset.darkPrimary,
            onPrimary = Color(0xFF10131A),
            primaryContainer = lerp(preset.darkSurface, preset.darkPrimary, 0.28f),
            onPrimaryContainer = lerp(preset.darkPrimary, Color.White, 0.55f),
            secondary = preset.darkSecondary,
            onSecondary = Color(0xFF10131A),
            secondaryContainer = lerp(preset.darkSurface, preset.darkSecondary, 0.26f),
            onSecondaryContainer = lerp(preset.darkSecondary, Color.White, 0.55f),
            background = preset.darkBackground,
            onBackground = lerp(preset.darkSurface, Color.White, 0.92f),
            surface = preset.darkSurface,
            onSurface = lerp(preset.darkSurface, Color.White, 0.92f),
            surfaceVariant = lerp(preset.darkBackground, preset.darkPrimary, 0.10f),
            onSurfaceVariant = lerp(preset.darkSurface, Color.White, 0.72f),
            outline = lerp(preset.darkSurface, Color.White, 0.35f),
            outlineVariant = lerp(preset.darkSurface, Color.White, 0.18f),
            error = Color(0xFFFF8A80),
            onError = Color(0xFF2A0A0A),
        )
    } else {
        lightColorScheme(
            primary = preset.lightPrimary,
            onPrimary = Color.White,
            primaryContainer = lerp(preset.lightSurface, preset.lightPrimary, 0.16f),
            onPrimaryContainer = lerp(preset.lightPrimary, Color.Black, 0.35f),
            secondary = preset.lightSecondary,
            onSecondary = Color.White,
            secondaryContainer = lerp(preset.lightSurface, preset.lightSecondary, 0.18f),
            onSecondaryContainer = lerp(preset.lightSecondary, Color.Black, 0.35f),
            background = preset.lightBackground,
            onBackground = Color(0xFF1A1C1E),
            surface = preset.lightSurface,
            onSurface = Color(0xFF1A1C1E),
            surfaceVariant = lerp(preset.lightBackground, preset.lightPrimary, 0.08f),
            onSurfaceVariant = Color(0xFF44474E),
            outline = lerp(preset.lightSurface, Color.Black, 0.32f),
            outlineVariant = lerp(preset.lightSurface, Color.Black, 0.16f),
            error = Color(0xFFB3261E),
            onError = Color.White,
        )
    }
    MaterialTheme(colorScheme = scheme, shapes = DsShapes, content = content)
}
