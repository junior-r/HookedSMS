package com.hookedsms.app.data.remote

import com.hookedsms.app.data.security.HmacSigner
import java.io.IOException
import okhttp3.Interceptor
import okhttp3.Response
import okio.Buffer

/**
 * Signs each outgoing request body with HMAC-SHA256 and attaches it as `X-Signature`, so the
 * remote server can verify the payload wasn't tampered with in transit and genuinely came from a
 * client holding the shared secret.
 */
class HmacSigningInterceptor(
    private val secretKey: String,
    private val hmacSigner: HmacSigner,
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val original = chain.request()
        val bodyBytes = original.body?.let { body ->
            Buffer().also { body.writeTo(it) }.readByteArray()
        } ?: ByteArray(0)

        val signature = hmacSigner.sign(secretKey, bodyBytes)
            .getOrElse { error -> throw IOException("Failed to sign request", error) }

        val signedRequest = original.newBuilder()
            .header("X-Signature", signature)
            .build()

        return chain.proceed(signedRequest)
    }
}
