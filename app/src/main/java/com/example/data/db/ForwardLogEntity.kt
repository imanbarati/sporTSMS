package com.example.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "forward_logs")
data class ForwardLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val sender: String,
    val senderLabel: String = "",
    val body: String,
    val status: String,
    val telegramChatId: String,
    val telegramMessageId: Long? = null,
    val errorMessage: String? = null,
    val receivedAt: Long = System.currentTimeMillis(),
    val forwardedAt: Long? = null,
    val isTest: Boolean = false
)
