package com.wdsdgjx1.ds.core.common

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CoreCommonTest {
    @Test fun gatekeeperConstantIsLocked() {
        assertEquals("WDSd1g1?", GatekeeperConst.FIRST_LAUNCH_PASSWORD)
        assertTrue(verifyGatePassword("WDSd1g1?"))
        assertFalse(verifyGatePassword("wdsd1g1?"))
        assertFalse(verifyGatePassword(" WDSd1g1?"))
    }

    @Test fun startupStateMachineOrder() {
        assertEquals(StartupStage.DISCLAIMER, nextStartupStage(StartupFlags(false, false, 0), 1))
        assertEquals(StartupStage.GATE, nextStartupStage(StartupFlags(true, false, 0), 1))
        assertEquals(StartupStage.UPDATE_NOTES, nextStartupStage(StartupFlags(true, true, 0), 1))
        assertEquals(StartupStage.HOME, nextStartupStage(StartupFlags(true, true, 1), 1))
    }

    @Test fun errorMappingAndRedaction() {
        assertEquals(AppError.NetworkUnavailable, java.net.UnknownHostException("x").toAppError())
        assertEquals(AppError.NetworkTimeout, java.net.SocketTimeoutException("x").toAppError())
        assertEquals(RetryPolicy.RETRY, AppError.NetworkTimeout.retryPolicy())
        assertEquals(RetryPolicy.USER_ACTION, AppError.PermissionDenied.retryPolicy())
        val redacted = redactForLog("pw=WDSd1g1? cookie=abc")
        assertFalse(redacted.contains("WDSd1g1?"))
        assertFalse(redacted.contains("cookie=abc"))
    }
}
