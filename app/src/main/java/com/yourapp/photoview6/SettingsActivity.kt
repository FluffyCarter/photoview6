package com.yourapp.photoview6
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.Switch
import android.widget.Toast
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.yourapp.photoview6.utils.LanguageHelper
import kotlinx.coroutines.launch
@Suppress("DEPRECATION")
class SettingsActivity : BaseActivity() {
    private lateinit var themeGroup: RadioGroup
    private lateinit var lightThemeRadio: RadioButton
    private lateinit var darkThemeRadio: RadioButton
    private lateinit var languageGroup: RadioGroup
    private lateinit var englishRadio: RadioButton
    private lateinit var russianRadio: RadioButton
    private lateinit var autoDownloadSwitch: Switch
    private lateinit var saveButton: Button
    private lateinit var clearFavoritesButton: Button
    private lateinit var bottomNavigationView: BottomNavigationView
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)
        initViews()
        setupNavigation()
        loadCurrentSettings()
        saveButton.setOnClickListener {
            saveSettings()
        }
        clearFavoritesButton.setOnClickListener {
            showClearFavoritesConfirmation()
        }
    }
    private fun initViews() {
        themeGroup = findViewById(R.id.themeGroup)
        lightThemeRadio = findViewById(R.id.lightThemeRadio)
        darkThemeRadio = findViewById(R.id.darkThemeRadio)
        languageGroup = findViewById(R.id.languageGroup)
        englishRadio = findViewById(R.id.englishRadio)
        russianRadio = findViewById(R.id.russianRadio)
        autoDownloadSwitch = findViewById(R.id.autoDownloadSwitch)
        saveButton = findViewById(R.id.saveButton)
        clearFavoritesButton = findViewById(R.id.clearFavoritesButton)
        bottomNavigationView = findViewById(R.id.bottomNavigationView)
    }
    private fun setupNavigation() {
        bottomNavigationView.selectedItemId = R.id.navigation_settings
        bottomNavigationView.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.navigation_home -> {
                    startActivity(Intent(this, MainActivity::class.java))
                    overridePendingTransition(R.anim.slide_in_right, R.anim.slide_out_left)
                    finish()
                    true
                }
                R.id.navigation_favorites -> {
                    startActivity(Intent(this, FavoritesActivity::class.java))
                    overridePendingTransition(R.anim.slide_in_right, R.anim.slide_out_left)
                    finish()
                    true
                }
                R.id.navigation_settings -> true
                else -> false
            }
        }
    }
    private fun loadCurrentSettings() {
        val currentTheme = prefs.getTheme()
        val currentLanguage = prefs.getLanguage()
        val autoDownload = prefs.isAutoDownloadFavorites()
        if (currentTheme == "dark") {
            darkThemeRadio.isChecked = true
        } else {
            lightThemeRadio.isChecked = true
        }
        if (currentLanguage == "ru") {
            russianRadio.isChecked = true
        } else {
            englishRadio.isChecked = true
        }
        autoDownloadSwitch.isChecked = autoDownload
    }
    private fun saveSettings() {
        val selectedTheme = when (themeGroup.checkedRadioButtonId) {
            R.id.lightThemeRadio -> "light"
            R.id.darkThemeRadio -> "dark"
            else -> "light"
        }
        val selectedLanguage = when (languageGroup.checkedRadioButtonId) {
            R.id.englishRadio -> "en"
            R.id.russianRadio -> "ru"
            else -> "en"
        }
        val autoDownload = autoDownloadSwitch.isChecked
        prefs.saveTheme(selectedTheme)
        prefs.saveLanguage(selectedLanguage)
        prefs.setAutoDownloadFavorites(autoDownload)
        LanguageHelper.setLocale(this, selectedLanguage)
        Toast.makeText(this, getString(R.string.settings_saved), Toast.LENGTH_SHORT).show()
        if (selectedTheme != currentTheme) {
            recreate()
        }
    }
    private fun restartApp() {
        val intent = Intent(this, MainActivity::class.java)
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        startActivity(intent)
        finishAffinity()
        android.os.Process.killProcess(android.os.Process.myPid())
    }
    private fun showClearFavoritesConfirmation() {
        val favoritesCount = com.yourapp.photoview6.utils.ImageUtils.getAllFavoriteFiles().size
        if (favoritesCount == 0) {
            Toast.makeText(this, getString(R.string.favorites_album_empty), Toast.LENGTH_SHORT).show()
            return
        }
        android.app.AlertDialog.Builder(this)
            .setTitle(getString(R.string.clear_favorites_album))
            .setMessage(getString(R.string.clear_favorites_confirmation, favoritesCount))
            .setPositiveButton(getString(R.string.delete)) { dialog, _ ->
                dialog.dismiss()
                clearFavoritesAlbum()
            }
            .setNegativeButton(getString(R.string.cancel)) { dialog, _ ->
                dialog.dismiss()
            }
            .show()
    }
    private fun clearFavoritesAlbum() {
        kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
            val success = com.yourapp.photoview6.utils.ImageUtils.clearFavoritesAlbum()
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                if (success) {
                    Toast.makeText(
                        this@SettingsActivity,
                        getString(R.string.favorites_album_cleared),
                        Toast.LENGTH_SHORT
                    ).show()
                } else {
                    Toast.makeText(
                        this@SettingsActivity,
                        getString(R.string.favorites_album_clear_error),
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }
    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        startActivity(Intent(this, MainActivity::class.java))
        overridePendingTransition(R.anim.slide_in_left, R.anim.slide_out_right)
        finish()
    }
    override fun onResume() {
        super.onResume()
        bottomNavigationView.selectedItemId = R.id.navigation_settings
    }
}