package com.wdsdgjx1.ds.feature.home

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.wdsdgjx1.ds.core.common.AppInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt
import android.content.Context

/** 卡片装饰色板（固定柔和色，不随主题预设变）。 */
private val AccentPalette: List<Color> = listOf(
    Color(0xFF3B6EF5), Color(0xFFF06AA6), Color(0xFF12A594), Color(0xFFE8590C),
    Color(0xFF6741D9), Color(0xFF2B8A3E), Color(0xFF1C7ED6), Color(0xFFD6336C),
    Color(0xFF0C8599), Color(0xFFF59F00), Color(0xFF7950F2), Color(0xFFE64980),
)

private val CARD_HEIGHT = 128.dp
private val GRID_SPACING = 12.dp
private val GRID_PADDING = 16.dp

@Composable
fun HomeScreen(
    subtitle: String,
    quoteText: String,
    onNextQuote: () -> Unit,
    notesVersion: Int,
    notesText: String,
    recommendOrder: String,
    orderLocked: Boolean,
    backgroundImageUri: String,
    backgroundColorHex: String,
    onToggleOrderLock: () -> Unit,
    onReorder: (String) -> Unit,
    onOpenRoute: (String) -> Unit,
    onOpenCustomization: () -> Unit,
    onOpenSuggestion: () -> Unit,
) {
    var query by remember { mutableStateOf("") }
    var showNotes by remember { mutableStateOf(false) }
    var showMoreApps by remember { mutableStateOf(false) }
    var showDevWords by remember { mutableStateOf(false) }

    var orderList by remember { mutableStateOf(HomeCatalog.applyOrder(recommendOrder)) }
    LaunchedEffect(recommendOrder) {
        orderList = HomeCatalog.applyOrder(recommendOrder)
    }
    val visible = HomeCatalog.filter(query, orderList)
    val canDrag = !orderLocked && query.isBlank()

    var dragId by remember { mutableStateOf<String?>(null) }
    var dragOffset by remember { mutableStateOf(Offset.Zero) }

    val screenWidth = LocalConfiguration.current.screenWidthDp.dp
    val density = LocalDensity.current
    val cellWidth = (screenWidth - GRID_PADDING * 2 - GRID_SPACING) / 2
    val cellPxW = with(density) { (cellWidth + GRID_SPACING).toPx() }
    val cellPxH = with(density) { (CARD_HEIGHT + GRID_SPACING).toPx() }

    val bgBitmap = rememberBackgroundBitmap(backgroundImageUri)
    val customBg = parseHexColor(backgroundColorHex)
    val gridState = rememberLazyGridState()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(customBg ?: MaterialTheme.colorScheme.background),
    ) {
        if (bgBitmap != null) {
            Image(
                bitmap = bgBitmap,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
            Box(Modifier.matchParentSize().background(MaterialTheme.colorScheme.background.copy(alpha = 0.35f)))
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(HomeCatalog.COLUMNS),
            state = gridState,
            contentPadding = PaddingValues(start = GRID_PADDING, end = GRID_PADDING, top = 12.dp, bottom = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(GRID_SPACING),
            verticalArrangement = Arrangement.spacedBy(GRID_SPACING),
            modifier = Modifier.fillMaxSize(),
        ) {
            // 1. 顶部：左对齐大标题 + 副标题
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column(modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 2.dp)) {
                    Text(
                        text = "DS工具箱",
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = subtitle.ifBlank { AppInfo.DEFAULT_HOME_SUBTITLE },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // 2. 横向卡片轮播（居中主卡约 78% 宽，相邻卡露出边缘）
            item(span = { GridItemSpan(maxLineSpan) }) {
                val pagerState = rememberPagerState(pageCount = { 3 })
                val side = (screenWidth * 0.11f - GRID_PADDING).coerceAtLeast(0.dp)
                HorizontalPager(
                    state = pagerState,
                    contentPadding = PaddingValues(horizontal = side),
                    pageSpacing = 12.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) { page ->
                    CarouselCard(
                        page = page,
                        notesVersion = notesVersion,
                        notesText = notesText,
                        quoteText = quoteText,
                        onOpenNotes = { showNotes = true },
                        onNextQuote = onNextQuote,
                        onOpenMoreApps = { showMoreApps = true },
                    )
                }
            }

            // 3. 全宽胶囊搜索框（实时过滤功能卡片）
            item(span = { GridItemSpan(maxLineSpan) }) {
                SearchCapsule(query = query, onQueryChange = { query = it })
            }

            // 4. 通栏圆角信息卡（主题强调色浅底）
            item(span = { GridItemSpan(maxLineSpan) }) {
                InfoCard(
                    quoteText = quoteText.ifBlank { "加载中…" },
                    onNextQuote = onNextQuote,
                    onOpenDevWords = { showDevWords = true },
                )
            }

            // 4b. 更多软件 / 换背景 / 建议箱入口
            item(span = { GridItemSpan(maxLineSpan) }) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ActionChip("更多软件", Modifier.weight(1f)) { showMoreApps = true }
                    ActionChip("换背景", Modifier.weight(1f)) { onOpenCustomization() }
                    ActionChip("建议箱", Modifier.weight(1f)) { onOpenSuggestion() }
                }
            }

            // 5. ★ 推荐 分区标题 + 排序锁
            item(span = { GridItemSpan(maxLineSpan) }) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("★ 推荐", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = if (orderLocked) "排序锁定：开" else "排序锁定：关（长按拖动）",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (orderLocked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.10f))
                            .clickable { onToggleOrderLock() }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }
            }

            // 5b. 2 列网格卡片（长按拖动排序；搜索时实时过滤）
            if (visible.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Text(
                        text = "未找到匹配的功能或工具，换个关键词试试。",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 20.dp),
                    )
                }
            }
            itemsIndexed(visible, key = { _, item -> item.id }) { _, item ->
                RecommendCard(
                    item = item,
                    modifier = Modifier
                        .height(CARD_HEIGHT)
                        .zIndex(if (dragId == item.id) 1f else 0f)
                        .graphicsLayer {
                            if (dragId == item.id) {
                                translationX = dragOffset.x
                                translationY = dragOffset.y
                                scaleX = 1.04f
                                scaleY = 1.04f
                            }
                        }
                        .pointerInput(item.id, canDrag, orderList) {
                            if (!canDrag) return@pointerInput
                            detectDragGesturesAfterLongPress(
                                onDragStart = {
                                    dragId = item.id
                                    dragOffset = Offset.Zero
                                },
                                onDrag = { change, amount ->
                                    change.consume()
                                    dragOffset += amount
                                },
                                onDragEnd = {
                                    val stepsCol = (dragOffset.x / cellPxW).roundToInt()
                                    val stepsRow = (dragOffset.y / cellPxH).roundToInt()
                                    if (stepsCol != 0 || stepsRow != 0) {
                                        val from = orderList.indexOfFirst { it.id == item.id }
                                        if (from >= 0) {
                                            val moved = HomeCatalog.moveBySteps(orderList, from, stepsCol, stepsRow)
                                            if (moved != orderList) {
                                                orderList = moved
                                                onReorder(HomeCatalog.encodeOrder(moved))
                                            }
                                        }
                                    }
                                    dragId = null
                                    dragOffset = Offset.Zero
                                },
                                onDragCancel = {
                                    dragId = null
                                    dragOffset = Offset.Zero
                                },
                            )
                        }
                        .combinedClickable(onClick = { onOpenRoute(item.route) }),
                )
            }
        }
    }

    if (showNotes) {
        AlertDialog(
            onDismissRequest = { showNotes = false },
            title = { Text("更新公告（versionCode $notesVersion）") },
            text = { Text(notesText.ifBlank { "本版本暂无更新说明。" }) },
            confirmButton = { TextButton(onClick = { showNotes = false }) { Text("我已知晓") } },
        )
    }
    if (showMoreApps) {
        AlertDialog(
            onDismissRequest = { showMoreApps = false },
            title = { Text("更多软件") },
            text = {
                Text("DS 工具箱 v${AppInfo.VERSION_NAME}（当前应用）\n开源地址：$OPEN_SOURCE_URL\n后续作品会在这里陆续列出。")
            },
            confirmButton = { TextButton(onClick = { showMoreApps = false }) { Text("好的") } },
        )
    }
    if (showDevWords) {
        AlertDialog(
            onDismissRequest = { showDevWords = false },
            title = { Text("开发者感言 · 建议箱") },
            text = {
                Text("学生开发，免费开源（GPL-3.0），无广告、无埋点、不收集个人信息。\n如有问题或建议，欢迎发送邮件到：$CONTACT_EMAIL\n开源地址：$OPEN_SOURCE_URL")
            },
            confirmButton = { TextButton(onClick = { showDevWords = false }) { Text("关闭") } },
        )
    }
}

