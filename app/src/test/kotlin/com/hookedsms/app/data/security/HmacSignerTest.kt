package com.hookedsms.app.data.security

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class HmacSignerTest {

    private val hmacSigner = HmacSigner()

    @Test
    fun `matches a known HMAC-SHA256 test vector`() {
        // RFC 4231 test case 1: key = 20 bytes of 0x0b, data = "Hi There".
        val key = ByteArray(20) { 0x0b }.toString(Charsets.ISO_8859_1)
        val expected = "b0344c61d8db38535ca8afceaf0bf12b881dc200c9833da726e9376c2e32cff7"

        val signature = hmacSigner.sign(key, "Hi There".toByteArray(Charsets.US_ASCII))

        assertThat(signature.getOrThrow()).isEqualTo(expected)
    }

    @Test
    fun `same payload and key produce a deterministic signature`() {
        val payload = """{"id":"abc","sender":"+15551234567","body":"hi","timestamp":1}""".toByteArray()

        val first = hmacSigner.sign("secret", payload)
        val second = hmacSigner.sign("secret", payload)

        assertThat(first.getOrThrow()).isEqualTo(second.getOrThrow())
    }

    @Test
    fun `different secret keys produce different signatures`() {
        val payload = "payload".toByteArray()

        val first = hmacSigner.sign("secret-one", payload)
        val second = hmacSigner.sign("secret-two", payload)

        assertThat(first.getOrThrow()).isNotEqualTo(second.getOrThrow())
    }
}
