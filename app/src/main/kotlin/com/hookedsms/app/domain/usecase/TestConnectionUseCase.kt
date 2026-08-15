package com.hookedsms.app.domain.usecase

import com.hookedsms.app.core.logging.LogTags
import com.hookedsms.app.domain.logging.AppLogger
import com.hookedsms.app.domain.logging.NoOpAppLogger
import com.hookedsms.app.domain.model.SyncOutcome
import com.hookedsms.app.domain.repository.SettingsRepository
import com.hookedsms.app.domain.repository.SmsSyncService
import javax.inject.Inject

/** Backs the Settings screen's "Test connection" button: sends a mock signed payload to the configured server. */
class TestConnectionUseCase @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val smsSyncService: SmsSyncService,
    private val logger: AppLogger = NoOpAppLogger(),
) {

    suspend operator fun invoke(): SyncOutcome {
        val settings = settingsRepository.getSnapshot()
        if (settings.serverUrl.isBlank()) {
            logger.e(TAG, "Test connection aborted: no server URL configured")
            return SyncOutcome.PermanentFailure("No server URL configured")
        }

        logger.d(TAG, "Testing connection to ${settings.serverUrl}")
        return runCatching { smsSyncService.testConnection(settings) }
            .getOrElse { error ->
                logger.e(TAG, "Test connection threw an exception", error)
                SyncOutcome.PermanentFailure(error.message ?: "Unknown error")
            }
            .also { outcome -> logger.d(TAG, "Test connection result: $outcome") }
    }

    private companion object {
        const val TAG = LogTags.TEST_CONNECTION
    }
}
