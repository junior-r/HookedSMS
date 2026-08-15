package com.hookedsms.app.domain.usecase

import com.hookedsms.app.core.logging.LogTags
import com.hookedsms.app.domain.logging.AppLogger
import com.hookedsms.app.domain.logging.NoOpAppLogger
import com.hookedsms.app.domain.repository.SettingsRepository
import javax.inject.Inject

/** Groups all settings mutations behind validation so the UI layer never writes invalid state directly. */
class UpdateSettingsUseCase @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val logger: AppLogger = NoOpAppLogger(),
) {

    suspend fun updateAllowedSenders(senders: List<String>): Result<Unit> {
        val cleaned = senders.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        return settingsRepository.updateAllowedSenders(cleaned).logResult("allowed senders: $cleaned")
    }

    suspend fun updateMaxStoredMessages(limit: Int): Result<Unit> {
        if (limit <= 0) {
            logger.w(TAG, "Rejected max-stored-messages update: $limit is not > 0")
            return Result.failure(IllegalArgumentException("Message limit must be greater than zero"))
        }
        return settingsRepository.updateMaxStoredMessages(limit).logResult("max stored messages: $limit")
    }

    suspend fun updateServerUrl(url: String): Result<Unit> {
        val trimmed = url.trim()
        if (trimmed.isNotEmpty() && !trimmed.startsWith("http://") && !trimmed.startsWith("https://")) {
            logger.w(TAG, "Rejected server URL update: '$trimmed' has no http(s):// scheme")
            return Result.failure(IllegalArgumentException("Server URL must start with http:// or https://"))
        }
        return settingsRepository.updateServerUrl(trimmed).logResult("server URL: '$trimmed'")
    }

    suspend fun updateHmacSecretKey(key: String): Result<Unit> {
        val trimmed = key.trim()
        return settingsRepository.updateHmacSecretKey(trimmed).logResult("HMAC secret key (${trimmed.length} chars)")
    }

    suspend fun updateCustomHeaders(headers: Map<String, String>): Result<Unit> {
        val cleaned = headers.filterKeys { it.isNotBlank() }
        return settingsRepository.updateCustomHeaders(cleaned).logResult("custom headers: ${cleaned.keys}")
    }

    private fun Result<Unit>.logResult(description: String): Result<Unit> = also { result ->
        result.fold(
            onSuccess = { logger.d(TAG, "Updated $description") },
            onFailure = { error -> logger.e(TAG, "Failed to update $description", error) },
        )
    }

    private companion object {
        const val TAG = LogTags.SETTINGS
    }
}
