package com.example.sms

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import com.example.RelayApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

class SmsReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return

        val smsMessages = Telephony.Sms.Intents.getMessagesFromIntent(intent)
        if (smsMessages.isNullOrEmpty()) return

        // Reassemble multi-part SMS segments grouped by sender address
        data class GroupedSms(
            val sender: String,
            val bodyBuilder: StringBuilder,
            val timestamp: Long
        )

        val grouped = LinkedHashMap<String, GroupedSms>()
        for (sms in smsMessages) {
            val sender = sms.displayOriginatingAddress ?: sms.originatingAddress ?: continue
            val partBody = sms.displayMessageBody ?: sms.messageBody ?: ""
            val existing = grouped[sender]
            if (existing == null) {
                grouped[sender] = GroupedSms(
                    sender = sender,
                    bodyBuilder = StringBuilder(partBody),
                    timestamp = sms.timestampMillis.takeIf { it > 0L } ?: System.currentTimeMillis()
                )
            } else {
                existing.bodyBuilder.append(partBody)
            }
        }
        if (grouped.isEmpty()) return

        val app = context.applicationContext as? RelayApplication ?: return
        val pendingResult = goAsync()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        scope.launch {
            try {
                withTimeoutOrNull(8_500L) {
                    grouped.values.forEach { message ->
                        app.container.smsForwarder.handleIncomingSms(
                            sender = message.sender,
                            body = message.bodyBuilder.toString(),
                            receivedAtMillis = message.timestamp
                        )
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
