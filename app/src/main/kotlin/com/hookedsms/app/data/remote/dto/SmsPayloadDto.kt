package com.hookedsms.app.data.remote.dto

import kotlinx.serialization.Serializable

@Serializable
data class SmsPayloadDto(
    val id: String,
    val sender: String,
    val body: String,
    val timestamp: Long,
)
