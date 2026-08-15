package com.hookedsms.app.domain.repository

import com.hookedsms.app.domain.model.AppSettings
import kotlinx.coroutines.flow.Flow

/** Persistence port for user-configurable settings. Implemented on top of DataStore. */
interface SettingsRepository {

    fun observeSettings(): Flow<AppSettings>

    suspend fun getSnapshot(): AppSettings

    suspend fun updateAllowedSenders(senders: List<String>): Result<Unit>

    suspend fun updateMaxStoredMessages(limit: Int): Result<Unit>

    suspend fun updateServerUrl(url: String): Result<Unit>

    suspend fun updateHmacSecretKey(key: String): Result<Unit>

    suspend fun updateCustomHeaders(headers: Map<String, String>): Result<Unit>
}
