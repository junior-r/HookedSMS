package com.hookedsms.app.domain.usecase

import com.hookedsms.app.domain.model.SmsMessage
import com.hookedsms.app.domain.repository.SmsRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow

class GetMessagesUseCase @Inject constructor(
    private val smsRepository: SmsRepository,
) {
    operator fun invoke(): Flow<List<SmsMessage>> = smsRepository.observeMessages()
}
