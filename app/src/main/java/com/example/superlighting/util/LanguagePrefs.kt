package com.example.superlighting.util

import android.content.Context

object LanguagePrefs {
    private const val PREF_NAME = "language_prefs"
    private const val KEY_LANGUAGE_CODE = "language_code"
    private const val DEFAULT_CODE = "en"

    fun getLanguageCode(context: Context): String {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        return prefs.getString(KEY_LANGUAGE_CODE, DEFAULT_CODE) ?: DEFAULT_CODE
    }

    fun saveLanguageCode(context: Context, languageCode: String) {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_LANGUAGE_CODE, languageCode).apply()
    }
}
