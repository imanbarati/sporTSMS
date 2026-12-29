package com.example.sms

import android.content.Context
import com.example.data.db.ForwardLogRepository
import com.example.data.model.RelaySettings
import com.example.data.model.TelegramResult
import com.example.data.settings.SettingsRepository
import com.example.data.telegram.TelegramApiClient

class SmsForwarder(
    private val context: Context,
    private val settingsRepository: SettingsRepository,
    private val logRepository: ForwardLogRepository,
    private val telegramApiClient: TelegramApiClient
) {
    suspend fun handleIncomingSms(sender: String, body: String, receivedAtMillis: Long) {
        val settings = settingsRepository.getSettings()
        if (!SenderMatcher.shouldForward(settings, sender, body)) {
            return
        }

        val logId = logRepository.insertPending(
            sender = sender,
            senderLabel = settings.sourceLabel,
            body = body,
            chatId = settings.telegramChatId,
            receivedAt = receivedAtMillis,
            isTest = false
        )

        val formatted = MessageFormatter.formatForTelegram(
            settings = settings,
            sender = sender,
            body = body,
            receivedAtMillis = receivedAtMillis
        )

        when (
            val result = telegramApiClient.sendMessage(
                rawToken = settings.botToken,
                rawChatId = settings.telegramChatId,
                rawThreadId = settings.telegramThreadId,
                text = formatted
            )
        ) {
            is TelegramResult.Success -> {
                logRepository.markSent(logId, result.data)
                if (settings.notifyOnSuccess) {
                    RelayNotificationHelper.notifyForwarded(context, sender, true, "")
                }
            }

            is TelegramResult.Error -> {
                logRepository.markFailed(logId, result.message)
                if (settings.notifyOnFailure) {
                    RelayNotificationHelper.notifyForwarded(context, sender, false, result.message)
                }
            }
        }
    }

    suspend fun retryLog(logId: Long): TelegramResult<Long?> {
        val log = logRepository.getById(logId)
            ?: return TelegramResult.Error("Log entry no longer exists.")
        val settings = settingsRepository.getSettings()
        if (!settings.isTelegramReady) {
            return TelegramResult.Error("Configure your Bot Token and Group Chat ID in Setup first.")
        }

        logRepository.markPending(logId)
        val formatted = MessageFormatter.formatForTelegram(
            settings = settings,
            sender = log.sender,
            body = log.body,
            receivedAtMillis = log.receivedAt,
            labelOverride = log.senderLabel.ifBlank { settings.sourceLabel }
        )
        return when (
            val result = telegramApiClient.sendMessage(
                rawToken = settings.botToken,
                rawChatId = settings.telegramChatId,
                rawThreadId = settings.telegramThreadId,
                text = formatted
            )
        ) {
            is TelegramResult.Success -> {
                logRepository.markSent(logId, result.data)
                result
            }

            is TelegramResult.Error -> {
                logRepository.markFailed(logId, result.message)
                result
            }
        }
    }

    suspend fun sendTestMessage(settingsOverride: RelaySettings? = null): TelegramResult<Long?> {
        val settings = settingsOverride ?: settingsRepository.getSettings()
        if (!settings.isTelegramReady) {
            return TelegramResult.Error("Enter both Bot Token and Group Chat ID first.")
        }
        val now = System.currentTimeMillis()
        val testSender = settings.sourceNumber.ifBlank { "RelaySMS Test" }
        val testBody = MessageFormatter.buildTestMessageBody(settings)
        val logId = logRepository.insertPending(
            sender = testSender,
            senderLabel = "Test Ping",
            body = testBody,
            chatId = settings.telegramChatId,
            receivedAt = now,
            isTest = true
        )
        val formatted = MessageFormatter.formatForTelegram(
            settings = settings,
            sender = testSender,
            body = testBody,
            receivedAtMillis = now,
            labelOverride = "RelaySMS Test"
        )
        return when (
            val result = telegramApiClient.sendMessage(
                rawToken = settings.botToken,
                rawChatId = settings.telegramChatId,
                rawThreadId = settings.telegramThreadId,
                text = formatted
            )
        ) {
            is TelegramResult.Success -> {
                logRepository.markSent(logId, result.data)
                result
            }

            is TelegramResult.Error -> {
                logRepository.markFailed(logId, result.message)
                result
            }
        }
    }
}
