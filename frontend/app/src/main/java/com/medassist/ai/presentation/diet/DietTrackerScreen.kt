package com.medassist.ai.presentation.diet

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.medassist.ai.presentation.components.MedAssistTopBar
import com.medassist.ai.presentation.components.MedCard
import com.medassist.ai.presentation.components.AmbientBackground
import com.medassist.ai.presentation.theme.*

@Composable
fun DietTrackerScreen(
    onNavigateBack: () -> Unit,
    viewModel: DietTrackerViewModel = hiltViewModel()
) {
    val isDark = isSystemInDarkTheme()
    val scrollState = rememberScrollState()
    val uiState by viewModel.uiState.collectAsState()

    var showAddMealDialog by remember { mutableStateOf(false) }

    val calorieProgress = uiState.totalCalories.toFloat() / 2000f
    val animatedCalorieProgress by animateFloatAsState(
        targetValue = calorieProgress.coerceAtMost(1f),
        animationSpec = tween(durationMillis = 800),
        label = "calorieProgress"
    )

    AmbientBackground {
        Scaffold(
            topBar = {
                MedAssistTopBar(
                    title = "Diet & Hydration Tracker",
                    onBackClick = onNavigateBack
                )
            },
            floatingActionButton = {
                FloatingActionButton(
                    onClick = { showAddMealDialog = true },
                    containerColor = MedPrimary,
                    contentColor = Color.White
                ) {
                    Icon(imageVector = Icons.Rounded.Add, contentDescription = "Log Meal")
                }
            },
            containerColor = Color.Transparent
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
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    // Calorie Target Card
                    MedCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Calorie Target",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (isDark) MedOnSurfaceDark else MedOnSurface
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "${uiState.totalCalories} / 2000 kcal",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (isDark) MedOnSurfaceVariantDark else MedOnSurfaceVariant
                                )
                            }

                            Box(contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(
                                    progress = { animatedCalorieProgress },
                                    modifier = Modifier.size(60.dp),
                                    color = MedSecondary,
                                    strokeWidth = 6.dp,
                                    trackColor = if (isDark) MedOutlineDark else MedOutlineVariant,
                                )
                                Text(
                                    text = "${(calorieProgress * 100).toInt()}%",
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (isDark) MedOnSurfaceDark else MedOnSurface
                                )
                            }
                        }
                    }

                    // Water Log Section
                    MedCard {
                        Text(
                            text = "Hydration Intake",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = if (isDark) MedOnSurfaceDark else MedOnSurface
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Current: ${uiState.totalWaterMl} ml / Target: 3000 ml",
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (isDark) MedOnSurfaceVariantDark else MedOnSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(16.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Button(
                                onClick = { viewModel.logWater(250) },
                                colors = ButtonDefaults.buttonColors(containerColor = MedPrimary),
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("+250ml")
                            }
                            Button(
                                onClick = { viewModel.logWater(500) },
                                colors = ButtonDefaults.buttonColors(containerColor = MedSecondary),
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("+500ml")
                            }
                        }
                    }

                    // Logged Meals
                    MedCard {
                        Text(
                            text = "Today's Logged Meals",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = if (isDark) MedOnSurfaceDark else MedOnSurface
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        val meals = uiState.dietLogs.filter { it.meal_type != "Water" }
                        if (meals.isEmpty()) {
                            Text(
                                text = "No meals logged yet today.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (isDark) MedOnSurfaceVariantDark else MedOnSurfaceVariant,
                                modifier = Modifier.padding(vertical = 12.dp)
                            )
                        } else {
                            meals.forEach { meal ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(
                                            color = if (isDark) MedSurfaceVariantDark else MedSurfaceVariant,
                                            shape = RoundedCornerShape(8.dp)
                                        )
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = meal.meal_type,
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                            color = if (isDark) MedOnSurfaceDark else MedOnSurface
                                        )
                                        Text(
                                            text = meal.food_name,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (isDark) MedOnSurfaceVariantDark else MedOnSurfaceVariant
                                        )
                                    }
                                    Text(
                                        text = "${meal.calories} kcal",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MedPrimary
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                            }
                        }
                    }
                }
            }
        }

        if (showAddMealDialog) {
            var mealType by remember { mutableStateOf("Breakfast") }
            var foodName by remember { mutableStateOf("") }
            var caloriesStr by remember { mutableStateOf("") }
            val mealTypes = listOf("Breakfast", "Lunch", "Dinner", "Snack")

            AlertDialog(
                onDismissRequest = { showAddMealDialog = false },
                title = {
                    Text(
                        text = "Log Meal",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (isDark) MedOnSurfaceDark else MedOnSurface
                    )
                },
                text = {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // Dropdown-like row of meal types
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            mealTypes.forEach { type ->
                                val selected = mealType == type
                                FilterChip(
                                    selected = selected,
                                    onClick = { mealType = type },
                                    label = { Text(type, fontSize = 11.sp) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MedPrimary,
                                        selectedLabelColor = Color.White,
                                        containerColor = if (isDark) MedSurfaceVariantDark else MedSurfaceVariant,
                                        labelColor = if (isDark) MedOnSurfaceDark else MedOnSurface
                                    )
                                )
                            }
                        }

                        OutlinedTextField(
                            value = foodName,
                            onValueChange = { foodName = it },
                            label = { Text("Food Description (e.g. Quinoa Salad)") },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = MedPrimary,
                                unfocusedBorderColor = if (isDark) MedOutlineDark else MedOutline,
                                errorBorderColor = UrgencyEmergency,
                                focusedContainerColor = if (isDark) MedSurfaceDark else MedSurface,
                                unfocusedContainerColor = if (isDark) MedSurfaceVariantDark else MedSurfaceVariant,
                                focusedLabelColor = MedPrimary,
                                unfocusedLabelColor = if (isDark) MedOnSurfaceVariantDark else MedOnSurfaceVariant,
                                focusedTextColor = if (isDark) MedOnSurfaceDark else MedOnSurface,
                                unfocusedTextColor = if (isDark) MedOnSurfaceDark else MedOnSurface
                            )
                        )

                        OutlinedTextField(
                            value = caloriesStr,
                            onValueChange = { caloriesStr = it },
                            label = { Text("Calories (kcal)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = MedPrimary,
                                unfocusedBorderColor = if (isDark) MedOutlineDark else MedOutline,
                                errorBorderColor = UrgencyEmergency,
                                focusedContainerColor = if (isDark) MedSurfaceDark else MedSurface,
                                unfocusedContainerColor = if (isDark) MedSurfaceVariantDark else MedSurfaceVariant,
                                focusedLabelColor = MedPrimary,
                                unfocusedLabelColor = if (isDark) MedOnSurfaceVariantDark else MedOnSurfaceVariant,
                                focusedTextColor = if (isDark) MedOnSurfaceDark else MedOnSurface,
                                unfocusedTextColor = if (isDark) MedOnSurfaceDark else MedOnSurface
                            )
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            val calories = caloriesStr.toIntOrNull() ?: 0
                            if (foodName.isNotEmpty()) {
                                viewModel.logMeal(mealType, foodName, calories)
                            }
                            showAddMealDialog = false
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MedPrimary)
                    ) {
                        Text("Add", color = Color.White)
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = { showAddMealDialog = false },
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
