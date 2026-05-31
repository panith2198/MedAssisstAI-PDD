package com.medassist.ai.presentation.medication

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.medassist.ai.presentation.components.MedAssistTopBar
import com.medassist.ai.presentation.components.MedCard
import com.medassist.ai.presentation.components.AmbientBackground
import com.medassist.ai.presentation.theme.*
import java.util.Calendar

@Composable
fun MedicationReminderScreen(
    onNavigateBack: () -> Unit,
    viewModel: MedicationReminderViewModel = hiltViewModel()
) {
    val isDark = isSystemInDarkTheme()
    val scrollState = rememberScrollState()
    val uiState by viewModel.uiState.collectAsState()

    var showAddDialog by remember { mutableStateOf(false) }

    AmbientBackground {
        Scaffold(
            topBar = {
                MedAssistTopBar(
                    title = "Medication Reminders",
                    onBackClick = onNavigateBack
                )
            },
            containerColor = Color.Transparent,
            floatingActionButton = {
                FloatingActionButton(
                    onClick = { showAddDialog = true },
                    containerColor = MedPrimary,
                    contentColor = Color.White,
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Add reminder")
                }
            }
        ) { paddingValues ->
            if (uiState.isLoading) {
                Box(
                    modifier = Modifier.fillMaxSize().padding(paddingValues),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = MedPrimary)
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues)
                        .verticalScroll(scrollState)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Header Promo
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = if (isDark) MedPrimaryContainerDark else MedPrimaryContainer
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Alarm,
                                contentDescription = null,
                                tint = if (isDark) MedOnPrimaryContainerDark else MedOnPrimaryContainer,
                                modifier = Modifier.size(32.dp)
                            )
                            Spacer(modifier = Modifier.width(16.dp))
                            Column {
                                Text(
                                    text = "Take Your Meds on Time",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (isDark) MedOnPrimaryContainerDark else MedOnPrimaryContainer
                                )
                                Text(
                                    text = "Tick off your prescribed medicine logs to maintain compliance and avoid missing doses.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isDark) MedOnPrimaryContainerDark else MedOnPrimaryContainer
                                )
                            }
                        }
                    }

                    Text(
                        text = "Today's Prescription Reminders",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (isDark) MedOnBackgroundDark else MedOnBackground
                    )

                    // Render Medications
                    if (uiState.medications.isEmpty()) {
                        Text(
                            text = "No medications scheduled today.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (isDark) MedOnSurfaceVariantDark else MedOnSurfaceVariant,
                            modifier = Modifier.padding(vertical = 12.dp)
                        )
                    } else {
                        uiState.medications.forEach { med ->
                            val taken = !med.is_active // if inactive, consider taken or disabled for day
                            MedCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(onClick = {
                                            viewModel.toggleMedication(med.uuid)
                                        }) {
                                            Icon(
                                                imageVector = if (taken) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                                contentDescription = "Toggle status",
                                                tint = if (taken) UrgencyLow else if (isDark) MedOutlineDark else MedOutline,
                                                modifier = Modifier.size(28.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column {
                                            Text(
                                                text = med.medication_name,
                                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                                                color = if (isDark) MedOnSurfaceDark else MedOnSurface
                                            )
                                            val displayEndDate = if (!med.end_date.isNullOrEmpty()) " · Ends: ${med.end_date}" else ""
                                            Text(
                                                text = "${med.dosage} · ${med.frequency}$displayEndDate",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = if (isDark) MedOnSurfaceVariantDark else MedOnSurfaceVariant
                                            )
                                        }
                                    }

                                    Text(
                                        text = med.reminder_time,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MedPrimary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (showAddDialog) {
            val context = LocalContext.current
            var medName by remember { mutableStateOf("") }
            var dosage by remember { mutableStateOf("") }
            var frequency by remember { mutableStateOf("Daily") }
            var time by remember { mutableStateOf("08:00 AM") }
            var endDate by remember { mutableStateOf("") }

            var dropdownExpanded by remember { mutableStateOf(false) }
            val frequencies = listOf("Daily", "Weekly", "Morning", "Evening", "Nightly")

            AlertDialog(
                onDismissRequest = { showAddDialog = false },
                title = {
                    Text(
                        text = "Add Medication Reminder",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (isDark) MedOnSurfaceDark else MedOnSurface
                    )
                },
                text = {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        OutlinedTextField(
                            value = medName,
                            onValueChange = { medName = it },
                            label = { Text("Medication Name (e.g. Metformin)") },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = MedPrimary,
                                unfocusedBorderColor = if (isDark) MedOutlineDark else MedOutline,
                                focusedContainerColor = if (isDark) MedSurfaceDark else MedSurface,
                                unfocusedContainerColor = if (isDark) MedSurfaceVariantDark else MedSurfaceVariant,
                                focusedLabelColor = MedPrimary,
                                unfocusedLabelColor = if (isDark) MedOnSurfaceVariantDark else MedOnSurfaceVariant,
                                focusedTextColor = if (isDark) MedOnSurfaceDark else MedOnSurface,
                                unfocusedTextColor = if (isDark) MedOnSurfaceDark else MedOnSurface
                            )
                        )
                        OutlinedTextField(
                            value = dosage,
                            onValueChange = { dosage = it },
                            label = { Text("Dosage (e.g. 500 mg)") },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = MedPrimary,
                                unfocusedBorderColor = if (isDark) MedOutlineDark else MedOutline,
                                focusedContainerColor = if (isDark) MedSurfaceDark else MedSurface,
                                unfocusedContainerColor = if (isDark) MedSurfaceVariantDark else MedSurfaceVariant,
                                focusedLabelColor = MedPrimary,
                                unfocusedLabelColor = if (isDark) MedOnSurfaceVariantDark else MedOnSurfaceVariant,
                                focusedTextColor = if (isDark) MedOnSurfaceDark else MedOnSurface,
                                unfocusedTextColor = if (isDark) MedOnSurfaceDark else MedOnSurface
                            )
                        )

                        // Dropdown Frequency Input
                        Box(modifier = Modifier.fillMaxWidth()) {
                            OutlinedTextField(
                                value = frequency,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Frequency") },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = MedPrimary,
                                    unfocusedBorderColor = if (isDark) MedOutlineDark else MedOutline,
                                    focusedContainerColor = if (isDark) MedSurfaceDark else MedSurface,
                                    unfocusedContainerColor = if (isDark) MedSurfaceVariantDark else MedSurfaceVariant,
                                    focusedTextColor = if (isDark) MedOnSurfaceDark else MedOnSurface,
                                    unfocusedTextColor = if (isDark) MedOnSurfaceDark else MedOnSurface
                                )
                            )
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .clickable { dropdownExpanded = true }
                            )
                            DropdownMenu(
                                expanded = dropdownExpanded,
                                onDismissRequest = { dropdownExpanded = false },
                                modifier = Modifier.fillMaxWidth(0.8f)
                            ) {
                                frequencies.forEach { freq ->
                                    DropdownMenuItem(
                                        text = { Text(freq) },
                                        onClick = {
                                            frequency = freq
                                            dropdownExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        // Time Picker Input
                        Box(modifier = Modifier.fillMaxWidth()) {
                            OutlinedTextField(
                                value = time,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Select Time") },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = MedPrimary,
                                    unfocusedBorderColor = if (isDark) MedOutlineDark else MedOutline,
                                    focusedContainerColor = if (isDark) MedSurfaceDark else MedSurface,
                                    unfocusedContainerColor = if (isDark) MedSurfaceVariantDark else MedSurfaceVariant,
                                    focusedTextColor = if (isDark) MedOnSurfaceDark else MedOnSurface,
                                    unfocusedTextColor = if (isDark) MedOnSurfaceDark else MedOnSurface
                                )
                            )
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .clickable {
                                        val calendar = Calendar.getInstance()
                                        val timePickerDialog = TimePickerDialog(
                                            context,
                                            { _, hourOfDay, minuteOfHour ->
                                                val amPm = if (hourOfDay < 12) "AM" else "PM"
                                                val displayHour = if (hourOfDay == 0) 12 else if (hourOfDay > 12) hourOfDay - 12 else hourOfDay
                                                val formattedTime = String.format("%02d:%02d %s", displayHour, minuteOfHour, amPm)
                                                time = formattedTime
                                            },
                                            calendar.get(Calendar.HOUR_OF_DAY),
                                            calendar.get(Calendar.MINUTE),
                                            false
                                        )
                                        timePickerDialog.show()
                                    }
                            )
                        }

                        // End Date Picker Input
                        Box(modifier = Modifier.fillMaxWidth()) {
                            OutlinedTextField(
                                value = endDate,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("End Date (Optional)") },
                                placeholder = { Text("Select End Date") },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = MedPrimary,
                                    unfocusedBorderColor = if (isDark) MedOutlineDark else MedOutline,
                                    focusedContainerColor = if (isDark) MedSurfaceDark else MedSurface,
                                    unfocusedContainerColor = if (isDark) MedSurfaceVariantDark else MedSurfaceVariant,
                                    focusedTextColor = if (isDark) MedOnSurfaceDark else MedOnSurface,
                                    unfocusedTextColor = if (isDark) MedOnSurfaceDark else MedOnSurface
                                )
                            )
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .clickable {
                                        val calendar = Calendar.getInstance()
                                        val datePickerDialog = DatePickerDialog(
                                            context,
                                            { _, year, month, dayOfMonth ->
                                                endDate = String.format("%04d-%02d-%02d", year, month + 1, dayOfMonth)
                                            },
                                            calendar.get(Calendar.YEAR),
                                            calendar.get(Calendar.MONTH),
                                            calendar.get(Calendar.DAY_OF_MONTH)
                                        )
                                        datePickerDialog.show()
                                    }
                            )
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            if (medName.isNotEmpty()) {
                                viewModel.addMedication(
                                    name = medName,
                                    dosage = dosage,
                                    frequency = frequency,
                                    time = time,
                                    endDate = if (endDate.isEmpty()) null else endDate
                                )
                            }
                            showAddDialog = false
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MedPrimary)
                    ) {
                        Text("Add", color = Color.White)
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = { showAddDialog = false },
                        colors = ButtonDefaults.textButtonColors(contentColor = MedPrimary)
                    ) {
                        Text("Cancel")
                    }
                },
                containerColor = if (isDark) MedSurfaceDark else MedSurface,
                shape = RoundedCornerShape(16.dp)
            )
        }
    }
}
