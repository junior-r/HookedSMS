package com.hookedsms.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface SmsDao {

    @Query("SELECT * FROM sms_messages ORDER BY timestampMillis DESC")
    fun observeAll(): Flow<List<SmsEntity>>

    @Query("SELECT * FROM sms_messages WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): SmsEntity?

    @Query("SELECT EXISTS(SELECT 1 FROM sms_messages WHERE id = :id)")
    suspend fun exists(id: String): Boolean

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(entity: SmsEntity)

    @Query("SELECT COUNT(*) FROM sms_messages")
    suspend fun count(): Int

    @Query(
        """
        DELETE FROM sms_messages WHERE id IN (
            SELECT id FROM sms_messages ORDER BY timestampMillis ASC LIMIT :countToDelete
        )
        """
    )
    suspend fun deleteOldest(countToDelete: Int)

    @Query("UPDATE sms_messages SET syncStatus = :status WHERE id = :id")
    suspend fun updateSyncStatus(id: String, status: String)

    @Query("UPDATE sms_messages SET syncAttempts = syncAttempts + 1 WHERE id = :id")
    suspend fun incrementSyncAttempts(id: String)

    /** Inserts then evicts the oldest rows so the table never exceeds [maxStoredMessages] — the FIFO buffer. */
    @Transaction
    suspend fun insertAndTrim(entity: SmsEntity, maxStoredMessages: Int) {
        insert(entity)
        val overflow = count() - maxStoredMessages
        if (overflow > 0) {
            deleteOldest(overflow)
        }
    }
}
