package com.hookedsms.app.domain.usecase

import com.hookedsms.app.core.logging.LogTags
import com.hookedsms.app.domain.logging.AppLogger
import com.hookedsms.app.domain.logging.NoOpAppLogger
import com.hookedsms.app.domain.model.SmsMessage
import com.hookedsms.app.domain.repository.SettingsRepository
import com.hookedsms.app.domain.repository.SmsRepository
import javax.inject.Inject

/**
 * Entry point for a raw SMS_RECEIVED broadcast: filters by the configured sender allow-list,
 * dedupes, persists, and trims the local FIFO buffer. Returns the stored message, or null if the
 * sender was not allow-listed or the message was a duplicate.
 */
class ProcessIncomingSmsUseCase @Inject constructor(
    private val smsRepository: SmsRepository,
    private val settingsRepository: SettingsRepository,
    private val generateMessageId: GenerateMessageIdUseCase,
    private val logger: AppLogger = NoOpAppLogger(),
) {

    suspend operator fun invoke(sender: String, body: String, timestampMillis: Long): Result<SmsMessage?> = runCatching {
        val settings = settingsRepository.getSnapshot()
        logger.d(TAG, "Processing SMS from '$sender' (${body.length} chars). Allowed senders configured: ${settings.allowedSenders.size}")

        if (!isSenderAllowed(sender, settings.allowedSenders)) {
            logger.w(TAG, "Ignored: '$sender' is not in the allowed-senders list ${settings.allowedSenders}")
            return@runCatching null
        }

        val id = generateMessageId(timestampMillis, sender, body)
        if (smsRepository.existsById(id)) {
            logger.d(TAG, "Ignored: message $id from '$sender' is a duplicate (already stored)")
            return@runCatching null
        }

        val message = SmsMessage(
            id = id,
            sender = sender,
            body = body,
            timestampMillis = timestampMillis,
        )

        smsRepository.saveMessage(message, settings.maxStoredMessages).getOrThrow()
        logger.d(TAG, "Saved message $id from '$sender' (limit ${settings.maxStoredMessages})")
        message
    }.onFailure { error -> logger.e(TAG, "Failed to process SMS from '$sender'", error) }

    /**
     * Matches on exact digits first — this is what lets short SMS gateway codes (e.g. a 4-digit
     * bank sender like "2846") work at all. Only when that fails do we fall back to trailing-digit
     * suffix matching, because the telephony stack's `originatingAddress` and the number a user
     * types into Settings routinely disagree on things that don't change *who* the sender is: a
     * leading '+', a country code, or a trunk prefix — e.g. "+15551234567" vs. "5551234567". That
     * fallback is gated to numbers long enough that a coincidental suffix match is implausible, so
     * it doesn't turn a short allow-list entry into an accidental wildcard.
     */
    private fun isSenderAllowed(sender: String, allowedSenders: List<String>): Boolean {
        val senderDigits = onlyDigits(sender)
        if (senderDigits.isEmpty()) return false

        return allowedSenders.any { allowed ->
            val allowedDigits = onlyDigits(allowed)
            if (allowedDigits.isEmpty()) return@any false

            senderDigits == allowedDigits ||
                (senderDigits.length >= MIN_SUFFIX_MATCH_DIGITS && allowedDigits.length >= MIN_SUFFIX_MATCH_DIGITS &&
                    (senderDigits.endsWith(allowedDigits) || allowedDigits.endsWith(senderDigits)))
        }
    }

    private fun onlyDigits(phoneNumber: String): String = phoneNumber.filter { it.isDigit() }

    private companion object {
        const val TAG = LogTags.PROCESS_SMS
        const val MIN_SUFFIX_MATCH_DIGITS = 7
    }
}
