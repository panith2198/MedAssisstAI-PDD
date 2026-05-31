package com.medassist.ai.presentation.analytics

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.medassist.ai.presentation.components.MedAssistTopBar
import com.medassist.ai.presentation.components.MedCard
import com.medassist.ai.presentation.components.AmbientBackground
import com.medassist.ai.presentation.theme.*
import kotlin.math.roundToInt

@Composable
fun AnalyticsScreen(
    onNavigateBack: () -> Unit,
    viewModel: AnalyticsViewModel = hiltViewModel()
) {
    val isDark = isSystemInDarkTheme()
    val scrollState = rememberScrollState()
    val uiState by viewModel.uiState.collectAsState()
    
    var activeTab by remember { mutableStateOf("Weight") } // "Weight", "Sugar", "BP"
    var showLogDialog by remember { mutableStateOf(false) }

    AmbientBackground {
        Scaffold(
            topBar = {
                MedAssistTopBar(
                    title = "Health Analytics",
                    onBackClick = onNavigateBack
                )
            },
            floatingActionButton = {
                FloatingActionButton(
                    onClick = { showLogDialog = true },
                    containerColor = MedPrimary,
                    contentColor = Color.White
                ) {
                    Icon(imageVector = Icons.Rounded.Add, contentDescription = "Log Metric")
                }
            },
            containerColor = Color.Transparent
        ) { paddingValues ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .verticalScroll(scrollState)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                // Tab Selection Chips
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("Weight", "Sugar", "BP").forEach { tab ->
                        val selected = activeTab == tab
                        FilterChip(
                            selected = selected,
                            onClick = { activeTab = tab },
                            label = { Text(tab, modifier = Modifier.fillMaxWidth(), textAlign = androidx.compose.ui.text.style.TextAlign.Center) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MedPrimary,
                                selectedLabelColor = Color.White,
                                containerColor = if (isDark) MedSurfaceVariantDark else MedSurfaceVariant,
                                labelColor = if (isDark) MedOnSurfaceDark else MedOnSurface
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Main Chart Card
                MedCard {
                    Text(
                        text = "$activeTab Historical Logs",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (isDark) MedOnSurfaceDark else MedOnSurface
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Hold & drag to explore specific dates dynamically",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isDark) MedOnSurfaceVariantDark else MedOnSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(230.dp)
                            .background(
                                color = if (isDark) MedBackgroundDark else MedBackground,
                                shape = RoundedCornerShape(8.dp)
                            )
                            .padding(16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        when (activeTab) {
                            "Weight" -> WeightBarChart(uiState.weightData, isDark)
                            "Sugar" -> SugarLineChart(uiState.sugarData, isDark)
                            "BP" -> BPDoubleLineChart(uiState.bpSysData, uiState.bpDiaData, isDark)
                        }
                    }
                }

                // Insights Card
                MedCard {
                    Text(
                        text = "AI Health Insights",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (isDark) MedOnSurfaceDark else MedOnSurface
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = when (activeTab) {
                            "Weight" -> uiState.aiInsightWeight
                            "Sugar" -> uiState.aiInsightSugar
                            else -> uiState.aiInsightBP
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (isDark) MedOnSurfaceVariantDark else MedOnSurfaceVariant
                    )
                }
            }
        }

        if (showLogDialog) {
            var valueStr by remember { mutableStateOf("") }
            var bpSystolicStr by remember { mutableStateOf("") }
            var bpDiastolicStr by remember { mutableStateOf("") }

            AlertDialog(
                onDismissRequest = { showLogDialog = false },
                title = {
                    Text(
                        text = "Log $activeTab",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (isDark) MedOnSurfaceDark else MedOnSurface
                    )
                },
                text = {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        if (activeTab == "BP") {
                            OutlinedTextField(
                                value = bpSystolicStr,
                                onValueChange = { bpSystolicStr = it },
                                label = { Text("Systolic (e.g. 120)") },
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
                            OutlinedTextField(
                                value = bpDiastolicStr,
                                onValueChange = { bpDiastolicStr = it },
                                label = { Text("Diastolic (e.g. 80)") },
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
                        } else {
                            OutlinedTextField(
                                value = valueStr,
                                onValueChange = { valueStr = it },
                                label = { Text("Value (${if (activeTab == "Weight") "kg" else "mg/dL"})") },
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
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            if (activeTab == "BP") {
                                val sys = bpSystolicStr.toFloatOrNull()
                                val dia = bpDiastolicStr.toFloatOrNull()
                                if (sys != null && dia != null) {
                                    viewModel.addMetric("BP_Systolic", sys)
                                    viewModel.addMetric("BP_Diastolic", dia)
                                }
                            } else {
                                val v = valueStr.toFloatOrNull()
                                if (v != null) {
                                    val metricName = if (activeTab == "Sugar") "Blood Sugar" else "Weight"
                                    viewModel.addMetric(metricName, v)
                                }
                            }
                            showLogDialog = false
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MedPrimary)
                    ) {
                        Text("Log", color = Color.White)
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = { showLogDialog = false },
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

@Composable
fun WeightBarChart(weightData: List<Float>, isDark: Boolean) {
    var selectedIndex by remember { mutableStateOf<Int?>(null) }
    var touchX by remember { mutableStateOf(0f) }

    Box(modifier = Modifier.fillMaxSize()) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(weightData.size) {
                    detectDragGestures(
                        onDragStart = { offset ->
                            touchX = offset.x
                            val barCount = weightData.size
                            val gap = 32f
                            val barWidth = (size.width - (gap * (barCount - 1))) / barCount
                            val index = (offset.x / (barWidth + gap)).toInt().coerceIn(0, barCount - 1)
                            selectedIndex = index
                        },
                        onDrag = { change, _ ->
                            touchX = change.position.x
                            val barCount = weightData.size
                            val gap = 32f
                            val barWidth = (size.width - (gap * (barCount - 1))) / barCount
                            val index = (change.position.x / (barWidth + gap)).toInt().coerceIn(0, barCount - 1)
                            selectedIndex = index
                        },
                        onDragEnd = { selectedIndex = null },
                        onDragCancel = { selectedIndex = null }
                    )
                }
        ) {
            val width = size.width
            val height = size.height
            val maxVal = (weightData.maxOrNull() ?: 80f) + 10f
            val barCount = weightData.size
            val gap = 32f
            val barWidth = (width - (gap * (barCount - 1))) / barCount

            for (i in 0 until barCount) {
                val progress = weightData[i] / maxVal
                val barHeight = height * progress * 0.8f
                val x = i * (barWidth + gap)
                val y = height - barHeight
                
                val isSelected = selectedIndex == i
                val brush = if (isSelected) {
                    Brush.verticalGradient(colors = listOf(MedPrimary, MedSecondary))
                } else {
                    Brush.verticalGradient(colors = listOf(MedPrimary.copy(alpha = 0.6f), MedSecondary.copy(alpha = 0.6f)))
                }

                drawRoundRect(
                    brush = brush,
                    topLeft = Offset(x, y),
                    size = Size(barWidth, barHeight),
                    cornerRadius = CornerRadius(8f, 8f)
                )

                if (isSelected) {
                    // Vertical Stock Guideline
                    drawLine(
                        color = MedPrimary,
                        start = Offset(x + barWidth / 2, 0f),
                        end = Offset(x + barWidth / 2, height),
                        strokeWidth = 2f,
                        pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
                    )
                }
            }
        }

        // Overlay Tooltip card
        if (selectedIndex != null && selectedIndex!! in weightData.indices) {
            val value = weightData[selectedIndex!!]
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = if (isDark) Color(0xFF1E293B) else Color.White
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 4.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .background(MedPrimary, CircleShape)
                    )
                    Text(
                        text = "Weight: ${value} kg",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                        color = if (isDark) Color.White else Color.Black
                    )
                }
            }
        }
    }
}

@Composable
fun SugarLineChart(sugarData: List<Float>, isDark: Boolean) {
    var selectedIndex by remember { mutableStateOf<Int?>(null) }
    var touchX by remember { mutableStateOf(0f) }

    Box(modifier = Modifier.fillMaxSize()) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(sugarData.size) {
                    detectDragGestures(
                        onDragStart = { offset ->
                            touchX = offset.x
                            val points = sugarData.size
                            val xGap = if (points > 1) size.width / (points - 1) else size.width
                            val index = (offset.x / xGap).roundToInt().coerceIn(0, points - 1)
                            selectedIndex = index
                        },
                        onDrag = { change, _ ->
                            touchX = change.position.x
                            val points = sugarData.size
                            val xGap = if (points > 1) size.width / (points - 1) else size.width
                            val index = (change.position.x / xGap).roundToInt().coerceIn(0, points - 1)
                            selectedIndex = index
                        },
                        onDragEnd = { selectedIndex = null },
                        onDragCancel = { selectedIndex = null }
                    )
                }
        ) {
            val width = size.width
            val height = size.height
            val maxVal = (sugarData.maxOrNull() ?: 120f) + 20f
            val points = sugarData.size
            val xGap = if (points > 1) width / (points - 1) else width
            val path = Path()

            for (i in 0 until points) {
                val progress = sugarData[i] / maxVal
                val x = i * xGap
                val y = height - (height * progress * 0.8f)
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }

            if (points > 0) {
                drawPath(
                    path = path,
                    color = MedSecondary,
                    style = Stroke(width = 8f)
                )
            }

            // Draw glowing circles at data points
            for (i in 0 until points) {
                val progress = sugarData[i] / maxVal
                val x = i * xGap
                val y = height - (height * progress * 0.8f)

                val isSelected = selectedIndex == i
                if (isSelected) {
                    // Vertical Stock Guideline
                    drawLine(
                        color = MedSecondary,
                        start = Offset(x, 0f),
                        end = Offset(x, height),
                        strokeWidth = 2f,
                        pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
                    )

                    // Draw outer glowing circle
                    drawCircle(
                        color = MedSecondary.copy(alpha = 0.3f),
                        radius = 16f,
                        center = Offset(x, y)
                    )
                    // Draw inner glowing circle
                    drawCircle(
                        color = MedSecondary,
                        radius = 8f,
                        center = Offset(x, y)
                    )
                } else {
                    drawCircle(
                        color = MedSecondary,
                        radius = 6f,
                        center = Offset(x, y)
                    )
                }
            }
        }

        // Overlay Tooltip card
        if (selectedIndex != null && selectedIndex!! in sugarData.indices) {
            val value = sugarData[selectedIndex!!]
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = if (isDark) Color(0xFF1E293B) else Color.White
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 4.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .background(MedSecondary, CircleShape)
                    )
                    Text(
                        text = "Sugar: ${value.toInt()} mg/dL",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                        color = if (isDark) Color.White else Color.Black
                    )
                }
            }
        }
    }
}

@Composable
fun BPDoubleLineChart(sysData: List<Float>, diaData: List<Float>, isDark: Boolean) {
    var selectedIndex by remember { mutableStateOf<Int?>(null) }
    var touchX by remember { mutableStateOf(0f) }

    Box(modifier = Modifier.fillMaxSize()) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(sysData.size) {
                    detectDragGestures(
                        onDragStart = { offset ->
                            touchX = offset.x
                            val points = sysData.size
                            val xGap = if (points > 1) size.width / (points - 1) else size.width
                            val index = (offset.x / xGap).roundToInt().coerceIn(0, points - 1)
                            selectedIndex = index
                        },
                        onDrag = { change, _ ->
                            touchX = change.position.x
                            val points = sysData.size
                            val xGap = if (points > 1) size.width / (points - 1) else size.width
                            val index = (change.position.x / xGap).roundToInt().coerceIn(0, points - 1)
                            selectedIndex = index
                        },
                        onDragEnd = { selectedIndex = null },
                        onDragCancel = { selectedIndex = null }
                    )
                }
        ) {
            val width = size.width
            val height = size.height
            val maxVal = (sysData.maxOrNull() ?: 140f) + 20f
            val points = sysData.size
            val xGap = if (points > 1) width / (points - 1) else width

            val sysPath = Path()
            val diaPath = Path()

            for (i in 0 until points) {
                val sysProgress = sysData[i] / maxVal
                val diaProgress = if (i < diaData.size) diaData[i] / maxVal else 0f

                val x = i * xGap
                val sysY = height - (height * sysProgress * 0.8f)
                val diaY = height - (height * diaProgress * 0.8f)

                if (i == 0) {
                    sysPath.moveTo(x, sysY)
                    diaPath.moveTo(x, diaY)
                } else {
                    sysPath.lineTo(x, sysY)
                    diaPath.lineTo(x, diaY)
                }
            }

            if (points > 0) {
                drawPath(path = sysPath, color = MedPrimary, style = Stroke(width = 6f))
                if (diaData.size >= points) {
                    drawPath(path = diaPath, color = UrgencyLow, style = Stroke(width = 6f))
                }
            }

            // Draw glowing circles at data points
            for (i in 0 until points) {
                val sysProgress = sysData[i] / maxVal
                val diaProgress = if (i < diaData.size) diaData[i] / maxVal else 0f
                val x = i * xGap
                val sysY = height - (height * sysProgress * 0.8f)
                val diaY = height - (height * diaProgress * 0.8f)

                val isSelected = selectedIndex == i
                if (isSelected) {
                    // Vertical Stock Guideline
                    drawLine(
                        color = MedPrimary,
                        start = Offset(x, 0f),
                        end = Offset(x, height),
                        strokeWidth = 2f,
                        pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
                    )

                    // Glowing circles for systolic
                    drawCircle(color = MedPrimary.copy(alpha = 0.3f), radius = 14f, center = Offset(x, sysY))
                    drawCircle(color = MedPrimary, radius = 6f, center = Offset(x, sysY))

                    // Glowing circles for diastolic
                    if (i < diaData.size) {
                        drawCircle(color = UrgencyLow.copy(alpha = 0.3f), radius = 14f, center = Offset(x, diaY))
                        drawCircle(color = UrgencyLow, radius = 6f, center = Offset(x, diaY))
                    }
                } else {
                    drawCircle(color = MedPrimary, radius = 5f, center = Offset(x, sysY))
                    if (i < diaData.size) {
                        drawCircle(color = UrgencyLow, radius = 5f, center = Offset(x, diaY))
                    }
                }
            }
        }

        // Overlay Tooltip card
        if (selectedIndex != null && selectedIndex!! in sysData.indices) {
            val sysVal = sysData[selectedIndex!!]
            val diaVal = if (selectedIndex!! < diaData.size) diaData[selectedIndex!!] else 0f
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = if (isDark) Color(0xFF1E293B) else Color.White
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 4.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .background(MedPrimary, CircleShape)
                    )
                    Text(
                        text = "BP: ${sysVal.toInt()}/${diaVal.toInt()} mmHg",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                        color = if (isDark) Color.White else Color.Black
                    )
                }
            }
        }
    }
}
