package com.hookedsms.app.domain.logging

/**
 * Logging port so domain/use-case code can emit diagnostics without depending on `android.util.Log`
 * directly — that dependency would crash plain-JUnit unit tests, which run on the local JVM
 * without a real Android framework.
 */
interface AppLogger {
    fun d(tag: String, message: String)
    fun w(tag: String, message: String)
    fun e(tag: String, message: String, throwable: Throwable? = null)
}

/** Default used when a use case is instantiated directly (e.g. in tests) without going through Hilt. */
class NoOpAppLogger : AppLogger {
    override fun d(tag: String, message: String) = Unit
    override fun w(tag: String, message: String) = Unit
    override fun e(tag: String, message: String, throwable: Throwable?) = Unit
}
