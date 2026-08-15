package com.hookedsms.app.domain.usecase

import com.google.common.truth.Truth.assertThat
import com.hookedsms.app.domain.model.AppSettings
import com.hookedsms.app.domain.model.SmsMessage
import com.hookedsms.app.domain.model.SyncOutcome
import com.hookedsms.app.domain.repository.SettingsRepository
import com.hookedsms.app.domain.repository.SmsRepository
import com.hookedsms.app.domain.repository.SmsSyncService
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test

class SyncMessageUseCaseTest {

    private val smsRepository: SmsRepository = mockk(relaxed = true)
    private val settingsRepository: SettingsRepository = mockk()
    private val smsSyncService: SmsSyncService = mockk()
    private lateinit var syncMessage: SyncMessageUseCase

    private val message = SmsMessage(id = "abc", sender = "+15551234567", body = "hi", timestampMillis = 1L)
    private val settings = AppSettings(serverUrl = "https://example.com/webhook")

    @Before
    fun setUp() {
        syncMessage = SyncMessageUseCase(smsRepository, settingsRepository, smsSyncService)
        coEvery { smsRepository.getMessageById("abc") } returns message
        coEvery { settingsRepository.getSnapshot() } returns settings
    }

    @Test
    fun `successful upload marks the message as synced`() = runTest {
        coEvery { smsSyncService.sync(message, settings) } returns SyncOutcome.Success

        val outcome = syncMessage("abc")

        assertThat(outcome).isEqualTo(SyncOutcome.Success)
        coVerify(exactly = 1) { smsRepository.markSynced("abc") }
    }

    @Test
    fun `server 5xx increments attempts for a later retry`() = runTest {
        coEvery { smsSyncService.sync(message, settings) } returns SyncOutcome.RetryableFailure("Server error 503")

        syncMessage("abc")

        coVerify(exactly = 1) { smsRepository.incrementSyncAttempts("abc") }
        coVerify(exactly = 0) { smsRepository.markSyncFailed(any()) }
    }

    @Test
    fun `permanent failure marks the message as failed`() = runTest {
        coEvery { smsSyncService.sync(message, settings) } returns SyncOutcome.PermanentFailure("HTTP 400")

        syncMessage("abc")

        coVerify(exactly = 1) { smsRepository.markSyncFailed("abc") }
    }

    @Test
    fun `missing server url is a permanent failure without calling the network`() = runTest {
        coEvery { settingsRepository.getSnapshot() } returns AppSettings(serverUrl = "")

        val outcome = syncMessage("abc")

        assertThat(outcome).isInstanceOf(SyncOutcome.PermanentFailure::class.java)
        coVerify(exactly = 0) { smsSyncService.sync(any(), any()) }
    }

    @Test
    fun `missing local message is a permanent failure`() = runTest {
        coEvery { smsRepository.getMessageById("missing") } returns null

        val outcome = syncMessage("missing")

        assertThat(outcome).isInstanceOf(SyncOutcome.PermanentFailure::class.java)
    }
}
