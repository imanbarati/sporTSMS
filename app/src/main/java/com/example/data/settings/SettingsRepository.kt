package com.example.data.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.MatchMode
import com.example.data.model.RelaySettings
import com.example.data.security.TokenCipher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.relayDataStore: DataStore<Preferences> by preferencesDataStore(name = "relay_settings")

class SettingsRepository(private val context: Context) {

    private object Keys {
        val FORWARDING_ENABLED = booleanPreferencesKey("forwarding_enabled")
        val SOURCE_NUMBER = stringPreferencesKey("source_number")
        val SOURCE_LABEL = stringPreferencesKey("source_label")
        val MATCH_MODE = stringPreferencesKey("match_mode")
        val KEYWORD_FILTER = stringPreferencesKey("keyword_filter")
        val ENCRYPTED_BOT_TOKEN = stringPreferencesKey("encrypted_bot_token")
        val TELEGRAM_CHAT_ID = stringPreferencesKey("telegram_chat_id")
        val TELEGRAM_THREAD_ID = stringPreferencesKey("telegram_thread_id")
        val INCLUDE_SENDER = booleanPreferencesKey("include_sender")
        val INCLUDE_TIMESTAMP = booleanPreferencesKey("include_timestamp")
        val INCLUDE_LABEL = booleanPreferencesKey("include_label")
        val NOTIFY_ON_SUCCESS = booleanPreferencesKey("notify_on_success")
        val NOTIFY_ON_FAILURE = booleanPreferencesKey("notify_on_failure")
    }

    val settingsFlow: Flow<RelaySettings> = context.relayDataStore.data
        .catch { exception ->
            if (exception is IOException) emit(emptyPreferences()) else throw exception
        }
        .map { prefs ->
            val rawEncrypted = prefs[Keys.ENCRYPTED_BOT_TOKEN].orEmpty()
            val (token, decryptOk) = TokenCipher.decrypt(rawEncrypted)
            RelaySettings(
                isForwardingEnabled = prefs[Keys.FORWARDING_ENABLED] ?: false,
                sourceNumber = prefs[Keys.SOURCE_NUMBER].orEmpty(),
                sourceLabel = prefs[Keys.SOURCE_LABEL].orEmpty(),
                matchMode = MatchMode.fromName(prefs[Keys.MATCH_MODE]),
                keywordFilter = prefs[Keys.KEYWORD_FILTER].orEmpty(),
                botToken = token,
                telegramChatId = prefs[Keys.TELEGRAM_CHAT_ID].orEmpty(),
                telegramThreadId = prefs[Keys.TELEGRAM_THREAD_ID].orEmpty(),
                includeSender = prefs[Keys.INCLUDE_SENDER] ?: true,
                includeTimestamp = prefs[Keys.INCLUDE_TIMESTAMP] ?: true,
                includeLabel = prefs[Keys.INCLUDE_LABEL] ?: true,
                notifyOnSuccess = prefs[Keys.NOTIFY_ON_SUCCESS] ?: false,
                notifyOnFailure = prefs[Keys.NOTIFY_ON_FAILURE] ?: true,
                tokenDecryptionFailed = rawEncrypted.isNotEmpty() && !decryptOk
            )
        }

    suspend fun getSettings(): RelaySettings = settingsFlow.first()

    suspend fun saveSettings(settings: RelaySettings) {
        val encryptedToken = if (settings.botToken.isNotBlank()) {
            TokenCipher.encrypt(settings.botToken.trim())
        } else {
            ""
        }
        context.relayDataStore.edit { prefs ->
            prefs[Keys.FORWARDING_ENABLED] = settings.isForwardingEnabled
            prefs[Keys.SOURCE_NUMBER] = settings.sourceNumber.trim()
            prefs[Keys.SOURCE_LABEL] = settings.sourceLabel.trim()
            prefs[Keys.MATCH_MODE] = settings.matchMode.name
            prefs[Keys.KEYWORD_FILTER] = settings.keywordFilter.trim()
            prefs[Keys.ENCRYPTED_BOT_TOKEN] = encryptedToken
            prefs[Keys.TELEGRAM_CHAT_ID] = settings.telegramChatId.trim()
            prefs[Keys.TELEGRAM_THREAD_ID] = settings.telegramThreadId.trim()
            prefs[Keys.INCLUDE_SENDER] = settings.includeSender
            prefs[Keys.INCLUDE_TIMESTAMP] = settings.includeTimestamp
            prefs[Keys.INCLUDE_LABEL] = settings.includeLabel
            prefs[Keys.NOTIFY_ON_SUCCESS] = settings.notifyOnSuccess
            prefs[Keys.NOTIFY_ON_FAILURE] = settings.notifyOnFailure
        }
    }

    suspend fun setForwardingEnabled(enabled: Boolean) {
        context.relayDataStore.edit { prefs ->
            prefs[Keys.FORWARDING_ENABLED] = enabled
        }
    }
}
