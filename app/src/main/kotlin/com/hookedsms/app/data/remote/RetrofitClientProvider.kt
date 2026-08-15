package com.hookedsms.app.data.remote

import android.util.Log
import com.hookedsms.app.core.logging.LogTags
import com.hookedsms.app.data.security.HmacSigner
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import retrofit2.Retrofit

/**
 * Server URL, HMAC secret, and custom headers are all user-editable at runtime, so the
 * OkHttp/Retrofit client can't be a single app-scoped singleton. This builds one per distinct
 * (secretKey, headers) combination and caches only the most recent one, since syncs happen
 * against a single configured server at a time.
 */
@Singleton
class RetrofitClientProvider @Inject constructor(
    private val hmacSigner: HmacSigner,
) {
    private val json = Json { ignoreUnknownKeys = true }
    private val lock = Any()
    private var cachedCacheKey: String? = null
    private var cachedService: SmsApiService? = null

    fun getApiService(secretKey: String, customHeaders: Map<String, String>): SmsApiService {
        val cacheKey = buildCacheKey(secretKey, customHeaders)
        synchronized(lock) {
            cachedService?.let { service -> if (cacheKey == cachedCacheKey) return service }

            if (secretKey.isBlank()) {
                Log.w(TAG, "Building Retrofit client with a BLANK HMAC secret key — requests will be signed with an empty key")
            }
            Log.d(TAG, "Building a new Retrofit client (config changed since last sync)")

            val okHttpClient = OkHttpClient.Builder()
                .addInterceptor(CustomHeaderInterceptor(customHeaders))
                .addInterceptor(HmacSigningInterceptor(secretKey, hmacSigner))
                .addInterceptor(
                    HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BASIC }
                )
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(20, TimeUnit.SECONDS)
                .writeTimeout(20, TimeUnit.SECONDS)
                .build()

            val retrofit = Retrofit.Builder()
                .baseUrl(PLACEHOLDER_BASE_URL)
                .client(okHttpClient)
                .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
                .build()

            return retrofit.create(SmsApiService::class.java).also { service ->
                cachedCacheKey = cacheKey
                cachedService = service
            }
        }
    }

    private fun buildCacheKey(secretKey: String, customHeaders: Map<String, String>): String {
        val headerPart = customHeaders.entries.sortedBy { it.key }.joinToString { "${it.key}=${it.value}" }
        return "$secretKey|$headerPart"
    }

    private companion object {
        const val TAG = LogTags.RETROFIT

        // Retrofit requires a base URL even though every real call overrides it with @Url.
        const val PLACEHOLDER_BASE_URL = "https://hookedsms.invalid/"
    }
}
