package com.medassist.ai

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.core.view.WindowCompat
import androidx.lifecycle.lifecycleScope
import com.medassist.ai.data.local.preferences.TokenManager
import com.medassist.ai.data.local.preferences.UserPreferences
import com.medassist.ai.presentation.navigation.NavGraph
import com.medassist.ai.presentation.theme.MedAssistTheme
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.Locale
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject lateinit var userPreferences: UserPreferences
    @Inject lateinit var tokenManager: TokenManager

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        
        // Setup edge-to-edge display
        WindowCompat.setDecorFitsSystemWindows(window, false)
        enableEdgeToEdge()

        // Handle auto-logout on session expiration
        lifecycleScope.launch {
            for (event in com.medassist.ai.data.remote.interceptor.TokenRefreshInterceptor.logoutChannel) {
                tokenManager.clearTokens()
            }
        }

        setContent {
            // Observe TokenManager.isLoggedIn Flow to reactively update the graphs
            val isLoggedIn by tokenManager.isLoggedIn.collectAsState()
            val darkModePref by userPreferences.darkModePreference.collectAsState(initial = 0)
            val useDarkTheme = when (darkModePref) {
                1 -> false
                2 -> true
                else -> androidx.compose.foundation.isSystemInDarkTheme()
            }

            MedAssistTheme(darkTheme = useDarkTheme) {
                NavGraph(
                    userPreferences = userPreferences,
                    tokenManager = tokenManager,
                    isLoggedIn = isLoggedIn,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // Applies saved language locale on resume
        lifecycleScope.launch {
            val languageCode = userPreferences.selectedLanguage.first()
            applyLanguageLocale(languageCode)
        }
    }

    private fun applyLanguageLocale(languageCode: String) {
        val locale = Locale(languageCode)
        Locale.setDefault(locale)
        val config = resources.configuration
        config.setLocale(locale)
        resources.updateConfiguration(config, resources.displayMetrics)
    }
}
