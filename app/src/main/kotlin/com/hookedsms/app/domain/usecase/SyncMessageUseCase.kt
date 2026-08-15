package com.hookedsms.app.domain.usecase

import com.hookedsms.app.core.logging.LogTags
import com.hookedsms.app.domain.logging.AppLogger
import com.hookedsms.app.domain.logging.NoOpAppLogger
import com.hookedsms.app.domain.model.SyncOutcome
import com.hookedsms.app.domain.repository.SettingsRepository
import com.hookedsms.app.domain.repository.SmsRepository
import com.hookedsms.app.domain.repository.SmsSyncService
import javax.inject.Inject

/**
 * Uploads a single stored message and reconciles local sync state with the outcome. Called from
 * [com.hookedsms.app.worker.SmsSyncWorker], which maps [SyncOutcome] to a WorkManager Result
 * (retry vs. permanent failure vs. success).
 */
class SyncMessageUseCase @Inject constructor(
    private val smsRepository: SmsRepository,
    private val settingsRepository: SettingsRepository,
    private val smsSyncService: SmsSyncService,
    private val logger: AppLogger = NoOpAppLogger(),
) {

    suspend operator fun invoke(messageId: String): SyncOutcome {
        val message = smsRepository.getMessageById(messageId)
        if (message == null) {
            logger.e(TAG, "Cannot sync $messageId: message no longer exists locally")
            return SyncOutcome.PermanentFailure("Message $messageId no longer exists locally")
        }

        val settings = settingsRepository.getSnapshot()
        if (settings.serverUrl.isBlank()) {
            logger.e(TAG, "Cannot sync $messageId: no server URL configured in Settings")
            return SyncOutcome.PermanentFailure("No server URL configured")
        }

        logger.d(TAG, "Syncing $messageId to ${settings.serverUrl}")
        return runCatching { smsSyncService.sync(message, settings) }
            .getOrElse { error ->
                logger.e(TAG, "Network exception syncing $messageId", error)
                SyncOutcome.RetryableFailure(error.message ?: "Unknown network error")
            }
            .also { outcome -> logOutcome(messageId, outcome) }
            .also { outcome -> reconcile(messageId, outcome) }
    }

    private fun logOutcome(messageId: String, outcome: SyncOutcome) {
        when (outcome) {
            is SyncOutcome.Success -> logger.d(TAG, "Synced $messageId successfully")
            is SyncOutcome.RetryableFailure -> logger.w(TAG, "Retryable failure syncing $messageId: ${outcome.reason}")
            is SyncOutcome.PermanentFailure -> logger.e(TAG, "Permanent failure syncing $messageId: ${outcome.reason}")
        }
    }

    private suspend fun reconcile(messageId: String, outcome: SyncOutcome) {
        when (outcome) {
            is SyncOutcome.Success -> smsRepository.markSynced(messageId)
            is SyncOutcome.RetryableFailure -> smsRepository.incrementSyncAttempts(messageId)
            is SyncOutcome.PermanentFailure -> smsRepository.markSyncFailed(messageId)
        }
    }

    private companion object {
        const val TAG = LogTags.SYNC_USE_CASE
    }
}
