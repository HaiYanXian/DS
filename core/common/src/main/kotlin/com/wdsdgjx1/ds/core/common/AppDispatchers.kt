package com.wdsdgjx1.ds.core.common

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers

interface AppDispatchers {
    val io: CoroutineDispatcher
    val default: CoroutineDispatcher
}

object DefaultAppDispatchers : AppDispatchers {
    override val io: CoroutineDispatcher = Dispatchers.IO
    override val default: CoroutineDispatcher = Dispatchers.Default
}

interface AppClock {
    fun nowMillis(): Long
}

object SystemAppClock : AppClock {
    override fun nowMillis(): Long = System.currentTimeMillis()
}
