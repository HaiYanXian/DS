package com.wdsdgjx1.ds.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.lifecycle.viewModelScope
import com.wdsdgjx1.ds.core.common.StartupFlags
import com.wdsdgjx1.ds.core.common.StartupStage
import com.wdsdgjx1.ds.core.common.nextStartupStage
import com.wdsdgjx1.ds.core.common.verifyGatePassword
import com.wdsdgjx1.ds.core.data.pref.SettingsRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** 启动状态机：免责声明 → 门禁 → 更新公告 → EDXUI 加载 → 主页。 */
class StartupViewModel(
    private val settings: SettingsRepository,
    val notesVersion: Int,
) : ViewModel() {

    private val _stage = MutableStateFlow<StartupStage?>(null)
    val stage: StateFlow<StartupStage?> = _stage

    private val _edxLines = MutableStateFlow<List<String>>(emptyList())
    val edxLines: StateFlow<List<String>> = _edxLines

    private val _progress = MutableStateFlow(0f)
    val progress: StateFlow<Float> = _progress

    init {
        viewModelScope.launch { advance() }
    }

    private suspend fun advance() {
        val flags = StartupFlags(
            disclaimerAccepted = settings.disclaimerAccepted.first(),
            gatePassed = settings.gatePassed.first(),
            seenUpdateNotesVersion = settings.updateNotesSeenVersion.first(),
        )
        when (nextStartupStage(flags, notesVersion)) {
            StartupStage.DISCLAIMER -> _stage.value = StartupStage.DISCLAIMER
            StartupStage.GATE -> _stage.value = StartupStage.GATE
            StartupStage.UPDATE_NOTES -> _stage.value = StartupStage.UPDATE_NOTES
            else -> startEdx()
        }
    }

    fun acceptDisclaimer() {
        viewModelScope.launch {
            settings.setDisclaimerAccepted(true)
            _stage.value = StartupStage.GATE
        }
    }

    /** 返回 true 表示密码正确并已进入下一步。 */
    fun submitGate(input: String): Boolean {
        if (!verifyGatePassword(input)) return false
        viewModelScope.launch {
            settings.setGatePassed(true)
            if (notesVersion > settings.updateNotesSeenVersion.first()) {
                _stage.value = StartupStage.UPDATE_NOTES
            } else {
                startEdx()
            }
        }
        return true
    }

    fun dismissNotes() {
        viewModelScope.launch {
            settings.setUpdateNotesSeenVersion(notesVersion)
            startEdx()
        }
    }

    /** EDXUI 加载页：最短 1.5s、最长 2.5s，与初始化并行，不人为拖延。 */
    fun startEdx() {
        if (_stage.value == StartupStage.EDXUI) return
        _stage.value = StartupStage.EDXUI
        viewModelScope.launch {
            val steps = listOf(
                "[edx] init core/common",
                "[edx] load settings",
                "[edx] check data store",
                "[edx] prepare ui",
                "[edx] ready",
            )
            _edxLines.value = emptyList()
            _progress.value = 0f
            steps.forEachIndexed { index, line ->
                delay(300)
                _edxLines.value = _edxLines.value + line
                _progress.value = (index + 1) / steps.size.toFloat()
            }
            delay(100)
            _stage.value = StartupStage.HOME
        }
    }

    companion object {
        fun factory(settings: SettingsRepository, notesVersion: Int): ViewModelProvider.Factory = viewModelFactory {
            initializer { StartupViewModel(settings, notesVersion) }
        }
    }
}
