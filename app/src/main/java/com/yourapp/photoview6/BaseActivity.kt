package com.yourapp.photoview6
import android.os.Bundle
import android.os.LocaleList
import androidx.appcompat.app.AppCompatActivity
import com.yourapp.photoview6.utils.LanguageHelper
import com.yourapp.photoview6.utils.PreferenceHelper
import java.util.Locale
abstract class BaseActivity : AppCompatActivity() {
    protected lateinit var prefs: PreferenceHelper
    private var currentLanguage = ""
    var currentTheme = ""
    override fun onCreate(savedInstanceState: Bundle?) {
        prefs = PreferenceHelper(this)
        currentLanguage = prefs.getLanguage()
        LanguageHelper.setLocale(this, currentLanguage)
        applyTheme()
        super.onCreate(savedInstanceState)
    }
    private fun applyTheme() {
        currentTheme = prefs.getTheme()
        when (currentTheme) {
            "dark" -> setTheme(R.style.Theme_PhotoViewer_Dark)
            "light" -> setTheme(R.style.Theme_PhotoViewer_Light)
            else -> setTheme(R.style.Theme_PhotoViewer_Light)
        }
    }
    override fun onResume() {
        super.onResume()
        val newLanguage = prefs.getLanguage()
        if (newLanguage != currentLanguage) {
            currentLanguage = newLanguage
            recreate()
        }
        val newTheme = prefs.getTheme()
        if (newTheme != currentTheme) {
            currentTheme = newTheme
            recreate()
        }
    }
}