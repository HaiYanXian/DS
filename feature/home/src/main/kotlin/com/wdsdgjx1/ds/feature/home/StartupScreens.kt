package com.wdsdgjx1.ds.feature.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wdsdgjx1.ds.core.common.GatekeeperConst
import com.wdsdgjx1.ds.core.common.StartupStage
import com.wdsdgjx1.ds.core.designsystem.EdxLoadingPage

private val DISCLAIMER_LINES = listOf(
    "本应用由学生开发，免费开源（GPL-3.0），按现状提供、不提供任何担保。",
    "应用内在线功能（每日一言、在线翻译/字典、音乐官方登录页）由第三方接口提供，其可用性与内容由第三方负责。",
    "本应用不收集、不上传任何个人信息；无埋点、无统计、无广告、无崩溃上报。",
    "请遵守所在地区法律法规，不得用于任何违法用途。",
    "继续使用即表示你已阅读并同意以上内容。",
)

@Composable
fun DisclaimerScreen(onAccepted: () -> Unit) {
    var checked by remember { mutableStateOf(false) }
    Column(
        modifier = Modifier.fillMaxSize().padding(20.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("免责声明", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DISCLAIMER_LINES.forEach { Text(it, style = MaterialTheme.typography.bodyMedium) }
                // 单一来源：密码字面量只来自 GatekeeperConst
                Text(
                    "首次使用密码：${GatekeeperConst.FIRST_LAUNCH_PASSWORD}",
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = checked, onCheckedChange = { checked = it })
            Text("我已阅读并同意以上免责声明")
        }
        Button(onClick = onAccepted, enabled = checked, modifier = Modifier.fillMaxWidth()) {
            Text("确认并继续")
        }
    }
}

@Composable
fun GateScreen(onSubmit: (String) -> Boolean) {
    var input by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    Column(
        modifier = Modifier.fillMaxSize().padding(20.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("首次使用门禁", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(12.dp))
        Text("请输入免责声明中的首次使用密码（区分大小写）", style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = input,
            onValueChange = { input = it; error = null },
            label = { Text("密码") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        error?.let { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 13.sp) }
        Spacer(Modifier.height(12.dp))
        Button(onClick = {
            if (!onSubmit(input)) error = "密码不正确，请重新输入"
        }, modifier = Modifier.fillMaxWidth()) { Text("进入") }
    }
}

@Composable
fun UpdateNotesDialog(versionCode: Int, text: String, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("更新公告（versionCode $versionCode）") },
        text = { Text(text) },
        confirmButton = { TextButton(onClick = onDismiss) { Text("我已知晓") } },
    )
}

@Composable
fun StartupContent(
    stage: StartupStage?,
    edxLines: List<String>,
    progress: Float,
    notesVersion: Int,
    notesText: String,
    onAcceptDisclaimer: () -> Unit,
    onSubmitGate: (String) -> Boolean,
    onDismissNotes: () -> Unit,
) {
    when (stage) {
        null -> Unit
        StartupStage.DISCLAIMER -> DisclaimerScreen(onAccepted = onAcceptDisclaimer)
        StartupStage.GATE -> GateScreen(onSubmit = onSubmitGate)
        StartupStage.UPDATE_NOTES -> {
            UpdateNotesDialog(versionCode = notesVersion, text = notesText, onDismiss = onDismissNotes)
        }
        StartupStage.EDXUI -> EdxLoadingPage(lines = edxLines, progress = progress)
        StartupStage.HOME -> Unit
    }
}
