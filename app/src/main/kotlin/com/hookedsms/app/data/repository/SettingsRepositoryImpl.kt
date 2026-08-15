package com.hookedsms.app.data.repository

import com.hookedsms.app.data.preferences.SettingsDataStore
import com.hookedsms.app.domain.model.AppSettings
import com.hookedsms.app.domain.repository.SettingsRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow

class SettingsRepositoryImpl @Inject constructor(
    private val settingsDataStore: SettingsDataStore,
) : SettingsRepository {

    override fun observeSettings(): Flow<AppSettings> = settingsDataStore.settingsFlow

    override suspend fun getSnapshot(): AppSettings = settingsDataStore.getSnapshot()

    override suspend fun updateAllowedSenders(senders: List<String>): Result<Unit> = runCatching {
        settingsDataStore.updateAllowedSenders(senders)
    }

    override suspend fun updateMaxStoredMessages(limit: Int): Result<Unit> = runCatching {
        settingsDataStore.updateMaxStoredMessages(limit)
    }

    override suspend fun updateServerUrl(url: String): Result<Unit> = runCatching {
        settingsDataStore.updateServerUrl(url)
    }

    override suspend fun updateHmacSecretKey(key: String): Result<Unit> = runCatching {
        settingsDataStore.updateHmacSecretKey(key)
    }

    override suspend fun updateCustomHeaders(headers: Map<String, String>): Result<Unit> = runCatching {
        settingsDataStore.updateCustomHeaders(headers)
    }
}
