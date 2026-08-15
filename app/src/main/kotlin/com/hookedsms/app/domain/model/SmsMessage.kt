package com.hookedsms.app.domain.model

/**
 * A single intercepted SMS, independent of how it is persisted or transmitted.
 *
 * [id] is a deterministic SHA-256 hash of (timestamp + sender + body) rather than a random UUID,
 * so the same physical SMS always maps to the same id even if the receiver fires twice
 * (e.g. after a process restart) — this is what lets duplicate detection work without a
 * separate dedup table.
 */
data class SmsMessage(
    val id: String,
    val sender: String,
    val body: String,
    val timestampMillis: Long,
    val syncStatus: SyncStatus = SyncStatus.PENDING,
    val syncAttempts: Int = 0,
)
