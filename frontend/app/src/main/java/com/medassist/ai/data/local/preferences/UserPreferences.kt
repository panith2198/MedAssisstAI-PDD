package com.medassist.ai.data.local.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "user_preferences")

@Singleton
class UserPreferences @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val dataStore = context.dataStore

    companion object {
        private val KEY_LANGUAGE_CODE = stringPreferencesKey("language_code")
        private val KEY_DARK_MODE = intPreferencesKey("dark_mode")
        private val KEY_ONBOARDING_COMPLETE = booleanPreferencesKey("onboarding_complete")
        private val KEY_LAST_USER_UUID = stringPreferencesKey("last_user_uuid")

        // Retain notification and old keys to prevent breaking Settings screen / compile errors
        private val KEY_THEME = stringPreferencesKey("theme")
        private val KEY_NOTIF_MASTER = booleanPreferencesKey("notif_master")
        private val KEY_NOTIF_LAB_READY = booleanPreferencesKey("notif_lab_ready")
        private val KEY_NOTIF_URGENCY_ALERTS = booleanPreferencesKey("notif_urgency_alerts")
    }

    // 1. Language Code
    val languageCode: Flow<String> = dataStore.data.map { preferences ->
        preferences[KEY_LANGUAGE_CODE] ?: "en"
    }
    val selectedLanguage: Flow<String> = languageCode

    suspend fun setSelectedLanguage(language: String) {
        dataStore.edit { preferences ->
            preferences[KEY_LANGUAGE_CODE] = language
        }
    }

    // 2. Dark Mode
    val darkMode: Flow<Int> = dataStore.data.map { preferences ->
        preferences[KEY_DARK_MODE] ?: 0 // 0=system, 1=light, 2=dark
    }
    val darkModePreference: Flow<Int> = darkMode

    suspend fun setDarkModePreference(mode: Int) {
        dataStore.edit { preferences ->
            preferences[KEY_DARK_MODE] = mode
        }
    }

    // 3. Onboarding Complete
    val onboardingComplete: Flow<Boolean> = dataStore.data.map { preferences ->
        preferences[KEY_ONBOARDING_COMPLETE] ?: false
    }
    val isOnboardingCompleted: Flow<Boolean> = onboardingComplete

    suspend fun setOnboardingCompleted(completed: Boolean) {
        dataStore.edit { preferences ->
            preferences[KEY_ONBOARDING_COMPLETE] = completed
        }
    }

    // 4. Last User UUID
    val lastUserUuid: Flow<String?> = dataStore.data.map { preferences ->
        preferences[KEY_LAST_USER_UUID]
    }

    suspend fun setLastUserUuid(uuid: String) {
        dataStore.edit { preferences ->
            preferences[KEY_LAST_USER_UUID] = uuid
        }
    }

    // Retained properties for compatibility with Settings screen
    val selectedTheme: Flow<String> = dataStore.data.map { preferences ->
        preferences[KEY_THEME] ?: "system"
    }

    suspend fun setSelectedTheme(theme: String) {
        dataStore.edit { preferences ->
            preferences[KEY_THEME] = theme
        }
    }

    val notifMaster: Flow<Boolean> = dataStore.data.map { preferences ->
        preferences[KEY_NOTIF_MASTER] ?: true
    }

    suspend fun setNotifMaster(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[KEY_NOTIF_MASTER] = enabled
        }
    }

    val notifLabReady: Flow<Boolean> = dataStore.data.map { preferences ->
        preferences[KEY_NOTIF_LAB_READY] ?: true
    }

    suspend fun setNotifLabReady(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[KEY_NOTIF_LAB_READY] = enabled
        }
    }

    val notifUrgencyAlerts: Flow<Boolean> = dataStore.data.map { preferences ->
        preferences[KEY_NOTIF_URGENCY_ALERTS] ?: true
    }

    suspend fun setNotifUrgencyAlerts(enabled: Boolean) {
        dataStore.edit { preferences ->
            preferences[KEY_NOTIF_URGENCY_ALERTS] = enabled
        }
    }

    suspend fun clear() {
        dataStore.edit { preferences ->
            preferences.clear()
        }
    }
}
