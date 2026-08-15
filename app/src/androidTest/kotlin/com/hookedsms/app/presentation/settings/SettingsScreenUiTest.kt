package com.hookedsms.app.presentation.settings

import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.hookedsms.app.domain.model.AppSettings
import com.hookedsms.app.domain.model.SmsMessage
import com.hookedsms.app.domain.model.SyncOutcome
import com.hookedsms.app.domain.repository.SettingsRepository
import com.hookedsms.app.domain.repository.SmsSyncService
import com.hookedsms.app.domain.usecase.TestConnectionUseCase
import com.hookedsms.app.domain.usecase.UpdateSettingsUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Exercises [SettingsScreen] end-to-end against an in-memory [FakeSettingsRepository], so adding
 * a sender through the UI is verified by asserting it re-appears in the rendered list — the same
 * round trip a real DataStore-backed repository would produce.
 *
 * Uses hand-written fakes rather than a mocking framework: MockK's Android artifact transitively
 * pulls in its JVM-target module (a known multiplatform-publishing quirk), which crashes with
 * NoClassDefFoundError on-device. A fake sidesteps that entirely.
 */
@RunWith(AndroidJUnit4::class)
class SettingsScreenUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun addingASender_showsItInTheList() {
        val repository = FakeSettingsRepository()
        val viewModel = SettingsViewModel(
            settingsRepository = repository,
            updateSettings = UpdateSettingsUseCase(repository),
            testConnection = TestConnectionUseCase(repository, FakeSmsSyncService(SyncOutcome.Success)),
        )

        composeRule.setContent { SettingsScreen(viewModel = viewModel) }

        composeRule.onNodeWithText("Phone number (e.g. +15551234567)").performTextInput("+15551234567")
        composeRule.onNodeWithText("Add").performClick()

        composeRule.onNodeWithText("+15551234567").assertExists()
    }

    @Test
    fun testConnection_showsSuccessState() {
        val repository = FakeSettingsRepository(AppSettings(serverUrl = "https://example.com/webhook"))
        val smsSyncService = FakeSmsSyncService(SyncOutcome.Success)

        val viewModel = SettingsViewModel(
            settingsRepository = repository,
            updateSettings = UpdateSettingsUseCase(repository),
            testConnection = TestConnectionUseCase(repository, smsSyncService),
        )

        composeRule.setContent { SettingsScreen(viewModel = viewModel) }

        composeRule.onNodeWithTag(SETTINGS_LIST_TEST_TAG).performScrollToNode(hasText("Test connection"))
        composeRule.onNodeWithText("Test connection").performClick()

        composeRule.onNodeWithText("Connection successful").assertExists()
    }
}

private class FakeSettingsRepository(initial: AppSettings = AppSettings()) : SettingsRepository {
    private val state = MutableStateFlow(initial)

    override fun observeSettings() = state
    override suspend fun getSnapshot() = state.value

    override suspend fun updateAllowedSenders(senders: List<String>): Result<Unit> {
        state.value = state.value.copy(allowedSenders = senders)
        return Result.success(Unit)
    }

    override suspend fun updateMaxStoredMessages(limit: Int): Result<Unit> {
        state.value = state.value.copy(maxStoredMessages = limit)
        return Result.success(Unit)
    }

    override suspend fun updateServerUrl(url: String): Result<Unit> {
        state.value = state.value.copy(serverUrl = url)
        return Result.success(Unit)
    }

    override suspend fun updateHmacSecretKey(key: String): Result<Unit> {
        state.value = state.value.copy(hmacSecretKey = key)
        return Result.success(Unit)
    }

    override suspend fun updateCustomHeaders(headers: Map<String, String>): Result<Unit> {
        state.value = state.value.copy(customHeaders = headers)
        return Result.success(Unit)
    }
}

private class FakeSmsSyncService(private val outcome: SyncOutcome) : SmsSyncService {
    override suspend fun sync(message: SmsMessage, settings: AppSettings): SyncOutcome = outcome
    override suspend fun testConnection(settings: AppSettings): SyncOutcome = outcome
}
