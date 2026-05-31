package com.medassist.ai.presentation.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.medassist.ai.presentation.theme.*

@Composable
fun MedTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    leading: @Composable (() -> Unit)? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
    placeholder: String? = null,
    isError: Boolean = false,
    errorMessage: String? = null,
    supportingText: String? = null,
    singleLine: Boolean = true,
    minLines: Int = 1,
    maxLines: Int = 1,
    keyboardType: KeyboardType = KeyboardType.Text,
    imeAction: ImeAction = ImeAction.Next,
    keyboardActions: androidx.compose.foundation.text.KeyboardActions = androidx.compose.foundation.text.KeyboardActions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    interactionSource: androidx.compose.foundation.interaction.MutableInteractionSource? = null
) {
    val isDark = androidx.compose.foundation.isSystemInDarkTheme()
    val actualInteractionSource = interactionSource ?: remember { androidx.compose.foundation.interaction.MutableInteractionSource() }

    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        leadingIcon = leading ?: leadingIcon?.let { { Icon(it, null, tint = if (isDark) MedOnSurfaceVariantDark else MedOnSurfaceVariant) } },
        trailingIcon = trailingIcon,
        placeholder = placeholder?.let { { Text(it, color = if (isDark) MedPlaceholderDark else MedPlaceholder) } },
        isError = isError,
        supportingText = {
            val msg = if (isError) errorMessage else supportingText
            msg?.let { Text(text = msg, style = MaterialTheme.typography.bodySmall) }
        },
        singleLine = singleLine,
        minLines = minLines,
        maxLines = maxLines,
        shape = RoundedCornerShape(12.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = if (isDark) MedPrimaryDark else MedPrimary,
            unfocusedBorderColor = if (isDark) MedOutlineDark else MedOutline,
            errorBorderColor = if (isDark) UrgencyEmergencyDark else UrgencyEmergency,
            focusedContainerColor = if (isDark) MedSurfaceDark else MedSurface,
            unfocusedContainerColor = if (isDark) MedSurfaceVariantDark else MedSurfaceVariant,
            focusedLabelColor = if (isDark) MedPrimaryDark else MedPrimary,
            focusedTextColor = if (isDark) MedOnSurfaceDark else MedOnSurface,
            unfocusedTextColor = if (isDark) MedOnSurfaceDark else MedOnSurface,
            errorLabelColor = if (isDark) UrgencyEmergencyDark else UrgencyEmergency,
            errorSupportingTextColor = if (isDark) UrgencyEmergencyDark else UrgencyEmergency
        ),
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = imeAction),
        keyboardActions = keyboardActions,
        visualTransformation = visualTransformation,
        enabled = enabled,
        readOnly = readOnly,
        interactionSource = actualInteractionSource,
        modifier = modifier.fillMaxWidth()
    )
}
