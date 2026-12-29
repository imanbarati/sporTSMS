package com.example.data.db

import com.example.data.model.ForwardStatus
import kotlinx.coroutines.flow.Flow

class ForwardLogRepository(private val dao: ForwardLogDao) {
    val allLogs: Flow<List<ForwardLogEntity>> = dao.observeAll()
    val recentLogs: Flow<List<ForwardLogEntity>> = dao.observeRecent(limit = 3)
    val sentCount: Flow<Int> = dao.observeCountByStatus(ForwardStatus.SENT.name)
    val failedCount: Flow<Int> = dao.observeCountByStatus(ForwardStatus.FAILED.name)
    val totalCount: Flow<Int> = dao.observeTotalForwardedCount()

    suspend fun getById(id: Long): ForwardLogEntity? = dao.getById(id)

    suspend fun insertPending(
        sender: String,
        senderLabel: String,
        body: String,
        chatId: String,
        receivedAt: Long,
        isTest: Boolean = false
    ): Long = dao.insert(
        ForwardLogEntity(
            sender = sender,
            senderLabel = senderLabel,
            body = body,
            status = ForwardStatus.PENDING.name,
            telegramChatId = chatId,
            receivedAt = receivedAt,
            isTest = isTest
        )
    )

    suspend fun markSent(id: Long, telegramMessageId: Long?) {
        dao.updateDeliveryResult(
            id = id,
            status = ForwardStatus.SENT.name,
            messageId = telegramMessageId,
            errorMessage = null,
            forwardedAt = System.currentTimeMillis()
        )
    }

    suspend fun markFailed(id: Long, errorMessage: String) {
        dao.updateDeliveryResult(
            id = id,
            status = ForwardStatus.FAILED.name,
            messageId = null,
            errorMessage = errorMessage,
            forwardedAt = null
        )
    }

    suspend fun markPending(id: Long) {
        dao.updateDeliveryResult(
            id = id,
            status = ForwardStatus.PENDING.name,
            messageId = null,
            errorMessage = null,
            forwardedAt = null
        )
    }

    suspend fun deleteById(id: Long) = dao.deleteById(id)

    suspend fun clearAll() = dao.deleteAll()
}