@Composable
private fun CarouselCard(
    page: Int,
    notesVersion: Int,
    notesText: String,
    quoteText: String,
    onOpenNotes: () -> Unit,
    onNextQuote: () -> Unit,
    onOpenMoreApps: () -> Unit,
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val badge: String
    val title: String
    val body: String
    val accent: Color
    val onClick: () -> Unit
    when (page) {
        0 -> {
            badge = "v${AppInfo.VERSION_NAME}"
            title = "更新公告"
            body = notesText.ifBlank { "本版本暂无更新说明。" }
            accent = primary
            onClick = onOpenNotes
        }
        1 -> {
            badge = "每日一言"
            title = "今日一言"
            body = quoteText.ifBlank { "加载中…" }
            accent = secondary
            onClick = onNextQuote
        }
        else -> {
            badge = "更多软件"
            title = "更多软件"
            body = "DS 工具箱与后续作品都会列在这里，点我查看。"
            accent = AccentPalette[2]
            onClick = onOpenMoreApps
        }
    }
    Card(
        modifier = Modifier.fillMaxWidth().height(172.dp),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = accent.copy(alpha = 0.10f)),
    ) {
        Column(
            modifier = Modifier.fillMaxSize().clickable(onClick = onClick).padding(18.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = badge,
                color = accent,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(accent.copy(alpha = 0.16f))
                    .padding(horizontal = 10.dp, vertical = 4.dp),
            )
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun SearchCapsule(query: String, onQueryChange: (String) -> Unit) {
    val hintColor = MaterialTheme.colorScheme.onSurfaceVariant
    Surface(
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        modifier = Modifier.fillMaxWidth().height(48.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Canvas(modifier = Modifier.size(18.dp)) {
                val stroke = 2.dp.toPx()
                val r = size.minDimension * 0.32f
                drawCircle(
                    color = hintColor,
                    radius = r,
                    center = Offset(size.width * 0.42f, size.height * 0.42f),
                    style = Stroke(width = stroke),
                )
                drawLine(
                    color = hintColor,
                    start = Offset(size.width * 0.64f, size.height * 0.64f),
                    end = Offset(size.width * 0.9f, size.height * 0.9f),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round,
                )
            }
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = TextStyle(color = MaterialTheme.colorScheme.onSurface, fontSize = 15.sp),
                modifier = Modifier.weight(1f),
                decorationBox = { inner ->
                    Box(contentAlignment = Alignment.CenterStart) {
                        if (query.isEmpty()) {
                            Text("搜索功能与工具", color = hintColor, fontSize = 15.sp)
                        }
                        inner()
                    }
                },
            )
            if (query.isNotEmpty()) {
                Text(
                    text = "✕",
                    color = hintColor,
                    fontSize = 14.sp,
                    modifier = Modifier.clip(RoundedCornerShape(50)).clickable { onQueryChange("") }.padding(6.dp),
                )
            }
        }
    }
}

@Composable
private fun InfoCard(
    quoteText: String,
    onNextQuote: () -> Unit,
    onOpenDevWords: () -> Unit,
) {
    val primary = MaterialTheme.colorScheme.primary
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(primary.copy(alpha = 0.12f)),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(primary.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center,
            ) {
                Text("✦", color = primary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("每日一言", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    text = quoteText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "开发者感言 · 建议箱",
                    style = MaterialTheme.typography.labelSmall,
                    color = primary,
                    modifier = Modifier.clip(RoundedCornerShape(50)).clickable { onOpenDevWords() }.padding(vertical = 4.dp),
                )
            }
            TextButton(onClick = onNextQuote) { Text("换一句") }
        }
    }
}

