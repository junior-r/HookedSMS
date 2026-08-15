package com.hookedsms.app.presentation.util

import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import com.hookedsms.app.R

/** The only two languages this app ships translations for. */
enum class AppLanguage(val languageTag: String, val displayNameRes: Int) {
    ENGLISH("en", R.string.language_name_english),
    SPANISH("es", R.string.language_name_spanish),
}

/**
 * Reads the language actually in effect right now.
 *
 * If the user has explicitly picked one in Settings, that wins. Otherwise this follows the
 * device's own ranked language list — e.g. a phone set to [French, Spanish, English] resolves to
 * Spanish, not English, because Spanish is the first entry in that list we actually support —
 * falling back to English only if none of the device's preferred languages are supported.
 */
fun currentAppLanguage(): AppLanguage {
    val explicit = AppCompatDelegate.getApplicationLocales()
    if (!explicit.isEmpty) {
        explicit[0]?.language?.let { tag -> findSupportedLanguage(tag)?.let { return it } }
    }

    val deviceLocales = LocaleListCompat.getDefault()
    for (index in 0 until deviceLocales.size()) {
        val tag = deviceLocales[index]?.language ?: continue
        findSupportedLanguage(tag)?.let { return it }
    }

    return AppLanguage.ENGLISH
}

private fun findSupportedLanguage(languageTag: String): AppLanguage? =
    AppLanguage.entries.find { it.languageTag == languageTag }

/** Switches the app's language. AppCompat recreates the current Activity to apply it immediately. */
fun setAppLanguage(language: AppLanguage) {
    AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(language.languageTag))
}
