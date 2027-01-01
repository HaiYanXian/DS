package com.wdsdgjx1.ds.core.common

enum class StartupStage { DISCLAIMER, GATE, UPDATE_NOTES, EDXUI, HOME }

data class StartupFlags(
    val disclaimerAccepted: Boolean,
    val gatePassed: Boolean,
    val seenUpdateNotesVersion: Int,
)

fun nextStartupStage(flags: StartupFlags, currentNotesVersion: Int): StartupStage = when {
    !flags.disclaimerAccepted -> StartupStage.DISCLAIMER
    !flags.gatePassed -> StartupStage.GATE
    currentNotesVersion > flags.seenUpdateNotesVersion -> StartupStage.UPDATE_NOTES
    else -> StartupStage.HOME
}

/** 门禁校验：大小写敏感，忽略首尾空白以外的任何处理。 */
fun verifyGatePassword(input: String): Boolean = input == GatekeeperConst.FIRST_LAUNCH_PASSWORD
