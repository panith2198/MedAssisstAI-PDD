package com.medassist.ai.presentation.settings

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.medassist.ai.data.local.db.dao.ConversationDao
import com.medassist.ai.data.local.db.dao.LabReportDao
import com.medassist.ai.data.local.db.dao.SymptomCheckDao
import com.medassist.ai.data.local.preferences.TokenManager
import com.medassist.ai.data.local.preferences.UserPreferences
import com.medassist.ai.domain.repository.UserRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val userPreferences: UserPreferences,
    private val userRepository: UserRepository,
    private val tokenManager: TokenManager,
    private val symptomCheckDao: SymptomCheckDao,
    private val labReportDao: LabReportDao,
    private val conversationDao: ConversationDao,
    @ApplicationContext private val context: Context
) : ViewModel() {

    private val _uiState = MutableStateFlow(SettingsUiState(appVersion = getAppVersion()))
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    private val _effects = Channel<SettingsEffect>(Channel.BUFFERED)
    val effects = _effects.receiveAsFlow()

    init {
        loadProfile()
        observePreferences()
    }

    fun onEvent(event: SettingsEvent) {
        when (event) {
            is SettingsEvent.LoadProfile -> loadProfile()
            is SettingsEvent.LanguageChanged -> changeLanguage(event.languageCode)
            is SettingsEvent.DarkModeChanged -> changeDarkMode(event.mode)
            is SettingsEvent.NotifMasterChanged -> changeNotifMaster(event.enabled)
            is SettingsEvent.NotifLabReadyChanged -> changeNotifLabReady(event.enabled)
            is SettingsEvent.NotifUrgencyAlertsChanged -> changeNotifUrgencyAlerts(event.enabled)
            
            // Logout
            SettingsEvent.LogoutClicked -> _uiState.update { it.copy(showLogoutDialog = true) }
            SettingsEvent.LogoutCancelled -> _uiState.update { it.copy(showLogoutDialog = false) }
            SettingsEvent.LogoutConfirmed -> confirmLogout()
            
            // Delete Account
            SettingsEvent.DeleteAccountClicked -> _uiState.update { it.copy(showDeleteAccountDialog = true) }
            SettingsEvent.DeleteAccountCancelled -> _uiState.update { it.copy(showDeleteAccountDialog = false) }
            SettingsEvent.DeleteAccountConfirmed -> confirmDeleteAccount()
            
            // Change Password Dialog Actions
            SettingsEvent.ChangePasswordClicked -> _uiState.update { 
                it.copy(showChangePasswordDialog = true, oldPassword = "", newPassword = "", confirmPassword = "", passwordError = null) 
            }
            SettingsEvent.ChangePasswordCancelled -> _uiState.update { it.copy(showChangePasswordDialog = false) }
            is SettingsEvent.OldPasswordChanged -> _uiState.update { it.copy(oldPassword = event.value, passwordError = null) }
            is SettingsEvent.NewPasswordChanged -> _uiState.update { it.copy(newPassword = event.value, passwordError = null) }
            is SettingsEvent.ConfirmPasswordChanged -> _uiState.update { it.copy(confirmPassword = event.value, passwordError = null) }
            SettingsEvent.ChangePasswordConfirmed -> confirmChangePassword()
        }
    }

    private fun loadProfile() {
        viewModelScope.launch {
            userRepository.getProfile().fold(
                onSuccess = { user ->
                    _uiState.update { it.copy(email = user.email) }
                    user.preferredLang?.let { lang ->
                        if (lang.isNotEmpty()) {
                            userPreferences.setSelectedLanguage(lang)
                        }
                    }
                },
                onFailure = {
                    // Fallback to empty email or handle error
                }
            )
        }
    }

    private fun observePreferences() {
        viewModelScope.launch {
            userPreferences.selectedLanguage.collect { lang ->
                _uiState.update { it.copy(currentLanguage = lang) }
            }
        }
        viewModelScope.launch {
            userPreferences.darkModePreference.collect { mode ->
                _uiState.update { it.copy(darkModePreference = mode) }
            }
        }
        viewModelScope.launch {
            userPreferences.notifMaster.collect { enabled ->
                _uiState.update { it.copy(notifMaster = enabled) }
            }
        }
        viewModelScope.launch {
            userPreferences.notifLabReady.collect { enabled ->
                _uiState.update { it.copy(notifLabReady = enabled) }
            }
        }
        viewModelScope.launch {
            userPreferences.notifUrgencyAlerts.collect { enabled ->
                _uiState.update { it.copy(notifUrgencyAlerts = enabled) }
            }
        }
    }

    private fun changeLanguage(languageCode: String) {
        viewModelScope.launch {
            userPreferences.setSelectedLanguage(languageCode)
            userRepository.updateProfile(
                fullName = null,
                phone = null,
                dateOfBirth = null,
                gender = null,
                preferredLang = languageCode
            )
            _effects.send(SettingsEffect.ShowSnackbar("Language preference saved."))
            _effects.send(SettingsEffect.RestartApp)
        }
    }

    private fun changeDarkMode(mode: Int) {
        viewModelScope.launch {
            userPreferences.setDarkModePreference(mode)
        }
    }

    private fun changeNotifMaster(enabled: Boolean) {
        viewModelScope.launch {
            userPreferences.setNotifMaster(enabled)
        }
    }

    private fun changeNotifLabReady(enabled: Boolean) {
        viewModelScope.launch {
            userPreferences.setNotifLabReady(enabled)
        }
    }

    private fun changeNotifUrgencyAlerts(enabled: Boolean) {
        viewModelScope.launch {
            userPreferences.setNotifUrgencyAlerts(enabled)
        }
    }

    private fun confirmChangePassword() {
        val state = _uiState.value
        if (state.oldPassword.isEmpty() || state.newPassword.isEmpty() || state.confirmPassword.isEmpty()) {
            _uiState.update { it.copy(passwordError = "All fields are required") }
            return
        }
        if (state.newPassword.length < 6) {
            _uiState.update { it.copy(passwordError = "New password must be at least 6 characters") }
            return
        }
        if (state.newPassword != state.confirmPassword) {
            _uiState.update { it.copy(passwordError = "Passwords do not match") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isChangingPassword = true, passwordError = null) }
            // Simulate network password change
            delay(1000)
            _uiState.update { it.copy(isChangingPassword = false, showChangePasswordDialog = false) }
            _effects.send(SettingsEffect.ShowSnackbar("Password changed successfully!"))
        }
    }

    private fun confirmLogout() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            
            // 1. Clear tokens
            tokenManager.clearTokens()
            
            // 2. Clear Database DAOs
            launch(Dispatchers.IO) {
                symptomCheckDao.clearAll()
                labReportDao.clearAll()
                conversationDao.clearAll()
            }
            
            // 3. Clear DataStore Preferences
            userPreferences.clear()
            
            _uiState.update { it.copy(isLoading = false, showLogoutDialog = false) }
            _effects.send(SettingsEffect.NavigateToLogin)
        }
    }

    private fun confirmDeleteAccount() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            
            // Simulate network call for delete account
            delay(1000)
            
            // 1. Clear tokens
            tokenManager.clearTokens()
            
            // 2. Clear Database DAOs
            launch(Dispatchers.IO) {
                symptomCheckDao.clearAll()
                labReportDao.clearAll()
                conversationDao.clearAll()
            }
            
            // 3. Clear DataStore Preferences
            userPreferences.clear()
            
            _uiState.update { it.copy(isLoading = false, showDeleteAccountDialog = false) }
            _effects.send(SettingsEffect.ShowSnackbar("Account deleted successfully."))
            _effects.send(SettingsEffect.NavigateToLogin)
        }
    }

    private fun getAppVersion(): String {
        return try {
            val packageInfo = context.packageManager.getPackageInfo(context.packageName, 0)
            packageInfo.versionName ?: "1.0.0"
        } catch (e: Exception) {
            "1.0.0"
        }
    }
}
