package com.example.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ForwardLogDao {
    @Query("SELECT * FROM forward_logs ORDER BY receivedAt DESC")
    fun observeAll(): Flow<List<ForwardLogEntity>>

    @Query("SELECT * FROM forward_logs ORDER BY receivedAt DESC LIMIT :limit")
    fun observeRecent(limit: Int): Flow<List<ForwardLogEntity>>

    @Query("SELECT * FROM forward_logs WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): ForwardLogEntity?

    @Query("SELECT COUNT(*) FROM forward_logs WHERE status = :status AND isTest = 0")
    fun observeCountByStatus(status: String): Flow<Int>

    @Query("SELECT COUNT(*) FROM forward_logs WHERE isTest = 0")
    fun observeTotalForwardedCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(log: ForwardLogEntity): Long

    @Query(
        "UPDATE forward_logs SET status = :status, telegramMessageId = :messageId, " +
            "errorMessage = :errorMessage, forwardedAt = :forwardedAt WHERE id = :id"
    )
    suspend fun updateDeliveryResult(
        id: Long,
        status: String,
        messageId: Long?,
        errorMessage: String?,
        forwardedAt: Long?
    )

    @Query("DELETE FROM forward_logs WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM forward_logs")
    suspend fun deleteAll()
}
