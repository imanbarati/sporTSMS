package com.example.sms

import com.example.data.model.RelaySettings
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object MessageFormatter {
    private val timestampFormat: SimpleDateFormat
        get() = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())

    fun formatForTelegram(
        settings: RelaySettings,
        sender: String,
        body: String,
        receivedAtMillis: Long,
        labelOverride: String? = null
    ): String {
        val lines = mutableListOf<String>()
        val label = (labelOverride ?: settings.sourceLabel).trim()

        if (settings.includeLabel && label.isNotEmpty()) {
            lines.add("[$label]")
        }
        if (settings.includeSender) {
            lines.add("From: $sender")
        }
        if (settings.includeTimestamp) {
            lines.add("Time: ${timestampFormat.format(Date(receivedAtMillis))}")
        }

        return if (lines.isNotEmpty()) {
            lines.joinToString("\n") + "\n\n" + body
        } else {
            body
        }
    }

    fun buildTestMessageBody(settings: RelaySettings): String {
        val target = settings.sourceNumber.ifBlank { "(not configured)" }
        return "RelaySMS test message — Telegram group connection is working. Watching sender: $target"
    }
}
