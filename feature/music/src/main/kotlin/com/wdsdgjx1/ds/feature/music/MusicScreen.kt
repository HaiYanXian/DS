package com.wdsdgjx1.ds.feature.music

import android.Manifest
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.wdsdgjx1.ds.core.designsystem.tactileClick
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

/**
 * 本地音乐：Media3 扫描/播放、后台继续、通知栏控制、停止并释放服务。
 * “歌词舞台 + 播放模式 + 进度拖动”参考 Mineradio（GPL-3.0）开源项目的玩法，Kotlin 原创实现。
 */
@Composable
fun MusicScreen(onBack: () -> Unit = {}) {
    val context = LocalContext.current
    var controller by remember { mutableStateOf<MediaController?>(null) }
    var connected by remember { mutableStateOf(false) }
    var tracks by remember { mutableStateOf(emptyList<LocalMusicTrack>()) }
    var currentIndex by remember { mutableIntStateOf(0) }
    var isPlaying by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var positionMs by remember { mutableFloatStateOf(0f) }
    var durationMs by remember { mutableFloatStateOf(0f) }
    var mode by remember { mutableIntStateOf(0) } // 0 顺序 / 1 单曲 / 2 随机
    var lyrics by remember { mutableStateOf(emptyList<LrcLine>()) }
    var dragging by remember { mutableStateOf<Float?>(null) }

    val notifPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        message = if (granted) "通知权限已授予" else "未授予通知权限：仍可播放，但通知栏不显示"
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val title = uri.lastPathSegment?.substringAfterLast('/') ?: "未命名音频"
            tracks = tracks + LocalMusicTrack(title, uri.toString(), "手动选择")
            message = "已添加：$title"
        }
    }

    DisposableEffect(Unit) {
        val token = SessionToken(context, ComponentName(context, MusicService::class.java))
        val future = MediaController.Builder(context, token).buildAsync()
        future.addListener(
            {
                runCatching { controller = future.get() }.onFailure { message = "音乐服务连接失败：${it.message}" }
            },
            { it.run() },
        )
        onDispose {
            // 不等 future 完成，避免未连上时 get() 阻塞主线程
            runCatching { MediaController.releaseFuture(future) }
        }
    }

    fun applyMode(c: MediaController, newMode: Int) {
        when (newMode) {
            1 -> {
                c.repeatMode = Player.REPEAT_MODE_ONE
                c.shuffleModeEnabled = false
            }
            2 -> {
                c.repeatMode = Player.REPEAT_MODE_ALL
                c.shuffleModeEnabled = true
            }
            else -> {
                c.repeatMode = Player.REPEAT_MODE_ALL
                c.shuffleModeEnabled = false
            }
        }
    }

    LaunchedEffect(controller) {
        val c = controller ?: return@LaunchedEffect
        applyMode(c, mode)
        while (isActive) {
            connected = true
            isPlaying = c.isPlaying
            currentIndex = c.currentMediaItemIndex.coerceAtLeast(0)
            val dur = c.duration
            durationMs = if (dur > 0) dur.toFloat() else 0f
            if (dragging == null) positionMs = c.currentPosition.coerceAtLeast(0L).toFloat()
            delay(250)
        }
    }

    LaunchedEffect(currentIndex, tracks, connected) {
        val t = tracks.getOrNull(currentIndex) ?: run {
            lyrics = emptyList()
            return@LaunchedEffect
        }
        lyrics = Lrc.sidecarLyrics(context, t.uri)
    }

    fun ensureNotificationPermission() {
        if (Build.VERSION.SDK_INT >= 33 &&
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    fun playIndex(index: Int) {
        val c = controller
        if (c == null) {
            message = "音乐服务尚未连接"
            return
        }
        if (tracks.isEmpty()) {
            message = "播放列表为空，先扫描应用音乐目录或选择本地音频"
            return
        }
        ensureNotificationPermission()
        val i = index.coerceIn(0, tracks.lastIndex)
        val items = tracks.map { MediaItem.Builder().setUri(it.uri).setMediaId(it.uri).build() }
        c.setMediaItems(items, i, 0L)
        applyMode(c, mode)
        c.prepare()
        c.play()
        message = "正在播放：${tracks[i].title}"
    }

    fun stopAndRelease() {
        runCatching { controller?.stop() }
        runCatching { context.stopService(Intent(context, MusicService::class.java)) }
        isPlaying = false
        lyrics = emptyList()
        positionMs = 0f
        durationMs = 0f
        message = "已停止播放并释放音乐服务（通知同时移除）"
    }

    fun timeText(ms: Long): String {
        val total = (ms / 1000).coerceAtLeast(0)
        return "%d:%02d".format(total / 60, total % 60)
    }

    val lyricIndex = Lrc.currentIndex(lyrics, positionMs.toLong())
    val currentLyric = lyrics.getOrNull(lyricIndex)?.text ?: if (lyrics.isEmpty()) null else "…"
    val nextLyric = lyrics.getOrNull(lyricIndex + 1)?.text

    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .semantics { contentDescription = "返回" }
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                    .tactileClick(role = Role.Button, onClick = onBack),
                contentAlignment = Alignment.Center,
            ) { Text("←", fontSize = 20.sp, fontWeight = FontWeight.Bold) }
            Text("音乐", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 10.dp))
        }

        Column(modifier = Modifier.padding(horizontal = 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = if (!connected) "正在连接音乐服务…" else if (isPlaying) "正在播放：${tracks.getOrNull(currentIndex)?.title ?: "未知"}" else "已暂停/未播放",
                fontWeight = FontWeight.Bold,
            )
            message?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary) }

            // 歌词舞台（参考 Mineradio）
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = Color.Transparent,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(170.dp)
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.22f),
                                    MaterialTheme.colorScheme.secondary.copy(alpha = 0.10f),
                                    MaterialTheme.colorScheme.surface.copy(alpha = 0.0f),
                                ),
                            ),
                        )
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    if (lyrics.isEmpty()) {
                        Text(
                            if (tracks.isEmpty()) "歌词舞台：先添加本地音频"
                            else "暂无歌词（把同名 .lrc 文件放到音频同一目录即可显示）",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    } else {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                currentLyric ?: "…",
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 2,
                            )
                            nextLyric?.let {
                                Text(
                                    it,
                                    fontSize = 14.sp,
                                    textAlign = TextAlign.Center,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    modifier = Modifier.padding(top = 8.dp),
                                )
                            }
                        }
                    }
                }
            }

            // 进度条（可拖动）
            Slider(
                value = (dragging ?: positionMs).coerceIn(0f, if (durationMs > 0f) durationMs else 1f),
                onValueChange = { dragging = it },
                onValueChangeFinished = {
                    val target = dragging
                    dragging = null
                    if (target != null) runCatching { controller?.seekTo(target.toLong()) }
                },
                valueRange = 0f..(if (durationMs > 0f) durationMs else 1f),
                enabled = connected && durationMs > 0f,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(timeText((dragging ?: positionMs).toLong()), style = MaterialTheme.typography.labelSmall)
                Text(timeText(durationMs.toLong()), style = MaterialTheme.typography.labelSmall)
            }

            // 播放模式
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("播放模式", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                FilterChip(selected = mode == 0, onClick = { mode = 0; controller?.let { applyMode(it, 0) } }, label = { Text("顺序") })
                FilterChip(selected = mode == 1, onClick = { mode = 1; controller?.let { applyMode(it, 1) } }, label = { Text("单曲") })
                FilterChip(selected = mode == 2, onClick = { mode = 2; controller?.let { applyMode(it, 2) } }, label = { Text("随机") })
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = {
                    val scanned = LocalMusic.scan(context)
                    val picked = tracks.filter { it.source == "手动选择" }
                    tracks = scanned + picked
                    message = if (tracks.isEmpty()) "应用音乐目录为空（可将音频放入应用专属 music 目录，或用下方“选择本地音频”）" else "已扫描 ${scanned.size} 首本地音频"
                }, modifier = Modifier.weight(1f)) { Text("扫描本地音乐") }

                OutlinedButton(onClick = {
                    picker.launch(arrayOf("audio/*"))
                }, modifier = Modifier.weight(1f)) { Text("选择本地音频") }
            }

            Text("播放列表（${tracks.size}）", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            if (tracks.isEmpty()) {
                Text(
                    "暂无曲目。本应用不申请音频库权限，只扫描应用专属音乐目录（files/music 或 Android/data/com.wdsdgjx1.ds/files/Music）并通过系统文件选择器添加音频；也可用系统“文件”应用把音频放入上述目录。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        tracks.forEachIndexed { i, t ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (i == currentIndex) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f) else Color.Transparent)
                                    .tactileClick(role = Role.Button) { playIndex(i) }
                                    .padding(horizontal = 10.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(if (i == currentIndex && isPlaying) "▶ " else "♪ ", color = MaterialTheme.colorScheme.primary)
                                Text(t.title, modifier = Modifier.weight(1f), maxLines = 1)
                                Text(t.source, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { runCatching { controller?.seekToPreviousMediaItem(); controller?.play() } },
                    enabled = connected && tracks.isNotEmpty(),
                    modifier = Modifier.weight(1f),
                ) { Text("上一首") }
                Button(
                    onClick = {
                        val c = controller
                        if (c != null) {
                            if (c.isPlaying) c.pause() else if (c.mediaItemCount == 0) playIndex(0) else { ensureNotificationPermission(); c.play() }
                        }
                    },
                    enabled = connected,
                    modifier = Modifier.weight(1f),
                ) { Text(if (isPlaying) "暂停" else "播放") }
                OutlinedButton(
                    onClick = { runCatching { controller?.seekToNextMediaItem(); controller?.play() } },
                    enabled = connected && tracks.isNotEmpty(),
                    modifier = Modifier.weight(1f),
                ) { Text("下一首") }
            }

            OutlinedButton(onClick = { stopAndRelease() }, modifier = Modifier.fillMaxWidth()) {
                Text("停止并释放音乐服务")
            }
            Text(
                "后台继续播放由 Media3 MediaSessionService 提供，通知栏含上一首/暂停/下一首；停止或退出后服务释放。通知权限仅在首次请求时弹出，拒绝不影响播放。" +
                    "歌词舞台、播放模式与进度拖动参考 Mineradio（GPL-3.0）开源项目的玩法，本应用为 Kotlin 原创实现。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
