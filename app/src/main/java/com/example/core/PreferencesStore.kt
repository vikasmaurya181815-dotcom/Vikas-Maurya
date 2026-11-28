package com.example.core

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.config.SchoolConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.schoolPrefsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = SchoolConfig.PREFS_DATASTORE_NAME
)

enum class AppLanguage(val code: String, val label: String) {
    EN("en", "EN"),
    HI("hi", "हिं")
}

class PreferencesStore(private val context: Context) {

    private object Keys {
        val LANGUAGE = stringPreferencesKey("app_language")
        val DARK_MODE = booleanPreferencesKey("dark_mode")
    }

    val languageFlow: Flow<AppLanguage> = context.schoolPrefsDataStore.data.map { prefs ->
        when (prefs[Keys.LANGUAGE]) {
            AppLanguage.HI.code -> AppLanguage.HI
            else -> AppLanguage.EN
        }
    }

    val darkModeFlow: Flow<Boolean> = context.schoolPrefsDataStore.data.map { prefs ->
        prefs[Keys.DARK_MODE] ?: false
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.schoolPrefsDataStore.edit { prefs ->
            prefs[Keys.LANGUAGE] = language.code
        }
    }

    suspend fun setDarkMode(enabled: Boolean) {
        context.schoolPrefsDataStore.edit { prefs ->
            prefs[Keys.DARK_MODE] = enabled
        }
    }
}
