@file:Suppress("DEPRECATION")

package com.yourapp.photoview6.utils
import android.content.Context
import android.os.Build
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import java.util.Locale
object LanguageHelper {
    fun setLocale(context: Context, languageCode: String) {
        val locale = when (languageCode.lowercase()) {
            "ru" -> Locale("ru", "RU")
            else -> Locale.ENGLISH
        }
        saveLocale(context, locale)
        val localeListCompat = LocaleListCompat.create(locale)
        AppCompatDelegate.setApplicationLocales(localeListCompat)
    }
    fun getCurrentLanguage(context: Context): String {
        val prefs = context.getSharedPreferences("app_settings", Context.MODE_PRIVATE)
        return prefs.getString("locale_language", "en") ?: "en"
    }
    private fun saveLocale(context: Context, locale: Locale) {
        val prefs = context.getSharedPreferences("app_settings", Context.MODE_PRIVATE)
        prefs.edit()
            .putString("locale_language", locale.language)
            .putString("locale_country", locale.country)
            .apply()
        Locale.setDefault(locale)
    }
    fun getCurrentLocale(context: Context): Locale {
        val prefs = context.getSharedPreferences("app_settings", Context.MODE_PRIVATE)
        val language = prefs.getString("locale_language", Locale.getDefault().language) ?: "en"
        val country = prefs.getString("locale_country", Locale.getDefault().country) ?: ""
        return if (country.isNotEmpty()) Locale(language, country) else Locale(language)
    }
    fun createContextWrapper(context: Context): Context {
        val locale = getCurrentLocale(context)
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            updateResourcesLegacy(context, locale)
        } else {
            context
        }
    }
    @Suppress("DEPRECATION")
    private fun updateResourcesLegacy(context: Context, locale: Locale): Context {
        Locale.setDefault(locale)
        val resources = context.resources
        val configuration = android.content.res.Configuration(resources.configuration)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            configuration.setLocale(locale)
        } else {
            configuration.locale = locale
        }
        resources.updateConfiguration(configuration, resources.displayMetrics)
        return context
    }
}