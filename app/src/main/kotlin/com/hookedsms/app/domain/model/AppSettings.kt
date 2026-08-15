package com.hookedsms.app.domain.model

/** User-configurable behavior, persisted via DataStore. */
data class AppSettings(
    val allowedSenders: List<String> = emptyList(),
    val maxStoredMessages: Int = DEFAULT_MAX_STORED_MESSAGES,
    val serverUrl: String = "",
    val hmacSecretKey: String = "",
    val customHeaders: Map<String, String> = emptyMap(),
) {
    companion object {
        const val DEFAULT_MAX_STORED_MESSAGES = 500
    }
}
