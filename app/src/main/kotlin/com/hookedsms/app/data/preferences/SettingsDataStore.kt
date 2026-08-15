package com.hookedsms.app.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.hookedsms.app.domain.model.AppSettings
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "hooked_sms_settings")

/** Thin persistence wrapper around Jetpack DataStore; [com.hookedsms.app.data.repository.SettingsRepositoryImpl] adapts this to the domain port. */
@Singleton
class SettingsDataStore @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val json = Json { ignoreUnknownKeys = true }

    private object Keys {
        val ALLOWED_SENDERS = stringPreferencesKey("allowed_senders")
        val MAX_STORED_MESSAGES = intPreferencesKey("max_stored_messages")
        val SERVER_URL = stringPreferencesKey("server_url")
        val HMAC_SECRET_KEY = stringPreferencesKey("hmac_secret_key")
        val CUSTOM_HEADERS = stringPreferencesKey("custom_headers")
    }

    val settingsFlow: Flow<AppSettings> = context.dataStore.data
        .catch { error ->
            if (error is IOException) emit(emptyPreferences()) else throw error
        }
        .map { preferences -> preferences.toAppSettings() }

    suspend fun getSnapshot(): AppSettings = settingsFlow.first()

    suspend fun updateAllowedSenders(senders: List<String>) {
        context.dataStore.edit { it[Keys.ALLOWED_SENDERS] = json.encodeToString(senders) }
    }

    suspend fun updateMaxStoredMessages(limit: Int) {
        context.dataStore.edit { it[Keys.MAX_STORED_MESSAGES] = limit }
    }

    suspend fun updateServerUrl(url: String) {
        context.dataStore.edit { it[Keys.SERVER_URL] = url }
    }

    suspend fun updateHmacSecretKey(key: String) {
        context.dataStore.edit { it[Keys.HMAC_SECRET_KEY] = key }
    }

    suspend fun updateCustomHeaders(headers: Map<String, String>) {
        context.dataStore.edit { it[Keys.CUSTOM_HEADERS] = json.encodeToString(headers) }
    }

    private fun Preferences.toAppSettings(): AppSettings = AppSettings(
        allowedSenders = this[Keys.ALLOWED_SENDERS]?.decodeListOrDefault() ?: emptyList(),
        maxStoredMessages = this[Keys.MAX_STORED_MESSAGES] ?: AppSettings.DEFAULT_MAX_STORED_MESSAGES,
        serverUrl = this[Keys.SERVER_URL] ?: "",
        hmacSecretKey = this[Keys.HMAC_SECRET_KEY] ?: "",
        customHeaders = this[Keys.CUSTOM_HEADERS]?.decodeMapOrDefault() ?: emptyMap(),
    )

    private fun String.decodeListOrDefault(): List<String> =
        runCatching { json.decodeFromString<List<String>>(this) }.getOrDefault(emptyList())

    private fun String.decodeMapOrDefault(): Map<String, String> =
        runCatching { json.decodeFromString<Map<String, String>>(this) }.getOrDefault(emptyMap())
}
