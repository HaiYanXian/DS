package com.wdsdgjx1.ds

import android.app.Application
import com.wdsdgjx1.ds.core.data.db.DsDatabase
import com.wdsdgjx1.ds.core.data.pref.SettingsRepository
import com.wdsdgjx1.ds.core.data.repo.CountdownRepository
import com.wdsdgjx1.ds.core.data.repo.QuoteRepository
import com.wdsdgjx1.ds.feature.overlay.OverlayDeps
import com.wdsdgjx1.ds.core.common.AppLog

class DsApp : Application() {
    lateinit var settings: SettingsRepository
        private set
    lateinit var database: DsDatabase
        private set
    lateinit var quoteRepository: QuoteRepository
        private set
    lateinit var countdownRepository: CountdownRepository
        private set

    override fun onCreate() {
        super.onCreate()
        AppLog.file = java.io.File(filesDir, "logs/ds.log")
        settings = SettingsRepository.create(this)
        database = DsDatabase.create(this)
        quoteRepository = QuoteRepository(database.quoteCacheDao(), database.quoteCustomDao()) { System.currentTimeMillis() }
        countdownRepository = CountdownRepository(database.countdownDao())
        OverlayDeps.overlayDao = database.overlayDao()
        OverlayDeps.tokenTotalProvider = { database.tokenUsageDao().totalTokens() }
    }
}
