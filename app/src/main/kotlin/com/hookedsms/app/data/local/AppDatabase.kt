package com.hookedsms.app.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(entities = [SmsEntity::class], version = 1, exportSchema = true)
abstract class AppDatabase : RoomDatabase() {
    abstract fun smsDao(): SmsDao

    companion object {
        const val DATABASE_NAME = "hooked_sms.db"
    }
}