@Composable
private fun ActionChip(label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        modifier = modifier.height(38.dp),
    ) {
        Box(
            modifier = Modifier.fillMaxSize().clickable(onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            Text(label, style = MaterialTheme.typography.labelLarge)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun RecommendCard(item: RecommendItem, modifier: Modifier = Modifier) {
    val accent = AccentPalette[item.accentSlot % AccentPalette.size]
    val shape = RoundedCornerShape(20.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f), shape),
    ) {
        // 右下装饰色块
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .size(56.dp)
                .offset(x = 18.dp, y = 18.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(accent.copy(alpha = 0.20f)),
        )
        Column(
            modifier = Modifier.fillMaxSize().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Text(item.glyph, color = accent, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            }
            Column {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = item.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

private fun parseHexColor(hex: String): Color? {
    val v = hex.trim()
    if (v.isEmpty()) return null
    return runCatching { Color(android.graphics.Color.parseColor(v)) }.getOrNull()
}

@Composable
private fun rememberBackgroundBitmap(uriString: String): ImageBitmap? {
    val context = LocalContext.current
    val bitmap by produceState<ImageBitmap?>(initialValue = null, uriString) {
        value = if (uriString.isBlank()) {
            null
        } else {
            withContext(Dispatchers.IO) {
                runCatching { decodeBackgroundBitmap(context, Uri.parse(uriString))?.asImageBitmap() }.getOrNull()
            }
        }
    }
    return bitmap
}

/** 按最长边 [maxSide] 下采样解码背景图，避免直接解全尺寸相册图导致 OOM。 */
private fun decodeBackgroundBitmap(context: Context, uri: Uri, maxSide: Int = 1440): Bitmap? {
    val resolver = context.contentResolver
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    runCatching { resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) } }
    var sample = 1
    val big = maxOf(bounds.outWidth, bounds.outHeight)
    while (big > 0 && big / sample > maxSide) sample *= 2
    val opts = BitmapFactory.Options().apply { inSampleSize = sample }
    return runCatching { resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) } }.getOrNull()
}

/** 供设置/自定义页复用的推荐入口计数（避免未使用导入）。 */
fun recommendItemCount(): Int = HomeCatalog.items.size
