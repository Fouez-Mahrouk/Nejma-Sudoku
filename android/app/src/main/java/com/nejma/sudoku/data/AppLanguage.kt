package com.nejma.sudoku.data

import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import java.util.Locale

/** The in-app language choice. "system" follows the phone, which is the default after install. */
object AppLanguage {
    const val SYSTEM = "system"

    /** Stored tag to the language's own name (null = the translated "Phone language"). */
    val CHOICES: List<Pair<String, String?>> = listOf(
        SYSTEM to null,
        "en" to "English",
        "fr" to "Français",
        "ar" to "العربية",
        "es" to "Español"
    )

    private const val PREFS = "nejma_language"
    private const val KEY = "language"

    fun get(context: Context): String =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, SYSTEM) ?: SYSTEM

    fun set(context: Context, tag: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, tag).commit()
    }

    /** Returns a context that reads strings in the chosen language. */
    fun wrap(base: Context): Context {
        val tag = get(base)
        if (tag == SYSTEM) {
            Locale.setDefault(Resources.getSystem().configuration.locales[0])
            return base
        }
        // Algerian Arabic keeps the digits 0-9, as used in Algeria
        val locale = Locale.forLanguageTag(if (tag == "ar") "ar-DZ" else tag)
        Locale.setDefault(locale)
        val config = Configuration(base.resources.configuration)
        config.setLocale(locale)
        config.setLayoutDirection(locale)
        return base.createConfigurationContext(config)
    }
}
