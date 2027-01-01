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
fun DsTheme(
    preset: ThemePreset,
    darkTheme: Boolean,
    customPrimaryHex: String = "",
    content: @Composable () -> Unit,
) {
    // 自定义主色只覆盖 primary（次色/背景仍用预设）；没设或格式不对时原样用预设
    val p = ThemePresets.withCustomPrimary(preset, customPrimaryHex)
    // 以预设的 primary/secondary/background/surface 为基准派生容器、描边与文字色，
    // 避免剩下十几项回退到 Material 默认紫灰与预设不搭
    val scheme = if (darkTheme) {
        darkColorScheme(
            primary = p.darkPrimary,
            onPrimary = Color(0xFF10131A),
            primaryContainer = lerp(p.darkSurface, p.darkPrimary, 0.28f),
            onPrimaryContainer = lerp(p.darkPrimary, Color.White, 0.55f),
            secondary = p.darkSecondary,
            onSecondary = Color(0xFF10131A),
            secondaryContainer = lerp(p.darkSurface, p.darkSecondary, 0.26f),
            onSecondaryContainer = lerp(p.darkSecondary, Color.White, 0.55f),
            background = p.darkBackground,
            onBackground = lerp(p.darkSurface, Color.White, 0.92f),
            surface = p.darkSurface,
            onSurface = lerp(p.darkSurface, Color.White, 0.92f),
            surfaceVariant = lerp(p.darkBackground, p.darkPrimary, 0.10f),
            onSurfaceVariant = lerp(p.darkSurface, Color.White, 0.72f),
            outline = lerp(p.darkSurface, Color.White, 0.35f),
            outlineVariant = lerp(p.darkSurface, Color.White, 0.18f),
            error = Color(0xFFFF8A80),
            onError = Color(0xFF2A0A0A),
        )
    } else {
        lightColorScheme(
            primary = p.lightPrimary,
            onPrimary = Color.White,
            primaryContainer = lerp(p.lightSurface, p.lightPrimary, 0.16f),
            onPrimaryContainer = lerp(p.lightPrimary, Color.Black, 0.35f),
            secondary = p.lightSecondary,
            onSecondary = Color.White,
            secondaryContainer = lerp(p.lightSurface, p.lightSecondary, 0.18f),
            onSecondaryContainer = lerp(p.lightSecondary, Color.Black, 0.35f),
            background = p.lightBackground,
            onBackground = Color(0xFF1A1C1E),
            surface = p.lightSurface,
            onSurface = Color(0xFF1A1C1E),
            surfaceVariant = lerp(p.lightBackground, p.lightPrimary, 0.08f),
            onSurfaceVariant = Color(0xFF44474E),
            outline = lerp(p.lightSurface, Color.Black, 0.32f),
            outlineVariant = lerp(p.lightSurface, Color.Black, 0.16f),
            error = Color(0xFFB3261E),
            onError = Color.White,
        )
    }
    MaterialTheme(colorScheme = scheme, shapes = DsShapes, content = content)
}
