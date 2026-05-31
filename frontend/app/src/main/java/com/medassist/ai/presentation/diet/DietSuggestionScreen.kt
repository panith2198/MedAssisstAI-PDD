package com.medassist.ai.presentation.diet

import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.medassist.ai.presentation.components.FlowRow
import com.medassist.ai.presentation.components.MedAssistTopBar
import com.medassist.ai.presentation.components.MedCard
import com.medassist.ai.presentation.components.AmbientBackground
import com.medassist.ai.presentation.theme.*

@Composable
fun DietSuggestionScreen(
    onNavigateBack: () -> Unit,
    viewModel: DietSuggestionViewModel = hiltViewModel()
) {
    val isDark = isSystemInDarkTheme()
    val scrollState = rememberScrollState()
    val uiState by viewModel.uiState.collectAsState()

    AmbientBackground {
        Scaffold(
            topBar = {
                MedAssistTopBar(
                    title = "Diet Suggestions",
                    onBackClick = onNavigateBack
                )
            },
            containerColor = Color.Transparent
        ) { paddingValues ->
            if (uiState.isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues),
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
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    // Header Alert Info card
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = if (isDark) MedSecondaryContainerDark else MedSecondaryContainer
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "Tailored Medical Nutrition",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (isDark) MedOnSecondaryContainerDark else MedOnSecondaryContainer
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (uiState.advice.isNotEmpty()) uiState.advice else "Suggestions are dynamically adjusted based on active conditions: Diabetes, Hypertension, Milk Allergies.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (isDark) MedOnSecondaryContainerDark else MedOnSecondaryContainer
                            )
                        }
                    }

                    // Recommended (Eat)
                    MedCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .background(UrgencyLow, RoundedCornerShape(100.dp))
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Recommended Foods to Include",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (isDark) MedOnSurfaceDark else MedOnSurface
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (uiState.recommendedFoods.isEmpty()) {
                                SuggestionChip(
                                    onClick = {},
                                    label = { Text("No recommendations found") },
                                    colors = SuggestionChipDefaults.suggestionChipColors(
                                        containerColor = if (isDark) MedSurfaceVariantDark else MedSurfaceVariant,
                                        labelColor = if (isDark) MedOnSurfaceVariantDark else MedOnSurfaceVariant
                                    ),
                                    border = null,
                                    shape = RoundedCornerShape(100.dp)
                                )
                            } else {
                                uiState.recommendedFoods.forEach { food ->
                                    SuggestionChip(
                                        onClick = {},
                                        label = { Text(food) },
                                        colors = SuggestionChipDefaults.suggestionChipColors(
                                            containerColor = if (isDark) UrgencyLowContainerDark else UrgencyLowContainer,
                                            labelColor = if (isDark) UrgencyLowDark else UrgencyLowOn
                                        ),
                                        border = null,
                                        shape = RoundedCornerShape(100.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Avoid (Limit)
                    MedCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .background(UrgencyEmergency, RoundedCornerShape(100.dp))
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Foods to Strongly Limit / Avoid",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (isDark) MedOnSurfaceDark else MedOnSurface
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (uiState.avoidFoods.isEmpty()) {
                                SuggestionChip(
                                    onClick = {},
                                    label = { Text("No restricted foods") },
                                    colors = SuggestionChipDefaults.suggestionChipColors(
                                        containerColor = if (isDark) MedSurfaceVariantDark else MedSurfaceVariant,
                                        labelColor = if (isDark) MedOnSurfaceVariantDark else MedOnSurfaceVariant
                                    ),
                                    border = null,
                                    shape = RoundedCornerShape(100.dp)
                                )
                            } else {
                                uiState.avoidFoods.forEach { food ->
                                    SuggestionChip(
                                        onClick = {},
                                        label = { Text(food) },
                                        colors = SuggestionChipDefaults.suggestionChipColors(
                                            containerColor = if (isDark) UrgencyEmergencyContainerDark else UrgencyEmergencyContainer,
                                            labelColor = if (isDark) UrgencyEmergencyDark else UrgencyEmergencyOn
                                        ),
                                        border = null,
                                        shape = RoundedCornerShape(100.dp)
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
