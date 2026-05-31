package com.medassist.ai.presentation.settings

data class SettingsUiState(
    val email: String = "",
    val currentLanguage: String = "en",
    val darkModePreference: Int = 0, // 0=System, 1=Light, 2=Dark
    val notifMaster: Boolean = true,
    val notifLabReady: Boolean = true,
    val notifUrgencyAlerts: Boolean = true,
    val appVersion: String = "1.0.0",
    val isLoading: Boolean = false,
    
    // Dialog visibility states
    val showChangePasswordDialog: Boolean = false,
    val showDeleteAccountDialog: Boolean = false,
    val showLogoutDialog: Boolean = false,
    
    // Change password form states
    val oldPassword: String = "",
    val newPassword: String = "",
    val confirmPassword: String = "",
    val passwordError: String? = null,
    val isChangingPassword: Boolean = false
)

sealed interface SettingsEvent {
    object LoadProfile : SettingsEvent
    data class LanguageChanged(val languageCode: String) : SettingsEvent
    data class DarkModeChanged(val mode: Int) : SettingsEvent
    data class NotifMasterChanged(val enabled: Boolean) : SettingsEvent
    data class NotifLabReadyChanged(val enabled: Boolean) : SettingsEvent
    data class NotifUrgencyAlertsChanged(val enabled: Boolean) : SettingsEvent
    
    // Logout flow events
    object LogoutClicked : SettingsEvent
    object LogoutConfirmed : SettingsEvent
    object LogoutCancelled : SettingsEvent
    
    // Delete account flow events
    object DeleteAccountClicked : SettingsEvent
    object DeleteAccountConfirmed : SettingsEvent
    object DeleteAccountCancelled : SettingsEvent
    
    // Change password flow events
    object ChangePasswordClicked : SettingsEvent
    data class OldPasswordChanged(val value: String) : SettingsEvent
    data class NewPasswordChanged(val value: String) : SettingsEvent
    data class ConfirmPasswordChanged(val value: String) : SettingsEvent
    object ChangePasswordConfirmed : SettingsEvent
    object ChangePasswordCancelled : SettingsEvent
}

sealed interface SettingsEffect {
    object RestartApp : SettingsEffect
    object NavigateToLogin : SettingsEffect
    data class ShowSnackbar(val message: String) : SettingsEffect
}
