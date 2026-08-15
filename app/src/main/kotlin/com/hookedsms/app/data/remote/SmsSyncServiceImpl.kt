package com.hookedsms.app.data.remote

import android.util.Log
import com.hookedsms.app.core.logging.LogTags
import com.hookedsms.app.data.remote.dto.SmsPayloadDto
import com.hookedsms.app.domain.model.AppSettings
import com.hookedsms.app.domain.model.SmsMessage
import com.hookedsms.app.domain.model.SyncOutcome
import com.hookedsms.app.domain.repository.SmsSyncService
import java.io.IOException
import java.util.UUID
import kotlinx.coroutines.CancellationException
import javax.inject.Inject
import retrofit2.Response

class SmsSyncServiceImpl @Inject constructor(
    private val retrofitClientProvider: RetrofitClientProvider,
) : SmsSyncService {

    override suspend fun sync(message: SmsMessage, settings: AppSettings): SyncOutcome {
        val payload = SmsPayloadDto(
            id = message.id,
            sender = message.sender,
            body = message.body,
            timestamp = message.timestampMillis,
        )
        return send(settings, payload)
    }

    override suspend fun testConnection(settings: AppSettings): SyncOutcome {
        val payload = SmsPayloadDto(
            id = UUID.randomUUID().toString(),
            sender = "HookedSMS-Test",
            body = "This is a test message from HookedSMS to verify connectivity and signature validation.",
            timestamp = System.currentTimeMillis(),
        )
        return send(settings, payload)
    }

    private suspend fun send(settings: AppSettings, payload: SmsPayloadDto): SyncOutcome {
        Log.d(TAG, "POST ${settings.serverUrl} id=${payload.id} secretSet=${settings.hmacSecretKey.isNotBlank()} headers=${settings.customHeaders.keys}")
        val api = retrofitClientProvider.getApiService(settings.hmacSecretKey, settings.customHeaders)
        return try {
            classify(api.send(settings.serverUrl, payload)).also { outcome -> Log.d(TAG, "Response for ${payload.id}: $outcome") }
        } catch (error: IOException) {
            Log.w(TAG, "Network error POSTing ${payload.id} to ${settings.serverUrl}", error)
            SyncOutcome.RetryableFailure(error.message ?: "Network error")
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            Log.e(TAG, "Unexpected error POSTing ${payload.id} to ${settings.serverUrl}", error)
            SyncOutcome.PermanentFailure(error.message ?: "Unexpected error")
        }
    }

    private fun classify(response: Response<Unit>): SyncOutcome = when {
        response.isSuccessful -> SyncOutcome.Success
        response.code() in 500..599 -> SyncOutcome.RetryableFailure("Server error ${response.code()}")
        else -> SyncOutcome.PermanentFailure("HTTP ${response.code()}")
    }

    private companion object {
        const val TAG = LogTags.SYNC_SERVICE
    }
}
