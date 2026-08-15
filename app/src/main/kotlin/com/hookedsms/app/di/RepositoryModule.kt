package com.hookedsms.app.di

import com.hookedsms.app.data.logging.AndroidAppLogger
import com.hookedsms.app.data.remote.SmsSyncServiceImpl
import com.hookedsms.app.data.repository.SettingsRepositoryImpl
import com.hookedsms.app.data.repository.SmsRepositoryImpl
import com.hookedsms.app.domain.logging.AppLogger
import com.hookedsms.app.domain.repository.SettingsRepository
import com.hookedsms.app.domain.repository.SmsRepository
import com.hookedsms.app.domain.repository.SmsSyncService
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindSmsRepository(impl: SmsRepositoryImpl): SmsRepository

    @Binds
    @Singleton
    abstract fun bindSettingsRepository(impl: SettingsRepositoryImpl): SettingsRepository

    @Binds
    @Singleton
    abstract fun bindSmsSyncService(impl: SmsSyncServiceImpl): SmsSyncService

    @Binds
    @Singleton
    abstract fun bindAppLogger(impl: AndroidAppLogger): AppLogger
}
