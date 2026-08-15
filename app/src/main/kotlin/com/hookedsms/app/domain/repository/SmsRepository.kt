package com.hookedsms.app.domain.repository

import com.hookedsms.app.domain.model.SmsMessage
import kotlinx.coroutines.flow.Flow

/** Local persistence port for intercepted messages. Implemented on top of Room. */
interface SmsRepository {

    /** Reactive stream of all stored messages, newest first. */
    fun observeMessages(): Flow<List<SmsMessage>>

    suspend fun getMessageById(id: String): SmsMessage?

    suspend fun existsById(id: String): Boolean

    /** Inserts [message] and evicts the oldest rows beyond [maxStoredMessages] (FIFO). */
    suspend fun saveMessage(message: SmsMessage, maxStoredMessages: Int): Result<Unit>

    suspend fun markSynced(id: String): Result<Unit>

    suspend fun markSyncFailed(id: String): Result<Unit>

    suspend fun incrementSyncAttempts(id: String): Result<Unit>
}
