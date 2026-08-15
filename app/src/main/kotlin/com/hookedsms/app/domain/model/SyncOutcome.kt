package com.hookedsms.app.domain.model

/** Result of a single remote sync attempt, distinguishing retryable failures from permanent ones. */
sealed interface SyncOutcome {
    data object Success : SyncOutcome
    data class RetryableFailure(val reason: String) : SyncOutcome
    data class PermanentFailure(val reason: String) : SyncOutcome
}
