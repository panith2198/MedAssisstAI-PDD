package com.medassist.ai.presentation.settings

import android.app.Activity
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.medassist.ai.presentation.components.LanguageOptions
import com.medassist.ai.presentation.components.LanguagePicker
import com.medassist.ai.presentation.components.LanguagePickerVariant
import com.medassist.ai.presentation.components.MedAssistTopBar
import com.medassist.ai.presentation.components.MedCard
import com.medassist.ai.presentation.components.MedTextField
import com.medassist.ai.presentation.theme.*
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onNavigateBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val isDark = isSystemInDarkTheme()
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val scrollState = rememberScrollState()
    val snackbarHostState = remember { SnackbarHostState() }

    var showLanguagePicker by remember { mutableStateOf(false) }

    val currentLanguageName = remember(uiState.currentLanguage) {
        LanguageOptions.find { it.code.equals(uiState.currentLanguage, ignoreCase = true) }?.name ?: "English"
    }

    LaunchedEffect(viewModel.effects) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is SettingsEffect.ShowSnackbar -> {
                    snackbarHostState.showSnackbar(effect.message)
                }
                SettingsEffect.RestartApp -> {
                    snackbarHostState.showSnackbar("Restarting app to apply language change...")
                    delay(1500)
                    (context as? Activity)?.recreate()
                }
                SettingsEffect.NavigateToLogin -> {
                    // Handled automatically by NavGraph listening to TokenManager.isLoggedIn
                }
            }
        }
    }

    Scaffold(
        topBar = {
            MedAssistTopBar(
                title = "Settings",
                onBackClick = onNavigateBack
            )
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        containerColor = if (isDark) MedBackgroundDark else MedBackground
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // ──────────────── ACCOUNT SECTION ────────────────
            Text(
                text = "ACCOUNT",
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.Bold,
                    color = if (isDark) MedOnSurfaceVariantDark else MedOnSurfaceVariant
                ),
                modifier = Modifier.padding(top = 12.dp, start = 4.dp)
            )

            MedCard {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    // Non-editable Email row
                    ListItem(
                        headlineContent = { Text("Email Address", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)) },
                        supportingContent = { Text(uiState.email.ifEmpty { "Loading..." }) },
                        leadingContent = {
                            Icon(
                                imageVector = Icons.Rounded.Email,
                                contentDescription = null,
                                tint = if (isDark) MedOnSurfaceVariantDark else MedOnSurfaceVariant
                            )
                        },
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent)
                    )
                    HorizontalDivider(color = if (isDark) MedOutlineDark else MedOutlineVariant)

                    // Change Password row
                    ListItem(
                        headlineContent = { Text("Change Password") },
                        supportingContent = { Text("Update security credentials") },
                        leadingContent = {
                            Icon(
                                imageVector = Icons.Rounded.VpnKey,
                                contentDescription = null,
                                tint = MedPrimary
                            )
                        },
                        trailingContent = {
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = null,
                                tint = if (isDark) MedOnSurfaceVariantDark else MedOnSurfaceVariant
                            )
                        },
                        modifier = Modifier.clickable {
                            viewModel.onEvent(SettingsEvent.ChangePasswordClicked)
                        },
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent)
                    )
                    HorizontalDivider(color = if (isDark) MedOutlineDark else MedOutlineVariant)

                    // Delete Account danger row
                    ListItem(
                        headlineContent = {
                            Text(
                                text = "Delete Account",
                                color = if (isDark) UrgencyEmergencyDark else UrgencyEmergency,
                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold)
                            )
                        },
                        supportingContent = { Text("Permanently delete account and local data") },
                        leadingContent = {
                            Icon(
                                imageVector = Icons.Rounded.DeleteForever,
                                contentDescription = null,
                                tint = if (isDark) UrgencyEmergencyDark else UrgencyEmergency
                            )
                        },
                        modifier = Modifier.clickable {
                            viewModel.onEvent(SettingsEvent.DeleteAccountClicked)
                        },
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent)
                    )
                }
            }

            // ──────────────── PREFERENCES SECTION ────────────────
            Text(
                text = "PREFERENCES",
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.Bold,
                    color = if (isDark) MedOnSurfaceVariantDark else MedOnSurfaceVariant
                ),
                modifier = Modifier.padding(top = 12.dp, start = 4.dp)
            )

            MedCard {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    // Language row
                    ListItem(
                        headlineContent = { Text("Language") },
                        supportingContent = { Text(currentLanguageName) },
                        leadingContent = {
                            Icon(
                                imageVector = Icons.Rounded.Language,
                                contentDescription = null,
                                tint = MedSecondary
                            )
                        },
                        trailingContent = {
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = null,
                                tint = if (isDark) MedOnSurfaceVariantDark else MedOnSurfaceVariant
                            )
                        },
                        modifier = Modifier.clickable {
                            showLanguagePicker = true
                        },
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent)
                    )
                    HorizontalDivider(color = if (isDark) MedOutlineDark else MedOutlineVariant)

                    // 3-way Dark Mode toggle
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val darkIcon = when (uiState.darkModePreference) {
                                1 -> Icons.Rounded.LightMode
                                2 -> Icons.Rounded.DarkMode
                                else -> Icons.Rounded.BrightnessAuto
                            }
                            Icon(
                                imageVector = darkIcon,
                                contentDescription = null,
                                tint = MedPrimary
                            )
                            Text(
                                text = "Dark Mode",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                color = if (isDark) MedOnSurfaceDark else MedOnSurface
                            )
                        }

                        SingleChoiceSegmentedButtonRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp)
                        ) {
                            val options = listOf("System", "Light", "Dark")
                            options.forEachIndexed { index, label ->
                                SegmentedButton(
                                    selected = uiState.darkModePreference == index,
                                    onClick = { viewModel.onEvent(SettingsEvent.DarkModeChanged(index)) },
                                    shape = SegmentedButtonDefaults.itemShape(index = index, count = options.size),
                                    colors = SegmentedButtonDefaults.colors(
                                        activeContainerColor = if (isDark) MedPrimaryContainerDark else MedPrimaryContainer,
                                        activeContentColor = if (isDark) MedOnPrimaryContainerDark else MedOnPrimaryContainer,
                                        inactiveContainerColor = Color.Transparent,
                                        inactiveContentColor = if (isDark) MedOnSurfaceVariantDark else MedOnSurfaceVariant
                                    )
                                ) {
                                    Text(label, style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }
                    HorizontalDivider(color = if (isDark) MedOutlineDark else MedOutlineVariant)

                    // Notification Preferences
                    ListItem(
                        headlineContent = { Text("Push Notifications") },
                        supportingContent = { Text("Master toggle for settings notifications") },
                        leadingContent = {
                            Icon(
                                imageVector = Icons.Rounded.Notifications,
                                contentDescription = null,
                                tint = MedPrimary
                            )
                        },
                        trailingContent = {
                            Switch(
                                checked = uiState.notifMaster,
                                onCheckedChange = { viewModel.onEvent(SettingsEvent.NotifMasterChanged(it)) },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = MedPrimary
                                )
                            )
                        },
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent)
                    )

                    // Sub-Notification Switches (dependent on Master notification switch)
                    if (uiState.notifMaster) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 32.dp)
                        ) {
                            ListItem(
                                headlineContent = { Text("Lab Reports Ready", style = MaterialTheme.typography.bodyMedium) },
                                supportingContent = { Text("Notify when AI report analysis completes") },
                                trailingContent = {
                                    Switch(
                                        checked = uiState.notifLabReady,
                                        onCheckedChange = { viewModel.onEvent(SettingsEvent.NotifLabReadyChanged(it)) },
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = Color.White,
                                            checkedTrackColor = MedPrimary
                                        )
                                    )
                                },
                                colors = ListItemDefaults.colors(containerColor = Color.Transparent)
                            )
                            ListItem(
                                headlineContent = { Text("Urgency Alerts", style = MaterialTheme.typography.bodyMedium) },
                                supportingContent = { Text("Alert for high risk symptom triage") },
                                trailingContent = {
                                    Switch(
                                        checked = uiState.notifUrgencyAlerts,
                                        onCheckedChange = { viewModel.onEvent(SettingsEvent.NotifUrgencyAlertsChanged(it)) },
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = Color.White,
                                            checkedTrackColor = MedPrimary
                                        )
                                    )
                                },
                                colors = ListItemDefaults.colors(containerColor = Color.Transparent)
                            )
                        }
                    }
                }
            }

            // ──────────────── ABOUT SECTION ────────────────
            Text(
                text = "ABOUT",
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.Bold,
                    color = if (isDark) MedOnSurfaceVariantDark else MedOnSurfaceVariant
                ),
                modifier = Modifier.padding(top = 12.dp, start = 4.dp)
            )

            MedCard {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    ListItem(
                        headlineContent = { Text("App Version") },
                        trailingContent = {
                            Text(
                                text = uiState.appVersion,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (isDark) MedOnSurfaceDark else MedOnSurface
                            )
                        },
                        leadingContent = {
                            Icon(
                                imageVector = Icons.Rounded.Info,
                                contentDescription = null,
                                tint = if (isDark) MedOnSurfaceVariantDark else MedOnSurfaceVariant
                            )
                        },
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent)
                    )
                    HorizontalDivider(color = if (isDark) MedOutlineDark else MedOutlineVariant)

                    ListItem(
                        headlineContent = { Text("Privacy Policy") },
                        trailingContent = {
                            Icon(
                                imageVector = Icons.Rounded.OpenInNew,
                                contentDescription = null,
                                tint = if (isDark) MedOnSurfaceVariantDark else MedOnSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        modifier = Modifier.clickable {
                            uriHandler.openUri("https://medassist.ai/privacy")
                        },
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent)
                    )
                    HorizontalDivider(color = if (isDark) MedOutlineDark else MedOutlineVariant)

                    ListItem(
                        headlineContent = { Text("Terms of Service") },
                        trailingContent = {
                            Icon(
                                imageVector = Icons.Rounded.OpenInNew,
                                contentDescription = null,
                                tint = if (isDark) MedOnSurfaceVariantDark else MedOnSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        modifier = Modifier.clickable {
                            uriHandler.openUri("https://medassist.ai/terms")
                        },
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent)
                    )
                    HorizontalDivider(color = if (isDark) MedOutlineDark else MedOutlineVariant)

                    ListItem(
                        headlineContent = { Text("Acknowledgements") },
                        trailingContent = {
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = null,
                                tint = if (isDark) MedOnSurfaceVariantDark else MedOnSurfaceVariant
                            )
                        },
                        modifier = Modifier.clickable {
                            uriHandler.openUri("https://medassist.ai/credits")
                        },
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent)
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            // ──────────────── LOGOUT BUTTON ────────────────
            TextButton(
                onClick = { viewModel.onEvent(SettingsEvent.LogoutClicked) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                colors = ButtonDefaults.textButtonColors(
                    contentColor = if (isDark) UrgencyEmergencyDark else UrgencyEmergency
                )
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.ExitToApp,
                        contentDescription = "Log Out",
                        tint = if (isDark) UrgencyEmergencyDark else UrgencyEmergency
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Log Out", style = MaterialTheme.typography.labelLarge)
                }
            }

            Spacer(Modifier.height(24.dp))
        }
    }

    // ──────────────── DIALOGS ────────────────

    // 1. Language Bottom Sheet
    if (showLanguagePicker) {
        LanguagePicker(
            selectedLanguageCode = uiState.currentLanguage,
            onLanguageSelected = { viewModel.onEvent(SettingsEvent.LanguageChanged(it)) },
            onDismissRequest = { showLanguagePicker = false },
            variant = LanguagePickerVariant.BottomSheet
        )
    }

    // 2. Change Password Dialog
    if (uiState.showChangePasswordDialog) {
        AlertDialog(
            onDismissRequest = { viewModel.onEvent(SettingsEvent.ChangePasswordCancelled) },
            title = {
                Text(
                    text = "Change Password",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = if (isDark) MedOnSurfaceDark else MedOnSurface
                )
            },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    MedTextField(
                        value = uiState.oldPassword,
                        onValueChange = { viewModel.onEvent(SettingsEvent.OldPasswordChanged(it)) },
                        label = "Old Password",
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardType = KeyboardType.Password
                    )
                    MedTextField(
                        value = uiState.newPassword,
                        onValueChange = { viewModel.onEvent(SettingsEvent.NewPasswordChanged(it)) },
                        label = "New Password",
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardType = KeyboardType.Password
                    )
                    MedTextField(
                        value = uiState.confirmPassword,
                        onValueChange = { viewModel.onEvent(SettingsEvent.ConfirmPasswordChanged(it)) },
                        label = "Confirm New Password",
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardType = KeyboardType.Password
                    )
                    if (uiState.passwordError != null) {
                        Text(
                            text = uiState.passwordError!!,
                            color = if (isDark) UrgencyEmergencyDark else UrgencyEmergency,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(start = 4.dp)
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { viewModel.onEvent(SettingsEvent.ChangePasswordConfirmed) },
                    enabled = !uiState.isChangingPassword,
                    colors = ButtonDefaults.buttonColors(containerColor = MedPrimary),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    if (uiState.isChangingPassword) {
                        CircularProgressIndicator(
                            color = Color.White,
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text("Save Changes")
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.onEvent(SettingsEvent.ChangePasswordCancelled) }) {
                    Text("Cancel")
                }
            },
            shape = RoundedCornerShape(16.dp),
            containerColor = if (isDark) MedSurfaceDark else MedSurface
        )
    }

    // 3. Delete Account Dialog
    if (uiState.showDeleteAccountDialog) {
        AlertDialog(
            onDismissRequest = { viewModel.onEvent(SettingsEvent.DeleteAccountCancelled) },
            title = {
                Text(
                    text = "Delete Account?",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = if (isDark) UrgencyEmergencyDark else UrgencyEmergency
                )
            },
            text = {
                Text(
                    text = "This action is irreversible. All of your symptom checks, lab history, and chat conversations will be deleted permanently from this device and our servers.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isDark) MedOnSurfaceDark else MedOnSurface
                )
            },
            confirmButton = {
                Button(
                    onClick = { viewModel.onEvent(SettingsEvent.DeleteAccountConfirmed) },
                    enabled = !uiState.isLoading,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isDark) UrgencyEmergencyDark else UrgencyEmergency
                    ),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    if (uiState.isLoading) {
                        CircularProgressIndicator(
                            color = Color.White,
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text("Delete Permanently", color = Color.White)
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.onEvent(SettingsEvent.DeleteAccountCancelled) }) {
                    Text("Cancel")
                }
            },
            shape = RoundedCornerShape(16.dp),
            containerColor = if (isDark) MedSurfaceDark else MedSurface
        )
    }

    // 4. Logout Confirmation Dialog
    if (uiState.showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { viewModel.onEvent(SettingsEvent.LogoutCancelled) },
            title = {
                Text(
                    text = "Log Out?",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = if (isDark) MedOnSurfaceDark else MedOnSurface
                )
            },
            text = {
                Text(
                    text = "Are you sure you want to log out? Any unsaved changes will be lost.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isDark) MedOnSurfaceDark else MedOnSurface
                )
            },
            confirmButton = {
                Button(
                    onClick = { viewModel.onEvent(SettingsEvent.LogoutConfirmed) },
                    enabled = !uiState.isLoading,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isDark) UrgencyEmergencyDark else UrgencyEmergency
                    ),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    if (uiState.isLoading) {
                        CircularProgressIndicator(
                            color = Color.White,
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text("Log Out", color = Color.White)
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.onEvent(SettingsEvent.LogoutCancelled) }) {
                    Text("Cancel")
                }
            },
            shape = RoundedCornerShape(16.dp),
            containerColor = if (isDark) MedSurfaceDark else MedSurface
        )
    }
}
