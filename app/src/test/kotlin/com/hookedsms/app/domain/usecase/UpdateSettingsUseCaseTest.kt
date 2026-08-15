package com.hookedsms.app.domain.usecase

import com.google.common.truth.Truth.assertThat
import com.hookedsms.app.domain.repository.SettingsRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test

class UpdateSettingsUseCaseTest {

    private val settingsRepository: SettingsRepository = mockk()
    private lateinit var updateSettings: UpdateSettingsUseCase

    @Before
    fun setUp() {
        updateSettings = UpdateSettingsUseCase(settingsRepository)
        coEvery { settingsRepository.updateServerUrl(any()) } returns Result.success(Unit)
        coEvery { settingsRepository.updateMaxStoredMessages(any()) } returns Result.success(Unit)
        coEvery { settingsRepository.updateAllowedSenders(any()) } returns Result.success(Unit)
    }

    @Test
    fun `blank and duplicate senders are cleaned before persisting`() = runTest {
        updateSettings.updateAllowedSenders(listOf(" +1555 ", "", "+1555"))

        coVerify(exactly = 1) { settingsRepository.updateAllowedSenders(listOf("+1555")) }
    }

    @Test
    fun `zero or negative message limit is rejected`() = runTest {
        val result = updateSettings.updateMaxStoredMessages(0)

        assertThat(result.isFailure).isTrue()
        coVerify(exactly = 0) { settingsRepository.updateMaxStoredMessages(any()) }
    }

    @Test
    fun `server url without a scheme is rejected`() = runTest {
        val result = updateSettings.updateServerUrl("example.com/webhook")

        assertThat(result.isFailure).isTrue()
    }

    @Test
    fun `valid https server url is accepted`() = runTest {
        val result = updateSettings.updateServerUrl("https://example.com/webhook")

        assertThat(result.isSuccess).isTrue()
        coVerify(exactly = 1) { settingsRepository.updateServerUrl("https://example.com/webhook") }
    }

    @Test
    fun `empty server url is accepted to allow clearing the field`() = runTest {
        val result = updateSettings.updateServerUrl("")

        assertThat(result.isSuccess).isTrue()
    }
}
