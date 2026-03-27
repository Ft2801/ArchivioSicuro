package com.archiviosicuro.app.data

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

class PreferencesManager(context: Context) {

    private val masterKey = MasterKey.Builder(context)
        .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
        .build()

    private val securePrefs: SharedPreferences = EncryptedSharedPreferences.create(
        context,
        "secure_prefs",
        masterKey,
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
    )

    private val normalPrefs: SharedPreferences =
        context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)

    companion object {
        private const val KEY_PASSWORD = "password"
        private const val KEY_DARK_THEME = "dark_theme"
        private const val DEFAULT_PASSWORD = "admin@123"
    }

    fun getPassword(): String {
        return securePrefs.getString(KEY_PASSWORD, DEFAULT_PASSWORD) ?: DEFAULT_PASSWORD
    }

    fun setPassword(password: String) {
        securePrefs.edit().putString(KEY_PASSWORD, password).apply()
    }

    fun checkPassword(input: String): Boolean {
        return input == getPassword()
    }

    fun isDarkTheme(): Boolean {
        return normalPrefs.getBoolean(KEY_DARK_THEME, false)
    }

    fun setDarkTheme(dark: Boolean) {
        normalPrefs.edit().putBoolean(KEY_DARK_THEME, dark).apply()
    }
}