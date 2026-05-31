package com.medassist.ai.data.local.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject
import javax.inject.Singleton

private val Context.tokenDataStore: DataStore<Preferences> by preferencesDataStore(name = "token_preferences")

@Singleton
class TokenManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val masterKey = MasterKey.Builder(context)
        .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
        .build()

    private val prefs = EncryptedSharedPreferences.create(
        context,
        "secure_prefs",
        masterKey,
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
    )

    companion object {
        private val KEY_IS_LOGGED_IN = booleanPreferencesKey("is_logged_in")
    }

    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    val isLoggedIn: StateFlow<Boolean> = context.tokenDataStore.data
        .map { preferences -> preferences[KEY_IS_LOGGED_IN] ?: prefs.getBoolean("is_logged_in", getAccessTokenSync() != null) }
        .stateIn(
            scope = scope,
            started = SharingStarted.Eagerly,
            initialValue = prefs.getBoolean("is_logged_in", getAccessTokenSync() != null)
        )

    suspend fun saveTokens(access: String, refresh: String) {
        prefs.edit()
            .putString("access_token", access)
            .putString("refresh_token", refresh)
            .putBoolean("is_logged_in", true)
            .apply()
        context.tokenDataStore.edit { preferences ->
            preferences[KEY_IS_LOGGED_IN] = true
        }
    }

    suspend fun saveAccessToken(token: String) {
        prefs.edit()
            .putString("access_token", token)
            .putBoolean("is_logged_in", true)
            .apply()
        context.tokenDataStore.edit { preferences ->
            preferences[KEY_IS_LOGGED_IN] = true
        }
    }

    suspend fun saveTokensUnverified(access: String, refresh: String) {
        prefs.edit()
            .putString("access_token", access)
            .putString("refresh_token", refresh)
            .putBoolean("is_logged_in", false)
            .apply()
        context.tokenDataStore.edit { preferences ->
            preferences[KEY_IS_LOGGED_IN] = false
        }
    }

    suspend fun setLoggedIn(loggedIn: Boolean) {
        prefs.edit()
            .putBoolean("is_logged_in", loggedIn)
            .apply()
        context.tokenDataStore.edit { preferences ->
            preferences[KEY_IS_LOGGED_IN] = loggedIn
        }
    }

    suspend fun saveRefreshToken(token: String) {
        prefs.edit().putString("refresh_token", token).apply()
    }

    suspend fun getAccessToken(): String? {
        return prefs.getString("access_token", null)
    }

    suspend fun getRefreshToken(): String? {
        return prefs.getString("refresh_token", null)
    }

    suspend fun clearTokens() {
        prefs.edit()
            .remove("access_token")
            .remove("refresh_token")
            .remove("is_logged_in")
            .apply()
        context.tokenDataStore.edit { preferences ->
            preferences[KEY_IS_LOGGED_IN] = false
        }
    }

    // Synchronous accessors to support okhttp synchronous interceptors
    fun getAccessTokenSync(): String? {
        return prefs.getString("access_token", null)
    }

    fun getRefreshTokenSync(): String? {
        return prefs.getString("refresh_token", null)
    }
}
