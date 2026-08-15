package com.hookedsms.app.presentation.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hookedsms.app.domain.model.SyncOutcome
import com.hookedsms.app.domain.repository.SettingsRepository
import com.hookedsms.app.domain.usecase.TestConnectionUseCase
import com.hookedsms.app.domain.usecase.UpdateSettingsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val updateSettings: UpdateSettingsUseCase,
    private val testConnection: TestConnectionUseCase,
) : ViewModel() {

    private val testConnectionState = MutableStateFlow<TestConnectionState>(TestConnectionState.Idle)
    private val fieldError = MutableStateFlow<String?>(null)

    val uiState: StateFlow<SettingsUiState> = combine(
        settingsRepository.observeSettings(),
        testConnectionState,
        fieldError,
    ) { settings, testState, error ->
        SettingsUiState(
            allowedSenders = settings.allowedSenders,
            maxStoredMessages = settings.maxStoredMessages,
            serverUrl = settings.serverUrl,
            hmacSecretKey = settings.hmacSecretKey,
            customHeaders = settings.customHeaders,
            testConnectionState = testState,
            fieldError = error,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SettingsUiState())

    fun addSender(sender: String) = launchUpdate {
        updateSettings.updateAllowedSenders(uiState.value.allowedSenders + sender)
    }

    fun removeSender(sender: String) = launchUpdate {
        updateSettings.updateAllowedSenders(uiState.value.allowedSenders - sender)
    }

    fun updateMaxStoredMessages(limit: Int) = launchUpdate {
        updateSettings.updateMaxStoredMessages(limit)
    }

    fun updateServerUrl(url: String) = launchUpdate {
        updateSettings.updateServerUrl(url)
    }

    fun updateHmacSecretKey(key: String) = launchUpdate {
        updateSettings.updateHmacSecretKey(key)
    }

    fun addHeader(key: String, value: String) = launchUpdate {
        updateSettings.updateCustomHeaders(uiState.value.customHeaders + (key to value))
    }

    fun removeHeader(key: String) = launchUpdate {
        updateSettings.updateCustomHeaders(uiState.value.customHeaders - key)
    }

    fun testConnectionClicked() {
        viewModelScope.launch {
            testConnectionState.value = TestConnectionState.InProgress
            testConnectionState.value = when (val outcome = testConnection()) {
                is SyncOutcome.Success -> TestConnectionState.Success
                is SyncOutcome.RetryableFailure -> TestConnectionState.Failure(outcome.reason)
                is SyncOutcome.PermanentFailure -> TestConnectionState.Failure(outcome.reason)
            }
        }
    }

    fun clearFieldError() {
        fieldError.value = null
    }

    private fun launchUpdate(block: suspend () -> Result<Unit>) {
        viewModelScope.launch {
            block().onFailure { error -> fieldError.value = error.message }
        }
    }
}
