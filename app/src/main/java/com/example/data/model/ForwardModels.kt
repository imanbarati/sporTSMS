package com.example.data.model

enum class MatchMode(val label: String, val helperText: String) {
    SMART_PHONE(
        label = "Smart Phone",
        helperText = "Matches digits regardless of +, spaces, dashes, or country code prefix."
    ),
    EXACT(
        label = "Exact",
        helperText = "Sender ID or number must match identically (case-insensitive)."
    ),
    CONTAINS(
        label = "Contains",
        helperText = "Forwards when sender ID or number contains this text."
    );

    companion object {
        fun fromName(name: String?): MatchMode =
            entries.firstOrNull { it.name == name } ?: SMART_PHONE
    }
}

enum class ForwardStatus {
    PENDING,
    SENT,
    FAILED;

    companion object {
        fun fromName(name: String?): ForwardStatus =
            entries.firstOrNull { it.name == name } ?: PENDING
    }
}

data class RelaySettings(
    val isForwardingEnabled: Boolean = false,
    val sourceNumber: String = "",
    val sourceLabel: String = "",
    val matchMode: MatchMode = MatchMode.SMART_PHONE,
    val keywordFilter: String = "",
    val botToken: String = "",
    val telegramChatId: String = "",
    val telegramThreadId: String = "",
    val includeSender: Boolean = true,
    val includeTimestamp: Boolean = true,
    val includeLabel: Boolean = true,
    val notifyOnSuccess: Boolean = false,
    val notifyOnFailure: Boolean = true,
    val tokenDecryptionFailed: Boolean = false
) {
    val isConfigured: Boolean
        get() = sourceNumber.isNotBlank() && botToken.isNotBlank() && telegramChatId.isNotBlank()

    val isTelegramReady: Boolean
        get() = botToken.isNotBlank() && telegramChatId.isNotBlank()

    fun maskedToken(): String {
        val trimmed = botToken.trim()
        if (trimmed.isEmpty()) return "Not set"
        val colonIndex = trimmed.indexOf(':')
        return if (colonIndex > 0 && trimmed.length > colonIndex + 6) {
            "${trimmed.substring(0, colonIndex + 1)}••••${trimmed.takeLast(4)}"
        } else {
            "••••••••"
        }
    }
}

data class TelegramBotInfo(
    val id: Long,
    val firstName: String,
    val username: String
)

data class DiscoveredChat(
    val chatId: String,
    val title: String,
    val type: String
)

sealed interface TelegramResult<out T> {
    data class Success<T>(val data: T) : TelegramResult<T>
    data class Error(val message: String, val httpCode: Int? = null) : TelegramResult<Nothing>
}
