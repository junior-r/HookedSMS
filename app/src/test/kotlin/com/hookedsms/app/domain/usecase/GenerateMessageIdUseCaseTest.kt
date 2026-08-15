package com.hookedsms.app.domain.usecase

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class GenerateMessageIdUseCaseTest {

    private val generateMessageId = GenerateMessageIdUseCase()

    @Test
    fun `same inputs produce the same id`() {
        val first = generateMessageId(1_700_000_000_000, "+15551234567", "Hello")
        val second = generateMessageId(1_700_000_000_000, "+15551234567", "Hello")

        assertThat(first).isEqualTo(second)
    }

    @Test
    fun `different bodies produce different ids`() {
        val first = generateMessageId(1_700_000_000_000, "+15551234567", "Hello")
        val second = generateMessageId(1_700_000_000_000, "+15551234567", "Goodbye")

        assertThat(first).isNotEqualTo(second)
    }

    @Test
    fun `id is a 64-character lowercase hex string`() {
        val id = generateMessageId(1_700_000_000_000, "+15551234567", "Hello")

        assertThat(id).hasLength(64)
        assertThat(id).matches("[0-9a-f]{64}")
    }
}
