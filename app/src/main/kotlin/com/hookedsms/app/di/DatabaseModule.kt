package com.hookedsms.app.di

import android.content.Context
import androidx.room.Room
import com.hookedsms.app.data.local.AppDatabase
import com.hookedsms.app.data.local.SmsDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideAppDatabase(@ApplicationContext context: Context): AppDatabase =
        Room.databaseBuilder(context, AppDatabase::class.java, AppDatabase.DATABASE_NAME).build()

    @Provides
    fun provideSmsDao(database: AppDatabase): SmsDao = database.smsDao()
}
