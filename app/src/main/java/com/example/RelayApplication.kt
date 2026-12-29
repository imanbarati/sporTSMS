package com.example

import android.app.Application
import android.content.Context
import com.example.data.db.ForwardLogRepository
import com.example.data.db.RelayDatabase
import com.example.data.settings.SettingsRepository
import com.example.data.telegram.TelegramApiClient
import com.example.sms.RelayNotificationHelper
import com.example.sms.SmsForwarder

class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    val database: RelayDatabase = RelayDatabase.getInstance(appContext)
    val settingsRepository: SettingsRepository = SettingsRepository(appContext)
    val logRepository: ForwardLogRepository = ForwardLogRepository(database.forwardLogDao())
    val telegramApiClient: TelegramApiClient = TelegramApiClient()
    val smsForwarder: SmsForwarder = SmsForwarder(
        context = appContext,
        settingsRepository = settingsRepository,
        logRepository = logRepository,
        telegramApiClient = telegramApiClient
    )
}

class RelayApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        RelayNotificationHelper.ensureChannel(this)
    }
}
