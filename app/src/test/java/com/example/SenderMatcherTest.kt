package com.example

import com.example.data.model.MatchMode
import com.example.data.model.RelaySettings
import com.example.data.telegram.TelegramApiClient
import com.example.sms.MessageFormatter
import com.example.sms.SenderMatcher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SenderMatcherTest {

    @Test
    fun smartPhoneMatch_handlesCountryCodeAndFormatting() {
        assertTrue(
            SenderMatcher.matchesSender("+15551234567", "(555) 123-4567", MatchMode.SMART_PHONE)
        )
        assertTrue(
            SenderMatcher.matchesSender("5551234567", "+1-555-123-4567", MatchMode.SMART_PHONE)
        )
        assertFalse(
            SenderMatcher.matchesSender("+15559998888", "+15551234567", MatchMode.SMART_PHONE)
        )
    }

    @Test
    fun exactAndContainsMatch_workAsExpected() {
        assertTrue(SenderMatcher.matchesSender("CHASE", "chase", MatchMode.EXACT))
        assertFalse(SenderMatcher.matchesSender("CHASE-ALERT", "chase", MatchMode.EXACT))
        assertTrue(SenderMatcher.matchesSender("CHASE-ALERT", "chase", MatchMode.CONTAINS))
    }

    @Test
    fun shouldForward_checksEnabledConfiguredAndKeyword() {
        val base = RelaySettings(
            isForwardingEnabled = true,
            sourceNumber = "+15551234567",
            botToken = "123456789:ABCDEFGHIJKLMNOPQRSTUVWXYZ12345",
            telegramChatId = "-1001234567890",
            keywordFilter = "OTP"
        )
        assertTrue(SenderMatcher.shouldForward(base, "555-123-4567", "Your OTP is 441209"))
        assertFalse(SenderMatcher.shouldForward(base, "555-123-4567", "Welcome aboard!"))
        assertFalse(
            SenderMatcher.shouldForward(base.copy(isForwardingEnabled = false), "555-123-4567", "OTP 123")
        )
    }

    @Test
    fun telegramValidationAndRedaction_areSafe() {
        val validToken = "123456789:ABCDEFGHIJKLMNOPQRSTUVWXYZ12345"
        assertTrue(TelegramApiClient.isValidBotToken(validToken))
        assertFalse(TelegramApiClient.isValidBotToken("not-a-token"))
        assertFalse(TelegramApiClient.isValidBotToken("123:short/../../evil"))

        assertTrue(TelegramApiClient.isValidChatId("-1001234567890"))
        assertTrue(TelegramApiClient.isValidChatId("@my_relay_group"))
        assertFalse(TelegramApiClient.isValidChatId("javascript:alert(1)"))

        val leaked = "Failed calling https://api.telegram.org/bot$validToken/sendMessage"
        val sanitized = TelegramApiClient.sanitizeError(leaked, validToken)
        assertFalse(sanitized.contains(validToken))
        assertTrue(sanitized.contains("[REDACTED]"))
    }

    @Test
    fun messageFormatter_preservesSpecialCharsAsPlainText() {
        val settings = RelaySettings(
            sourceLabel = "Bank",
            includeLabel = true,
            includeSender = true,
            includeTimestamp = false
        )
        val formatted = MessageFormatter.formatForTelegram(
            settings = settings,
            sender = "+15551234567",
            body = "Code <4821> *do not share* _ever_",
            receivedAtMillis = 0L
        )
        assertEquals("[Bank]\nFrom: +15551234567\n\nCode <4821> *do not share* _ever_", formatted)
    }
}
