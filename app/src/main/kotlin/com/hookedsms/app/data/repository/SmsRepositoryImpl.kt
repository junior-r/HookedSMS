package com.hookedsms.app.data.repository

import com.hookedsms.app.data.local.SmsDao
import com.hookedsms.app.data.local.toDomain
import com.hookedsms.app.data.local.toEntity
import com.hookedsms.app.domain.model.SmsMessage
import com.hookedsms.app.domain.model.SyncStatus
import com.hookedsms.app.domain.repository.SmsRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class SmsRepositoryImpl @Inject constructor(
    private val smsDao: SmsDao,
) : SmsRepository {

    override fun observeMessages(): Flow<List<SmsMessage>> =
        smsDao.observeAll().map { entities -> entities.map { it.toDomain() } }

    override suspend fun getMessageById(id: String): SmsMessage? = smsDao.getById(id)?.toDomain()

    override suspend fun existsById(id: String): Boolean = smsDao.exists(id)

    override suspend fun saveMessage(message: SmsMessage, maxStoredMessages: Int): Result<Unit> = runCatching {
        smsDao.insertAndTrim(message.toEntity(), maxStoredMessages)
    }

    override suspend fun markSynced(id: String): Result<Unit> = runCatching {
        smsDao.updateSyncStatus(id, SyncStatus.SYNCED.name)
    }

    override suspend fun markSyncFailed(id: String): Result<Unit> = runCatching {
        smsDao.updateSyncStatus(id, SyncStatus.FAILED.name)
    }

    override suspend fun incrementSyncAttempts(id: String): Result<Unit> = runCatching {
        smsDao.incrementSyncAttempts(id)
    }
}
