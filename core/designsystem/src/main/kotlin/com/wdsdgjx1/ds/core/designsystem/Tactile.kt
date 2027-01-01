package com.wdsdgjx1.ds.core.designsystem

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role

/** 轻触反馈（系统触觉）：按钮、卡片、棋盘落子等交互统一调用。 */
@Composable
fun rememberTickHaptic(): () -> Unit {
    val haptics = LocalHapticFeedback.current
    return { haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove) }
}

/** 重触反馈（系统触觉）：确认、胜利、错误提示等。 */
@Composable
fun rememberTapHaptic(): () -> Unit {
    val haptics = LocalHapticFeedback.current
    return { haptics.performHapticFeedback(HapticFeedbackType.LongPress) }
}

/**
 * 带按压回弹动画 + 触觉反馈的点击修饰符（参考 Material 3 Expressive / InstallerX Revived 的触感风格）。
 * 保留 Material 涟漪（使用 LocalIndication），不改变原有可访问性角色。
 */
@Composable
fun Modifier.tactileClick(
    enabled: Boolean = true,
    role: Role? = null,
    pressedScale: Float = 0.96f,
    haptic: Boolean = true,
    onClick: () -> Unit,
): Modifier {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val tick = rememberTickHaptic()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) pressedScale else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 900f),
        label = "tactileScale",
    )
    val indication = LocalIndication.current
    return this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(
            interactionSource = interaction,
            indication = indication,
            enabled = enabled,
            role = role,
            onClick = {
                if (haptic) tick()
                onClick()
            },
        )
}
