package com.hookedsms.app.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import android.util.Log
import com.hookedsms.app.core.logging.LogTags
import com.hookedsms.app.domain.usecase.ProcessIncomingSmsUseCase
import com.hookedsms.app.worker.SmsSyncScheduler
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Intercepts SMS_RECEIVED broadcasts. Deliberately does no network I/O: it only persists the
 * message (via [ProcessIncomingSmsUseCase]) and hands off to WorkManager
 * ([SmsSyncScheduler]), which survives process death and retries on its own schedule.
 *
 * onReceive must return quickly or the OS kills the process, but persistence is a suspend
 * operation — [goAsync] extends the receiver's lifetime just long enough to finish that write.
 */
@AndroidEntryPoint
class SmsReceiver : BroadcastReceiver() {

    @Inject
    lateinit var processIncomingSms: ProcessIncomingSmsUseCase

    override fun onReceive(context: Context, intent: Intent) {
        Log.d(TAG, "onReceive: action=${intent.action}")

        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) {
            Log.d(TAG, "Ignoring broadcast: not SMS_RECEIVED_ACTION")
            return
        }

        val incomingParts = runCatching { Telephony.Sms.Intents.getMessagesFromIntent(intent) }
            .onFailure { error -> Log.e(TAG, "Failed to parse SMS PDUs from intent", error) }
            .getOrNull()
            ?.takeIf { it.isNotEmpty() }
        if (incomingParts == null) {
            Log.w(TAG, "No SMS parts found in broadcast, nothing to process")
            return
        }

        val sender = incomingParts.first().originatingAddress
        if (sender == null) {
            Log.w(TAG, "Broadcast had no originatingAddress, dropping message")
            return
        }
        val timestamp = incomingParts.first().timestampMillis
        // A long SMS arrives as multiple PDUs in one broadcast; concatenate them back into one body.
        val body = incomingParts.joinToString(separator = "") { it.messageBody.orEmpty() }
        Log.d(TAG, "Parsed SMS from '$sender': ${incomingParts.size} part(s), ${body.length} char(s)")

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                processIncomingSms(sender, body, timestamp)
                    .onFailure { error -> Log.e(TAG, "processIncomingSms threw for sender '$sender'", error) }
                    .getOrNull()
                    ?.let { savedMessage ->
                        Log.d(TAG, "Enqueuing sync for message ${savedMessage.id}")
                        SmsSyncScheduler.enqueueSync(context, savedMessage.id)
                    }
            } finally {
                pendingResult.finish()
            }
        }
    }

    private companion object {
        const val TAG = LogTags.RECEIVER
    }
}
