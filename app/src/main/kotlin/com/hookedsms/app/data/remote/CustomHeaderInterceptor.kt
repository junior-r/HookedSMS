package com.hookedsms.app.data.remote

import okhttp3.Interceptor
import okhttp3.Response

/** Attaches user-configured extra headers (e.g. a bearer token) from the Settings screen. */
class CustomHeaderInterceptor(
    private val headers: Map<String, String>,
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val requestBuilder = chain.request().newBuilder()
        headers.forEach { (key, value) -> requestBuilder.header(key, value) }
        return chain.proceed(requestBuilder.build())
    }
}
