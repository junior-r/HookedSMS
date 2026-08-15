package com.hookedsms.app.presentation.settings

import com.hookedsms.app.domain.model.AppSettings

data class SettingsUiState(
    val allowedSenders: List<String> = emptyList(),
    val maxStoredMessages: Int = AppSettings.DEFAULT_MAX_STORED_MESSAGES,
    val serverUrl: String = "",
    val hmacSecretKey: String = "",
    val customHeaders: Map<String, String> = emptyMap(),
    val testConnectionState: TestConnectionState = TestConnectionState.Idle,
    val fieldError: String? = null,
)

sealed interface TestConnectionState {
    data object Idle : TestConnectionState
    data object InProgress : TestConnectionState
    data object Success : TestConnectionState
    data class Failure(val reason: String) : TestConnectionState
}
