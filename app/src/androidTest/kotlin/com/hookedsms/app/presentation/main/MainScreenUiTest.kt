package com.hookedsms.app.presentation.main

import android.Manifest
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.rule.GrantPermissionRule
import com.hookedsms.app.domain.model.SmsMessage
import com.hookedsms.app.domain.repository.SmsRepository
import com.hookedsms.app.domain.usecase.GetMessagesUseCase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Exercises [MainScreen] end-to-end through its real Compose tree, injecting a hand-built
 * [MainViewModel] instead of going through Hilt — the screen accepts the view model as a
 * parameter with a `hiltViewModel()` default, so tests can substitute it directly.
 *
 * Uses a hand-written [FakeSmsRepository] rather than a mocking framework: MockK's Android
 * artifact transitively pulls in its JVM-target module (a known multiplatform-publishing quirk),
 * which crashes with NoClassDefFoundError on-device. A fake sidesteps that entirely.
 */
@RunWith(AndroidJUnit4::class)
class MainScreenUiTest {

    @get:Rule
    val permissionRule: GrantPermissionRule =
        GrantPermissionRule.grant(Manifest.permission.RECEIVE_SMS, Manifest.permission.READ_SMS)

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun emptyMessageList_showsEmptyState() {
        val viewModel = buildViewModel(MutableStateFlow(emptyList()))

        composeRule.setContent { MainScreen(viewModel = viewModel) }

        composeRule.onNodeWithText("No messages yet").assertExists()
    }

    @Test
    fun incomingMessage_isRenderedInTheList() {
        val message = SmsMessage(id = "1", sender = "+15551234567", body = "Your OTP is 123456", timestampMillis = 0L)
        val viewModel = buildViewModel(MutableStateFlow(listOf(message)))

        composeRule.setContent { MainScreen(viewModel = viewModel) }

        composeRule.onNodeWithText("+15551234567").assertExists()
        composeRule.onNodeWithText("Your OTP is 123456").assertExists()
    }

    private fun buildViewModel(messagesFlow: MutableStateFlow<List<SmsMessage>>): MainViewModel =
        MainViewModel(GetMessagesUseCase(FakeSmsRepository(messagesFlow)))
}

private class FakeSmsRepository(
    private val messagesFlow: MutableStateFlow<List<SmsMessage>>,
) : SmsRepository {
    override fun observeMessages(): Flow<List<SmsMessage>> = messagesFlow
    override suspend fun getMessageById(id: String): SmsMessage? = messagesFlow.value.find { it.id == id }
    override suspend fun existsById(id: String): Boolean = messagesFlow.value.any { it.id == id }

    override suspend fun saveMessage(message: SmsMessage, maxStoredMessages: Int): Result<Unit> {
        messagesFlow.value = (messagesFlow.value + message).takeLast(maxStoredMessages)
        return Result.success(Unit)
    }

    override suspend fun markSynced(id: String): Result<Unit> = Result.success(Unit)
    override suspend fun markSyncFailed(id: String): Result<Unit> = Result.success(Unit)
    override suspend fun incrementSyncAttempts(id: String): Result<Unit> = Result.success(Unit)
}
