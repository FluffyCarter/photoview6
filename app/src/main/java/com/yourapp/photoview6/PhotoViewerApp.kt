package com.yourapp.photoview6
import android.app.Application
import android.content.Context
import androidx.appcompat.app.AppCompatDelegate
import com.yourapp.photoview6.utils.LanguageHelper
import com.yourapp.photoview6.utils.PreferenceHelper
class PhotoViewerApp : Application() {
    override fun onCreate() {
        super.onCreate()
        val prefs = PreferenceHelper(this)
        applyLanguageOnStart(prefs)
        applyTheme(prefs.getTheme())
    }
    override fun attachBaseContext(base: Context) {
        if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.N) {
            val wrappedContext = LanguageHelper.createContextWrapper(base)
            super.attachBaseContext(wrappedContext)
        } else {
            super.attachBaseContext(base)
        }
    }
    private fun applyLanguageOnStart(prefs: PreferenceHelper) {
        val savedLanguage = prefs.getLanguage()
        LanguageHelper.setLocale(this, savedLanguage)
    }
    private fun applyTheme(theme: String) {
        when (theme) {
            "dark" -> AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES)
            "light" -> AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
            else -> AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM)
        }
    }
}