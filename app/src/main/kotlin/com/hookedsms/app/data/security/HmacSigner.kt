package com.hookedsms.app.data.security

import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec
import javax.inject.Inject

private const val HMAC_ALGORITHM = "HmacSHA256"

/** Computes the HMAC-SHA256 signature the remote server uses to verify a payload's authenticity. */
class HmacSigner @Inject constructor() {

    fun sign(secretKey: String, payload: ByteArray): Result<String> = runCatching {
        val mac = Mac.getInstance(HMAC_ALGORITHM)
        mac.init(SecretKeySpec(secretKey.toByteArray(Charsets.UTF_8), HMAC_ALGORITHM))
        mac.doFinal(payload).toHex()
    }

    private fun ByteArray.toHex(): String = joinToString(separator = "") { byte -> "%02x".format(byte) }
}
