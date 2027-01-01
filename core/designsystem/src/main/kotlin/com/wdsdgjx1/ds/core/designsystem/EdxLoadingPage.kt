package com.wdsdgjx1.ds.core.designsystem

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * EDXUI 调试加载页：
 * - 最底层：黑色等宽调试日志，可滚动，仅作为背景；
 * - 日志上叠一层浅色半透明覆盖层；
 * - 最上层：应用图标（上）+ 进度条（下）整体水平垂直居中，不随日志滚动。
 */
@Composable
fun EdxLoadingPage(
    lines: List<String>,
    progress: Float,
    modifier: Modifier = Modifier,
) {
    val primary = MaterialTheme.colorScheme.primary
    Box(modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        // 底层：EDXUI 调试日志
        val bgScroll = rememberScrollState()
        LaunchedEffect(lines.size) { bgScroll.scrollTo(bgScroll.maxValue) }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(bgScroll)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            lines.forEach { line ->
                Text(
                    text = line,
                    color = MaterialTheme.colorScheme.onBackground,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    lineHeight = 15.sp,
                )
            }
        }
        // 浅色半透明覆盖层（覆盖在日志之上，不拦截居中层）
        Box(modifier = Modifier.matchParentSize().background(MaterialTheme.colorScheme.background.copy(alpha = 0.62f)))
        // 居中层：图标在上、进度条在下，不随日志滚动
        Column(
            modifier = Modifier.align(Alignment.Center).width(220.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(88.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(primary),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    painter = painterResource(R.drawable.ic_ds_mark),
                    contentDescription = "DS 工具箱图标",
                    modifier = Modifier.size(64.dp),
                )
            }
            Spacer(Modifier.height(20.dp))
            LinearProgressIndicator(
                progress = { progress.coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                color = primary,
                trackColor = primary.copy(alpha = 0.18f),
            )
        }
    }
}
