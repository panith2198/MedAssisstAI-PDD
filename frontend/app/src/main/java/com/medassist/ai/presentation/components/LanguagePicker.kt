package com.medassist.ai.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.medassist.ai.presentation.theme.*

enum class LanguagePickerVariant {
    ChipRow,
    BottomSheet
}

data class LanguageOption(
    val code: String,
    val name: String,
    val nativeName: String,
    val flagEmoji: String
)

val LanguageOptions = listOf(
    LanguageOption("en", "English", "English", "🇺🇸"),
    LanguageOption("hi", "Hindi", "हिन्दी", "🇮🇳"),
    LanguageOption("te", "Telugu", "తెలుగు", "🇮🇳"),
    LanguageOption("ar", "Arabic", "العربية", "🇸🇦"),
    LanguageOption("es", "Spanish", "Español", "🇪🇸"),
    LanguageOption("fr", "French", "Français", "🇫🇷"),
    LanguageOption("de", "German", "Deutsch", "🇩🇪")
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LanguagePicker(
    selectedLanguageCode: String,
    onLanguageSelected: (String) -> Unit,
    variant: LanguagePickerVariant,
    modifier: Modifier = Modifier,
    onDismissRequest: () -> Unit = {},
    isLanguageDetectionActive: Boolean = false
) {
    val isDark = isSystemInDarkTheme()
    val haptic = LocalHapticFeedback.current

    when (variant) {
        LanguagePickerVariant.ChipRow -> {
            LanguagePickerChipRow(
                selectedLanguageCode = selectedLanguageCode,
                onLanguageSelected = onLanguageSelected,
                isLanguageDetectionActive = isLanguageDetectionActive,
                modifier = modifier
            )
        }
        LanguagePickerVariant.BottomSheet -> {
            var searchQuery by remember { mutableStateOf("") }
            val filteredOptions = remember(searchQuery) {
                LanguageOptions.filter {
                    it.name.contains(searchQuery, ignoreCase = true) ||
                    it.nativeName.contains(searchQuery, ignoreCase = true) ||
                    it.code.contains(searchQuery, ignoreCase = true)
                }
            }

            ModalBottomSheet(
                onDismissRequest = onDismissRequest,
                shape = MedShapes.large,
                containerColor = if (isDark) MedSurfaceDark else MedSurface,
                scrimColor = Color.Black.copy(alpha = 0.5f),
                dragHandle = {
                    Box(
                        modifier = Modifier
                            .padding(vertical = 12.dp)
                            .width(40.dp)
                            .height(4.dp)
                            .background(
                                color = if (isDark) MedOutlineDark else MedOutlineVariant,
                                shape = RoundedCornerShape(2.dp)
                            )
                    )
                },
                modifier = modifier
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(bottom = 16.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Language,
                            contentDescription = null,
                            tint = if (isDark) MedOnSurfaceVariantDark else MedOnSurfaceVariant,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "Select Language",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = if (isDark) MedOnSurfaceDark else MedOnSurface
                        )
                    }

                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        placeholder = { Text("Search language...") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MedPrimary,
                            unfocusedBorderColor = if (isDark) MedOutlineDark else MedOutlineVariant,
                            focusedTextColor = if (isDark) MedOnSurfaceDark else MedOnSurface,
                            unfocusedTextColor = if (isDark) MedOnSurfaceDark else MedOnSurface,
                            focusedPlaceholderColor = if (isDark) MedOnSurfaceVariantDark else MedOnSurfaceVariant,
                            unfocusedPlaceholderColor = if (isDark) MedOnSurfaceVariantDark else MedOnSurfaceVariant,
                            focusedLeadingIconColor = if (isDark) MedOnSurfaceVariantDark else MedOnSurfaceVariant,
                            unfocusedLeadingIconColor = if (isDark) MedOnSurfaceVariantDark else MedOnSurfaceVariant
                        )
                    )

                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(filteredOptions) { option ->
                            val isSelected = option.code.equals(selectedLanguageCode, ignoreCase = true)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onLanguageSelected(option.code)
                                        onDismissRequest()
                                    }
                                    .padding(vertical = 12.dp, horizontal = 16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = option.flagEmoji,
                                    style = MaterialTheme.typography.titleLarge,
                                    modifier = Modifier.padding(end = 16.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = option.nativeName,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = if (isSelected) MedPrimary else (if (isDark) MedOnSurfaceDark else MedOnSurface)
                                    )
                                    Text(
                                        text = option.name,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (isDark) MedOnSurfaceVariantDark else MedOnSurfaceVariant
                                    )
                                }
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = "Selected",
                                        tint = MedPrimary,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LanguagePickerChipRow(
    selectedLanguageCode: String,
    onLanguageSelected: (String) -> Unit,
    isLanguageDetectionActive: Boolean,
    modifier: Modifier = Modifier
) {
    val isDark = isSystemInDarkTheme()
    val haptic = LocalHapticFeedback.current

    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (isLanguageDetectionActive) {
            val isAutoSelected = selectedLanguageCode.lowercase() == "auto"
            Surface(
                modifier = Modifier
                    .clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onLanguageSelected("auto")
                    },
                shape = RoundedCornerShape(100.dp),
                color = if (isAutoSelected) MedPrimaryContainer else (if (isDark) MedSurfaceVariantDark else MedSurfaceVariant),
                border = if (isAutoSelected) BorderStroke(1.dp, MedPrimary) else null
            ) {
                Text(
                    text = "Auto-detect",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    color = if (isAutoSelected) MedPrimary else (if (isDark) MedOnSurfaceVariantDark else MedOnSurfaceVariant),
                    modifier = Modifier
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                        .semantics {
                            contentDescription = "Auto-detect language option, ${if (isAutoSelected) "selected" else "not selected"}"
                        }
                )
            }
        }

        LanguageOptions.forEach { option ->
            val isSelected = option.code.equals(selectedLanguageCode, ignoreCase = true)
            Surface(
                modifier = Modifier
                    .clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onLanguageSelected(option.code)
                    },
                shape = RoundedCornerShape(100.dp),
                color = if (isSelected) MedPrimaryContainer else (if (isDark) MedSurfaceVariantDark else MedSurfaceVariant),
                border = if (isSelected) BorderStroke(1.dp, MedPrimary) else null
            ) {
                Text(
                    text = option.code.uppercase(),
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                    color = if (isSelected) MedPrimary else (if (isDark) MedOnSurfaceVariantDark else MedOnSurfaceVariant),
                    modifier = Modifier
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                        .semantics {
                            contentDescription = "${option.name} language option, ${if (isSelected) "selected" else "not selected"}"
                        }
                )
            }
        }
    }
}
