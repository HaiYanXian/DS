package com.wdsdgjx1.ds.core.designsystem

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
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
    val scheme = if (darkTheme) {
        darkColorScheme(
            primary = preset.darkPrimary,
            secondary = preset.darkSecondary,
            background = preset.darkBackground,
            surface = preset.darkSurface,
        )
    } else {
        lightColorScheme(
            primary = preset.lightPrimary,
            secondary = preset.lightSecondary,
            background = preset.lightBackground,
            surface = preset.lightSurface,
        )
    }
    MaterialTheme(colorScheme = scheme, shapes = DsShapes, content = content)
}
