package com.miamo.core5.util

import android.content.Context
import android.content.res.Configuration
import java.util.Locale

object LanguageManager {
    
    private const val PREF_LANGUAGE_CODE = "selected_language_code"
    private const val PREF_NAME = "app_settings"
    
    fun setLocale(context: Context, languageCode: String): Context {
        val locale = getLocaleFromCode(languageCode)
        Locale.setDefault(locale)
        
        val config = Configuration(context.resources.configuration)
        config.setLocale(locale)
        
        return context.createConfigurationContext(config)
    }
    
    fun applyLocaleToResources(context: Context, languageCode: String) {
        val locale = getLocaleFromCode(languageCode)
        Locale.setDefault(locale)
        
        val config = Configuration(context.resources.configuration)
        config.setLocale(locale)
        
        // Use modern API for Android 13+ (API 33+)
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            context.createConfigurationContext(config)
        } else {
            // Fallback for older versions
            @Suppress("DEPRECATION")
            context.resources.updateConfiguration(config, context.resources.displayMetrics)
        }
    }
    
    fun getCurrentLanguage(context: Context): String {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        return prefs.getString(PREF_LANGUAGE_CODE, "en") ?: "en"
    }
    
    fun saveLanguage(context: Context, languageCode: String) {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(PREF_LANGUAGE_CODE, languageCode).apply()
    }
    
    private fun getLocaleFromCode(languageCode: String): Locale {
        return when (languageCode) {
            "de" -> Locale.GERMAN
            "es" -> Locale.forLanguageTag("es")
            "fr" -> Locale.FRENCH
            "it" -> Locale.ITALIAN
            "pt" -> Locale.forLanguageTag("pt")
            "ru" -> Locale.forLanguageTag("ru")
            "zh" -> Locale.CHINESE
            "ja" -> Locale.JAPANESE
            "ko" -> Locale.KOREAN
            else -> Locale.ENGLISH
        }
    }
    
    fun getSupportedLanguages(): List<Pair<String, String>> {
        return listOf(
            "en" to "English",
            "de" to "Deutsch",
            "es" to "Español", 
            "fr" to "Français",
            "it" to "Italiano",
            "pt" to "Português",
            "ru" to "Русский",
            "zh" to "中文",
            "ja" to "日本語",
            "ko" to "한국어"
        )
    }
}
