package com.hookedsms.app.worker

import android.content.Context
import android.util.Log
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.hookedsms.app.core.logging.LogTags
import com.hookedsms.app.domain.model.SyncOutcome
import com.hookedsms.app.domain.usecase.SyncMessageUseCase
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Uploads one already-persisted message. Enqueued with an exponential backoff policy
 * (see [com.hookedsms.app.receiver.SmsReceiver]); [Result.retry] lets WorkManager apply that
 * policy, we just cap the attempt count so a permanently unreachable server doesn't retry forever.
 */
@HiltWorker
class SmsSyncWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val syncMessageUseCase: SyncMessageUseCase,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val messageId = inputData.getString(KEY_MESSAGE_ID)
        if (messageId == null) {
            Log.e(TAG, "doWork called without a $KEY_MESSAGE_ID in input data, failing permanently")
            return@withContext Result.failure()
        }

        Log.d(TAG, "doWork starting for $messageId (attempt #${runAttemptCount + 1})")
        val outcome = runCatching { syncMessageUseCase(messageId) }
            .onFailure { error -> Log.e(TAG, "syncMessageUseCase threw for $messageId", error) }
            .getOrNull()

        when (outcome) {
            is SyncOutcome.Success -> {
                Log.d(TAG, "doWork success for $messageId")
                Result.success()
            }
            is SyncOutcome.RetryableFailure -> {
                if (runAttemptCount < MAX_RETRY_ATTEMPTS) {
                    Log.w(TAG, "doWork retrying $messageId (attempt ${runAttemptCount + 1}/$MAX_RETRY_ATTEMPTS): ${outcome.reason}")
                    Result.retry()
                } else {
                    Log.e(TAG, "doWork giving up on $messageId after $MAX_RETRY_ATTEMPTS attempts: ${outcome.reason}")
                    Result.failure()
                }
            }
            is SyncOutcome.PermanentFailure -> {
                Log.e(TAG, "doWork permanent failure for $messageId: ${outcome.reason}")
                Result.failure()
            }
            null -> {
                Log.e(TAG, "doWork got no outcome for $messageId (unexpected exception), failing")
                Result.failure()
            }
        }
    }

    companion object {
        const val KEY_MESSAGE_ID = "message_id"
        const val MAX_RETRY_ATTEMPTS = 8
        private const val TAG = LogTags.WORKER
    }
}
