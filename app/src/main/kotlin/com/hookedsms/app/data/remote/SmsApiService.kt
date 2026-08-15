package com.hookedsms.app.data.remote

import com.hookedsms.app.data.remote.dto.SmsPayloadDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.Url

/**
 * The server endpoint is a full user-configured URL (webhook style), not a fixed path, so the
 * target is supplied per-call via [Url] instead of a Retrofit base URL + fixed path.
 */
interface SmsApiService {
    @POST
    suspend fun send(@Url url: String, @Body payload: SmsPayloadDto): Response<Unit>
}
