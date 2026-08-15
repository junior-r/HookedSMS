package com.hookedsms.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "sms_messages")
data class SmsEntity(
    @PrimaryKey val id: String,
    val sender: String,
    val body: String,
    val timestampMillis: Long,
    val syncStatus: String,
    val syncAttempts: Int,
)
