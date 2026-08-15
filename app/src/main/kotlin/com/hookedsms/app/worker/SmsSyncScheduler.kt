package com.hookedsms.app.worker

import android.content.Context
import android.util.Log
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkRequest
import androidx.work.workDataOf
import com.hookedsms.app.core.logging.LogTags
import java.util.concurrent.TimeUnit

/** Enqueues a guaranteed, retried upload for one message. Kept separate from [com.hookedsms.app.receiver.SmsReceiver] so it's unit-testable without a live BroadcastReceiver. */
object SmsSyncScheduler {

    private const val TAG = LogTags.SCHEDULER

    fun enqueueSync(context: Context, messageId: String) {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val request = OneTimeWorkRequestBuilder<SmsSyncWorker>()
            .setInputData(workDataOf(SmsSyncWorker.KEY_MESSAGE_ID to messageId))
            .setConstraints(constraints)
            .setBackoffCriteria(
                BackoffPolicy.EXPONENTIAL,
                WorkRequest.MIN_BACKOFF_MILLIS,
                TimeUnit.MILLISECONDS,
            )
            .build()

        Log.d(TAG, "Enqueuing sync work ${request.id} for message $messageId (requires network)")
        // Unique per message id so a re-delivered broadcast can't double-enqueue the same upload.
        WorkManager.getInstance(context).enqueueUniqueWork(
            "sms_sync_$messageId",
            ExistingWorkPolicy.KEEP,
            request,
        )
    }
}
