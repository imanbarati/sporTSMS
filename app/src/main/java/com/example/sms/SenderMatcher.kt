package com.example.sms

import com.example.data.model.MatchMode
import com.example.data.model.RelaySettings

object SenderMatcher {

    fun digitsOnly(value: String): String = value.filter { it.isDigit() }

    fun matchesSender(
        incomingSender: String,
        targetRule: String,
        matchMode: MatchMode
    ): Boolean {
        val sender = incomingSender.trim()
        val rule = targetRule.trim()
        if (sender.isEmpty() || rule.isEmpty()) return false

        return when (matchMode) {
            MatchMode.EXACT -> sender.equals(rule, ignoreCase = true)

            MatchMode.CONTAINS -> sender.contains(rule, ignoreCase = true)

            MatchMode.SMART_PHONE -> {
                val senderDigits = digitsOnly(sender)
                val ruleDigits = digitsOnly(rule)
                if (ruleDigits.isEmpty() || senderDigits.isEmpty()) {
                    // Fallback for alphanumeric sender IDs (e.g., "CHASE", "GOOGLE")
                    sender.equals(rule, ignoreCase = true)
                } else if (senderDigits == ruleDigits) {
                    true
                } else if (ruleDigits.length >= 7 && senderDigits.length >= 7) {
                    // Handle country code differences (e.g. +15551234567 vs 5551234567)
                    val compareLen = minOf(10, minOf(senderDigits.length, ruleDigits.length))
                    compareLen >= 7 &&
                        senderDigits.takeLast(compareLen) == ruleDigits.takeLast(compareLen)
                } else {
                    false
                }
            }
        }
    }

    fun matchesKeyword(body: String, keywordFilter: String): Boolean {
        val trimmed = keywordFilter.trim()
        if (trimmed.isEmpty()) return true
        return body.contains(trimmed, ignoreCase = true)
    }

    fun shouldForward(
        settings: RelaySettings,
        incomingSender: String,
        body: String
    ): Boolean {
        if (!settings.isForwardingEnabled || !settings.isConfigured) return false
        return matchesSender(incomingSender, settings.sourceNumber, settings.matchMode) &&
            matchesKeyword(body, settings.keywordFilter)
    }
}
