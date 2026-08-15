package com.hookedsms.app.domain.usecase

import com.google.common.truth.Truth.assertThat
import com.hookedsms.app.domain.model.AppSettings
import com.hookedsms.app.domain.repository.SettingsRepository
import com.hookedsms.app.domain.repository.SmsRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test

class ProcessIncomingSmsUseCaseTest {

    private val smsRepository: SmsRepository = mockk(relaxed = true)
    private val settingsRepository: SettingsRepository = mockk()
    private lateinit var processIncomingSms: ProcessIncomingSmsUseCase

    @Before
    fun setUp() {
        processIncomingSms = ProcessIncomingSmsUseCase(
            smsRepository = smsRepository,
            settingsRepository = settingsRepository,
            generateMessageId = GenerateMessageIdUseCase(),
        )
    }

    @Test
    fun `message from a non-allowed sender is ignored`() = runTest {
        coEvery { settingsRepository.getSnapshot() } returns AppSettings(allowedSenders = listOf("+15551234567"))

        val result = processIncomingSms(sender = "+19998887777", body = "spam", timestampMillis = 1L)

        assertThat(result.getOrThrow()).isNull()
        coVerify(exactly = 0) { smsRepository.saveMessage(any(), any()) }
    }

    @Test
    fun `message with no allowed senders configured is ignored`() = runTest {
        coEvery { settingsRepository.getSnapshot() } returns AppSettings(allowedSenders = emptyList())

        val result = processIncomingSms(sender = "+15551234567", body = "hi", timestampMillis = 1L)

        assertThat(result.getOrThrow()).isNull()
    }

    @Test
    fun `allowed sender with differing formatting is normalized and accepted`() = runTest {
        coEvery { settingsRepository.getSnapshot() } returns AppSettings(allowedSenders = listOf("+1 (555) 123-4567"))
        coEvery { smsRepository.existsById(any()) } returns false
        coEvery { smsRepository.saveMessage(any(), any()) } returns Result.success(Unit)

        val result = processIncomingSms(sender = "15551234567", body = "hi", timestampMillis = 1L)

        assertThat(result.getOrThrow()).isNotNull()
        coVerify(exactly = 1) { smsRepository.saveMessage(any(), AppSettings.DEFAULT_MAX_STORED_MESSAGES) }
    }

    @Test
    fun `allowed sender saved with a country code matches an incoming number without one`() = runTest {
        coEvery { settingsRepository.getSnapshot() } returns AppSettings(allowedSenders = listOf("+15551234567"))
        coEvery { smsRepository.existsById(any()) } returns false
        coEvery { smsRepository.saveMessage(any(), any()) } returns Result.success(Unit)

        // Carriers commonly deliver originatingAddress as a bare local number, without the country code.
        val result = processIncomingSms(sender = "5551234567", body = "hi", timestampMillis = 1L)

        assertThat(result.getOrThrow()).isNotNull()
    }

    @Test
    fun `allowed sender saved without a country code matches an incoming number with one`() = runTest {
        coEvery { settingsRepository.getSnapshot() } returns AppSettings(allowedSenders = listOf("5551234567"))
        coEvery { smsRepository.existsById(any()) } returns false
        coEvery { smsRepository.saveMessage(any(), any()) } returns Result.success(Unit)

        val result = processIncomingSms(sender = "+15551234567", body = "hi", timestampMillis = 1L)

        assertThat(result.getOrThrow()).isNotNull()
    }

    @Test
    fun `very short allowed entries do not wildcard-match unrelated numbers`() = runTest {
        coEvery { settingsRepository.getSnapshot() } returns AppSettings(allowedSenders = listOf("4567"))

        val result = processIncomingSms(sender = "+15551234567", body = "hi", timestampMillis = 1L)

        assertThat(result.getOrThrow()).isNull()
    }

    @Test
    fun `short SMS gateway codes match exactly even though shorter than the suffix-match threshold`() = runTest {
        coEvery { settingsRepository.getSnapshot() } returns AppSettings(allowedSenders = listOf("2846"))
        coEvery { smsRepository.existsById(any()) } returns false
        coEvery { smsRepository.saveMessage(any(), any()) } returns Result.success(Unit)

        // Bank/OTP senders commonly use a short numeric code (e.g. "2846") instead of a full phone number.
        val result = processIncomingSms(sender = "2846", body = "Your code is 123456", timestampMillis = 1L)

        assertThat(result.getOrThrow()).isNotNull()
    }

    @Test
    fun `short allowed entry does not match a different short sender`() = runTest {
        coEvery { settingsRepository.getSnapshot() } returns AppSettings(allowedSenders = listOf("2846"))

        val result = processIncomingSms(sender = "1234", body = "hi", timestampMillis = 1L)

        assertThat(result.getOrThrow()).isNull()
    }

    @Test
    fun `duplicate message is not saved twice`() = runTest {
        coEvery { settingsRepository.getSnapshot() } returns AppSettings(allowedSenders = listOf("+15551234567"))
        coEvery { smsRepository.existsById(any()) } returns true

        val result = processIncomingSms(sender = "+15551234567", body = "hi", timestampMillis = 1L)

        assertThat(result.getOrThrow()).isNull()
        coVerify(exactly = 0) { smsRepository.saveMessage(any(), any()) }
    }
}
