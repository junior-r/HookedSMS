package com.hookedsms.app.data.local

import com.hookedsms.app.domain.model.SmsMessage
import com.hookedsms.app.domain.model.SyncStatus

fun SmsEntity.toDomain(): SmsMessage = SmsMessage(
    id = id,
    sender = sender,
    body = body,
    timestampMillis = timestampMillis,
    syncStatus = runCatching { SyncStatus.valueOf(syncStatus) }.getOrDefault(SyncStatus.PENDING),
    syncAttempts = syncAttempts,
)

fun SmsMessage.toEntity(): SmsEntity = SmsEntity(
    id = id,
    sender = sender,
    body = body,
    timestampMillis = timestampMillis,
    syncStatus = syncStatus.name,
    syncAttempts = syncAttempts,
)
