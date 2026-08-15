package com.hookedsms.app.domain.usecase

import java.security.MessageDigest
import javax.inject.Inject

/**
 * Derives a stable message id from (timestamp, sender, body) via SHA-256, so re-delivery of the
 * same broadcast (common with SMS_RECEIVED after a process death) yields the same id and is
 * caught by duplicate detection instead of being stored twice.
 */
class GenerateMessageIdUseCase @Inject constructor() {

    operator fun invoke(timestampMillis: Long, sender: String, body: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val input = "$timestampMillis|$sender|$body".toByteArray(Charsets.UTF_8)
        val hashBytes = digest.digest(input)
        return hashBytes.joinToString(separator = "") { byte -> "%02x".format(byte) }
    }
}
