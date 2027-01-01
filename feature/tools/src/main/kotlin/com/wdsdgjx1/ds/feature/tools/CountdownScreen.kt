package com.wdsdgjx1.ds.feature.tools

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationCompat
import com.wdsdgjx1.ds.core.data.repo.CountdownRepository
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeParseException
import java.time.temporal.ChronoUnit

/** 倒数日：Room 存储，纯本地；提醒开关会在首次创建时申请通知权限（定时调度见已知限制）。 */
@Composable
fun CountdownScreen(repo: CountdownRepository, onBack: () -> Unit) {
    val context = LocalContext.current
    val events = repo.observeAll().collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    var title by remember { mutableStateOf("") }
    var dateText by remember { mutableStateOf("") }
    var remind by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var info by remember { mutableStateOf<String?>(null) }
    val today = LocalDate.now()
    // 首次授权前先申请权限，授权回调里再补发确认通知
    var pendingNotice by remember { mutableStateOf<Pair<String, String>?>(null) }

    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            info = "通知权限已授予（提醒标记已保存）"
            pendingNotice?.let { (t, d) -> postCreatedNotice(context, t, d) }
        } else {
            info = "未授予通知权限：提醒标记仍会保存，但不会弹通知"
        }
        pendingNotice = null
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text("倒数日", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        OutlinedTextField(value = title, onValueChange = { title = it; error = null }, label = { Text("标题") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = dateText, onValueChange = { dateText = it; error = null }, label = { Text("目标日期 yyyy-MM-dd") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = remind, onCheckedChange = { remind = it })
            Text("创建时提醒我（首次会申请通知权限）", style = MaterialTheme.typography.bodyMedium)
        }
        error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        info?.let { Text(it, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodySmall) }
        Button(onClick = {
            val parsed = try { LocalDate.parse(dateText.trim()) } catch (e: DateTimeParseException) { null }
            if (title.isBlank()) { error = "请输入标题"; return@Button }
            if (parsed == null) { error = "日期格式应为 yyyy-MM-dd"; return@Button }
            val epochMillis = parsed.atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
            val t = title
            if (remind) {
                val perm = Manifest.permission.POST_NOTIFICATIONS
                val granted = Build.VERSION.SDK_INT < 33 || context.checkSelfPermission(perm) == PackageManager.PERMISSION_GRANTED
                if (Build.VERSION.SDK_INT >= 33 && !granted) {
                    pendingNotice = t to parsed.toString()
                    notifLauncher.launch(perm)
                } else if (granted) {
                    postCreatedNotice(context, t, parsed.toString())
                }
            }
            scope.launch {
                repo.add(t, epochMillis, remindEnabled = remind)
                title = ""
                dateText = ""
                remind = false
            }
        }, modifier = Modifier.fillMaxWidth()) { Text("添加") }
        events.value.forEach { e ->
            val target = java.time.Instant.ofEpochMilli(e.targetDate).atZone(java.time.ZoneId.systemDefault()).toLocalDate()
            val days = ChronoUnit.DAYS.between(today, target)
            Row {
                Text("${e.title} · $target · ${if (days >= 0) "还有 $days 天" else "已过 ${-days} 天"}${if (e.remindEnabled) " · 提醒" else ""}", modifier = Modifier.weight(1f))
                OutlinedButton(onClick = { scope.launch { repo.remove(e.id) } }) { Text("删除") }
            }
        }
        if (events.value.isEmpty()) Text("暂无倒数日", style = MaterialTheme.typography.bodySmall)
        Text("说明：倒数日已本地保存；定时提醒调度尚未接入（当前仅在创建且已授予通知权限时发一条确认通知）。", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        OutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) { Text("返回") }
    }
}

private fun postCreatedNotice(context: Context, title: String, date: String) {
    runCatching {
        val nm = context.getSystemService(NotificationManager::class.java)
        val ch = "ds_countdown"
        if (nm.getNotificationChannel(ch) == null) {
            nm.createNotificationChannel(NotificationChannel(ch, "倒数日", NotificationManager.IMPORTANCE_DEFAULT))
        }
        val notif = NotificationCompat.Builder(context, ch)
            .setSmallIcon(android.R.drawable.ic_menu_agenda)
            .setContentTitle("倒数日已创建")
            .setContentText("$title · $date")
            .setAutoCancel(true)
            .build()
        nm.notify(1003, notif)
    }
}
