package com.wdsdgjx1.ds.feature.overlay

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

@Composable
fun OverlayScreen(onOpenAi: () -> Unit = {}) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var hasPermission by remember { mutableStateOf(Settings.canDrawOverlays(context)) }
    var tokenTotal by remember { mutableStateOf<Int?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    var running by remember { mutableStateOf(false) }
    var petRunning by remember { mutableStateOf(false) }
    var petState by remember { mutableStateOf(PetState.INITIAL) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasPermission = Settings.canDrawOverlays(context)
                running = isServiceRunning(context, OverlayService::class.java)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
        tokenTotal = withContext(Dispatchers.IO) {
            runCatching { OverlayDeps.tokenTotalProvider?.invoke() }.getOrNull() ?: 0
        }
    }

    // 桌宠状态轮询：服务内部有自己的滑变定时器，这里只负责把读数同步到页面
    LaunchedEffect(Unit) {
        while (true) {
            petRunning = PetService.running
            petState = withContext(Dispatchers.IO) {
                runCatching { PetService.readState(context) }.getOrDefault(PetState.INITIAL)
            }
            delay(1_500L)
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("悬浮窗", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)

        Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("系统悬浮窗权限", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    text = if (hasPermission) "当前状态：已授予（系统设置实际状态）" else "当前状态：未授予",
                    color = if (hasPermission) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                    fontWeight = FontWeight.SemiBold,
                )
                if (!hasPermission) {
                    Button(
                        onClick = {
                            runCatching {
                                val intent = Intent(
                                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                    Uri.parse("package:${context.packageName}"),
                                )
                                context.startActivity(intent)
                            }
                            message = "已打开系统悬浮窗授权页，请手动打开开关后返回（本应用不会静默授权）"
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("去系统设置授予悬浮窗权限") }
                    Text(
                        "HyperOS 4.0 提示：在系统页面找到「DS 工具箱」→ 打开「显示悬浮窗」开关后返回；若拒绝，其余功能不受影响。本应用不会诱导你关闭省电策略，也不使用无障碍/Shizuku 静默授权。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                runCatching {
                                    val intent = Intent(context, OverlayService::class.java).setAction(OverlayService.ACTION_START)
                                    context.startForegroundService(intent)
                                }.onSuccess {
                                    // 只在真的发起成功后置为运行中，失败时回查服务真实状态
                                    running = true
                                    message = "已请求启动悬浮窗（拖拽可贴边并自动记忆位置）"
                                }.onFailure {
                                    running = isServiceRunning(context, OverlayService::class.java)
                                    message = "启动悬浮窗失败：${it.message}"
                                }
                            },
                            enabled = !running,
                            modifier = Modifier.weight(1f),
                        ) { Text(if (running) "悬浮窗运行中" else "开启悬浮窗") }
                        OutlinedButton(
                            onClick = {
                                runCatching {
                                    context.startService(Intent(context, OverlayService::class.java).setAction(OverlayService.ACTION_STOP))
                                    context.stopService(Intent(context, OverlayService::class.java))
                                }
                                running = false
                                message = "已关闭悬浮窗并请求释放服务"
                            },
                            enabled = running,
                            modifier = Modifier.weight(1f),
                        ) { Text("关闭悬浮窗") }
                    }
                }
                OutlinedButton(
                    onClick = {
                        hasPermission = Settings.canDrawOverlays(context)
                        running = isServiceRunning(context, OverlayService::class.java)
                        message = null
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("刷新权限/服务状态") }
                message?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary) }
                Text(
                    "迷你菜单包含：音乐播放/暂停、打开工具箱、关闭悬浮窗；标题栏「收起/展开」可把悬浮窗缩成小胶囊，展开时拖右下角 ◢ 可调大小（拖标题栏可贴边移动）。关闭后 5 秒内释放服务与视图。位置、尺寸与收起状态都保存在本机 Room（overlay_position）。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // 桌宠（独立前台服务，需先授予悬浮窗权限）
        Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("桌宠", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    if (petRunning) "当前状态：运行中" else "当前状态：未开启",
                    color = if (petRunning) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    "Lv.${petState.level}（${petState.expInLevel}/${PetState.EXP_PER_LEVEL}） · 饱食 ${petState.fullness} · 心情 ${petState.mood} · ${petState.moodLabel()} ${petState.face()}",
                    style = MaterialTheme.typography.bodyMedium,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            hasPermission = Settings.canDrawOverlays(context)
                            if (!hasPermission) {
                                message = "请先授予悬浮窗权限，再开启桌宠"
                            } else {
                                runCatching {
                                    context.startForegroundService(Intent(context, PetService::class.java).setAction(PetService.ACTION_START))
                                }.onSuccess {
                                    petRunning = true
                                    message = "已请求开启桌宠（拖动可移动，单击抚摸，双击喂食）"
                                }.onFailure {
                                    petRunning = PetService.running
                                    message = "开启桌宠失败：${it.message}"
                                }
                            }
                        },
                        enabled = !petRunning,
                        modifier = Modifier.weight(1f),
                    ) { Text(if (petRunning) "桌宠运行中" else "开启桌宠") }
                    OutlinedButton(
                        onClick = {
                            runCatching {
                                context.startService(Intent(context, PetService::class.java).setAction(PetService.ACTION_STOP))
                                context.stopService(Intent(context, PetService::class.java))
                            }
                            petRunning = false
                            message = "已关闭桌宠"
                        },
                        enabled = petRunning,
                        modifier = Modifier.weight(1f),
                    ) { Text("关闭桌宠") }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { runCatching { context.startService(Intent(context, PetService::class.java).setAction(PetService.ACTION_FEED)) } },
                        enabled = petRunning,
                        modifier = Modifier.weight(1f),
                    ) { Text("喂食") }
                    OutlinedButton(
                        onClick = { runCatching { context.startService(Intent(context, PetService::class.java).setAction(PetService.ACTION_PAT)) } },
                        enabled = petRunning,
                        modifier = Modifier.weight(1f),
                    ) { Text("抚摸") }
                }
                Text(
                    "桌宠是独立的前台服务（不读屏、不联网）：画在桌面上，可拖动，单击抚摸、双击喂食；等级/饱食/心情按小时衰减并存本机文件。关闭后立即移除窗口并停止服务。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // AI 助手（MCP）：入口收到悬浮窗功能区里
        Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("AI 助手（MCP）", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    "MCP 服务器 / AI 接口的配置与对话都在这里进入（1.0.13 起从首页与工具页移到了悬浮窗功能区）。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Button(onClick = onOpenAi, modifier = Modifier.fillMaxWidth()) { Text("打开 AI 助手（MCP）") }
            }
        }

        // Token 卡片：只统计本应用 AI API 调用
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Token 用量", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                val t = tokenTotal
                Text(
                    text = if (t == null) "统计中…" else if (t == 0) "0（暂无 AI 调用记录）" else "$t tokens",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    "只统计本应用自己的 AI API 调用（token_usage 表）；不统计翻译、每日一言等非 AI 功能。1.0.12 起在「AI 助手（MCP）」页对话后这里会累加。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

private fun isServiceRunning(context: Context, cls: Class<*>): Boolean {
    return runCatching {
        val cm = context.getSystemService(Context.ACTIVITY_SERVICE) as android.app.ActivityManager
        @Suppress("DEPRECATION")
        cm.getRunningServices(Int.MAX_VALUE).any { it.service.className == cls.name }
    }.getOrDefault(false)
}
