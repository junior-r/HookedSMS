package com.hookedsms.app.domain.repository

import com.hookedsms.app.domain.model.AppSettings
import com.hookedsms.app.domain.model.SmsMessage
import com.hookedsms.app.domain.model.SyncOutcome

/**
 * Port for forwarding a message to the remote server. The domain layer only knows it hands
 * over a message and settings and gets back a tri-state outcome — the HTTP client, HMAC
 * signing, and header wiring are all data-layer details behind this interface.
 */
interface SmsSyncService {
    suspend fun sync(message: SmsMessage, settings: AppSettings): SyncOutcome

    /** Sends a placeholder payload to [settings]'s server, used by the settings "Test connection" action. */
    suspend fun testConnection(settings: AppSettings): SyncOutcome
}
