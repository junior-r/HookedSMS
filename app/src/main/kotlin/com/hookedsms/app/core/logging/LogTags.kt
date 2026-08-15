package com.hookedsms.app.core.logging

/** Shared "HookedSMS/" prefix so `adb logcat | grep HookedSMS` catches the whole intercept-to-sync pipeline. */
object LogTags {
    const val RECEIVER = "HookedSMS/Receiver"
    const val PROCESS_SMS = "HookedSMS/ProcessSms"
    const val SYNC_USE_CASE = "HookedSMS/SyncUseCase"
    const val TEST_CONNECTION = "HookedSMS/TestConnection"
    const val SETTINGS = "HookedSMS/Settings"
    const val SCHEDULER = "HookedSMS/Scheduler"
    const val WORKER = "HookedSMS/Worker"
    const val SYNC_SERVICE = "HookedSMS/SyncService"
    const val RETROFIT = "HookedSMS/Retrofit"
}
