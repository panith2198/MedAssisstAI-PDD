package com.medassist.ai.presentation.labreport

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.ShareCompat
import com.medassist.ai.domain.model.Biomarker
import com.medassist.ai.domain.model.BioStatus
import com.medassist.ai.domain.model.LabReport
import com.medassist.ai.domain.model.isAbnormal
import com.medassist.ai.presentation.components.BiomarkerRow
import com.medassist.ai.presentation.components.ErrorState
import com.medassist.ai.presentation.components.MedCard
import com.medassist.ai.presentation.components.MedDisclaimer
import com.medassist.ai.presentation.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LabReportResultScreen(
    reportId: String,
    viewModel: LabReportViewModel,
    onNavigateBack: () -> Unit,
    onStartConsultation: (String) -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val isDark = isSystemInDarkTheme()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    LaunchedEffect(reportId) {
        viewModel.loadReportDetails(reportId)
    }

    // Cleanup polling on back navigation/dispose
    DisposableEffect(Unit) {
        onDispose {
            viewModel.cancelPolling()
        }
    }

    val report = uiState.aiAnalysis

    var showAbnormalOnly by remember { mutableStateOf(false) }
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            LargeTopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Lab Results",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            fontWeight = FontWeight.Bold
                        )
                        if (report != null) {
                            Text(
                                text = "${report.labName ?: "Unknown Provider"} · ${report.reportDate ?: "N/A"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isDark) MedOnSurfaceVariantDark else MedOnSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = {
                        viewModel.cancelPolling()
                        onNavigateBack()
                    }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = if (isDark) MedOnSurfaceDark else MedOnSurface
                        )
                    }
                },
                scrollBehavior = scrollBehavior,
                colors = TopAppBarDefaults.largeTopAppBarColors(
                    containerColor = if (isDark) MedBackgroundDark else MedBackground,
                    scrolledContainerColor = if (isDark) MedSurfaceDark else MedSurface
                )
            )
        },
        bottomBar = {
            if (report != null) {
                Surface(
                    color = if (isDark) MedSurfaceDark else MedSurface,
                    tonalElevation = 2.dp,
                    border = BorderStroke(
                        1.dp,
                        if (isDark) MedOutlineDark else MedOutlineVariant
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .windowInsetsPadding(WindowInsets.navigationBars)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        // Chat Outlined Button
                        OutlinedButton(
                            onClick = { onStartConsultation(report.reportId) },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = MedPrimary
                            ),
                            border = BorderStroke(1.dp, MedPrimary),
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ChatBubble,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Chat", fontSize = 12.sp, maxLines = 1)
                        }

                        // Download Outlined Button
                        OutlinedButton(
                            onClick = {
                                generateAndSavePdf(context, report)
                            },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = MedPrimary
                            ),
                            border = BorderStroke(1.dp, MedPrimary),
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Download,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Download", fontSize = 12.sp, maxLines = 1)
                        }

                        // Share Outlined Button
                        OutlinedButton(
                            onClick = {
                                val shareText = buildShareText(report)
                                val shareIntent = ShareCompat.IntentBuilder(context)
                                    .setType("text/plain")
                                    .setSubject("Lab Report Summary - ${report.fileName}")
                                    .setText(shareText)
                                    .intent
                                context.startActivity(Intent.createChooser(shareIntent, "Share Results"))
                            },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = MedPrimary
                            ),
                            border = BorderStroke(1.dp, MedPrimary),
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Share,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Share", fontSize = 12.sp, maxLines = 1)
                        }
                    }
                }
            }
        },
        containerColor = if (isDark) MedBackgroundDark else MedBackground
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            if (uiState.isLoadingDetails) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = MedPrimary)
                }
            } else if (uiState.error != null && report == null) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    ErrorState(
                        message = uiState.error ?: "Failed to load report",
                        onRetry = { viewModel.loadReportDetails(reportId) }
                    )
                }
            } else if (report != null) {
                val filteredBiomarkers = remember(report.biomarkers, showAbnormalOnly) {
                    if (showAbnormalOnly) {
                        report.biomarkers.filter { it.isAbnormal() }
                    } else {
                        report.biomarkers
                    }
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // 1) AI Summary Card (MedTertiaryContainer bg, sparkle icon, summary text expandable)
                    report.summary?.let { summary ->
                        item {
                            Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                                ExpandableSummaryCard(summary = summary, isDark = isDark)
                            }
                        }
                    }

                    // 2) 'Biomarkers' section with filter chips
                    item {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.FilterList,
                                    contentDescription = null,
                                    tint = if (isDark) MedOnBackgroundDark else MedOnBackground,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = "Biomarkers",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (isDark) MedOnBackgroundDark else MedOnBackground
                                )
                                Spacer(modifier = Modifier.weight(1f))
                                FilterChip(
                                    selected = !showAbnormalOnly,
                                    onClick = { showAbnormalOnly = false },
                                    label = { Text("All") }
                                )
                                FilterChip(
                                    selected = showAbnormalOnly,
                                    onClick = { showAbnormalOnly = true },
                                    label = { Text("Abnormal") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = if (isDark) MedPrimaryContainerDark else MedPrimaryContainer,
                                        selectedLabelColor = if (isDark) MedOnPrimaryContainerDark else MedOnPrimaryContainer
                                    )
                                )
                            }
                        }
                    }

                    // 3) LazyColumn of BiomarkerRow composables (with stagger animation)
                    if (filteredBiomarkers.isEmpty()) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 32.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "No biomarkers match the filter.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (isDark) MedOnSurfaceVariantDark else MedOnSurfaceVariant
                                )
                            }
                        }
                    } else {
                        itemsIndexed(filteredBiomarkers) { index, biomarker ->
                            val animAlpha = remember { Animatable(0f) }
                            val animOffsetY = remember { Animatable(16f) }
                            LaunchedEffect(Unit) {
                                val delayTime = (index * 40L).coerceAtMost(400L)
                                delay(delayTime)
                                launch {
                                    animAlpha.animateTo(1f, tween(300, easing = FastOutSlowInEasing))
                                }
                                launch {
                                    animOffsetY.animateTo(0f, tween(300, easing = FastOutSlowInEasing))
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .padding(horizontal = 16.dp)
                                    .graphicsLayer {
                                        alpha = animAlpha.value
                                        translationY = animOffsetY.value
                                    }
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isDark) MedSurfaceDark else MedSurface)
                                    .border(
                                        width = 1.dp,
                                        color = if (isDark) MedOutlineDark else MedOutlineVariant,
                                        shape = RoundedCornerShape(12.dp)
                                    )
                            ) {
                                BiomarkerRow(biomarker = biomarker)
                            }
                        }
                    }

                    // 4) 'Key Findings' section (only if anomalies exist) — MedCard with UrgencyEmergency left border
                    if (report.keyFindings.isNotEmpty()) {
                        item {
                            Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (isDark) UrgencyEmergencyContainerDark else UrgencyEmergencyContainer
                                    ),
                                    border = BorderStroke(
                                        1.dp,
                                        if (isDark) UrgencyEmergencyDark.copy(alpha = 0.3f) else UrgencyEmergency.copy(alpha = 0.3f)
                                    )
                                ) {
                                    Row(modifier = Modifier.height(IntrinsicSize.Min)) {
                                        Box(
                                            modifier = Modifier
                                                .width(4.dp)
                                                .fillMaxHeight()
                                                .background(if (isDark) UrgencyEmergencyDark else UrgencyEmergency)
                                        )
                                        Column(modifier = Modifier.padding(16.dp)) {
                                            Text(
                                                text = "Key Findings",
                                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                                color = if (isDark) UrgencyEmergencyDark else UrgencyEmergencyOn
                                            )
                                            Spacer(modifier = Modifier.height(8.dp))
                                            report.keyFindings.forEach { finding ->
                                                Row(
                                                    modifier = Modifier.padding(vertical = 4.dp),
                                                    verticalAlignment = Alignment.Top
                                                ) {
                                                    Text(
                                                        text = "• ",
                                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                                        color = if (isDark) UrgencyEmergencyDark else UrgencyEmergencyOn
                                                    )
                                                    Text(
                                                        text = finding,
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        color = if (isDark) MedOnSurfaceDark else MedOnSurface
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 5) 'Recommendations' card (numbered list with MedSecondary bullet circles)
                    if (report.recommendations.isNotEmpty()) {
                        item {
                            Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                                MedCard {
                                    Text(
                                        text = "Recommendations",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = if (isDark) MedOnSurfaceDark else MedOnSurface
                                    )
                                    Spacer(modifier = Modifier.height(12.dp))
                                    report.recommendations.forEachIndexed { idx, recommendation ->
                                        Row(
                                            modifier = Modifier.padding(vertical = 6.dp),
                                            verticalAlignment = Alignment.Top
                                        ) {
                                            // Numbered bullet circle with MedSecondary bg
                                            Box(
                                                modifier = Modifier
                                                    .size(20.dp)
                                                    .clip(RoundedCornerShape(100.dp))
                                                    .background(if (isDark) MedSecondaryDark else MedSecondary),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = (idx + 1).toString(),
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = Color.White
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Text(
                                                text = recommendation,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = if (isDark) MedOnSurfaceVariantDark else MedOnSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 6) MedDisclaimer
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                        ) {
                            HorizontalDivider(
                                color = if (isDark) MedOutlineDark else MedOutlineVariant,
                                modifier = Modifier.padding(bottom = 16.dp)
                            )
                            MedDisclaimer()
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ExpandableSummaryCard(
    summary: String,
    isDark: Boolean
) {
    var expanded by remember { mutableStateOf(false) }

    val rotationAngle by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(durationMillis = 200),
        label = "ChevronRotation"
    )

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessLow
                )
            )
            .clickable { expanded = !expanded },
        colors = CardDefaults.cardColors(
            containerColor = if (isDark) MedTertiaryContainerDark else MedTertiaryContainer
        ),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(
            width = 1.dp,
            color = if (isDark) MedTertiaryDark.copy(alpha = 0.3f) else MedTertiary.copy(alpha = 0.3f)
        )
    ) {
        Row(modifier = Modifier.height(IntrinsicSize.Min)) {
            // Accent left border
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .fillMaxHeight()
                    .background(if (isDark) MedTertiaryDark else MedTertiary)
            )
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = if (isDark) MedTertiaryDark else MedTertiary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "AI Summary Overview",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = if (isDark) MedTertiaryDark else MedOnTertiaryContainer
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = if (isDark) MedTertiaryContainerDark else Color.White.copy(alpha = 0.8f)
                    ) {
                        Text(
                            text = "POWERED BY RAG",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 8.sp
                            ),
                            color = if (isDark) MedTertiaryDark else MedTertiary,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = summary,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isDark) MedOnTertiaryContainerDark else MedOnTertiaryContainer,
                    maxLines = if (expanded) Int.MAX_VALUE else 3,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (expanded) "Tap to collapse" else "Tap to read more",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (isDark) MedTertiaryDark else MedTertiary
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = null,
                        tint = if (isDark) MedTertiaryDark else MedTertiary,
                        modifier = Modifier
                            .rotate(rotationAngle)
                            .size(16.dp)
                    )
                }
            }
        }
    }
}

// Format plain-text report for sharing
private fun buildShareText(report: LabReport): String {
    val biomarkersText = report.biomarkers.joinToString("\n") { b ->
        "• ${b.name}: ${b.value} ${b.unit} (${b.status.name})"
    }
    val findingsText = report.keyFindings.joinToString("\n") { "• $it" }
    val recommendationsText = report.recommendations.joinToString("\n") { "• $it" }

    return """
        MedAssist AI Lab Report Results Assessment
        File: ${report.fileName}
        Provider: ${report.labName ?: "Unknown Provider"}
        Date: ${report.reportDate ?: "N/A"}
        
        AI Summary Overview:
        ${report.summary ?: "No summary generated."}
        
        Biomarker Values:
        $biomarkersText
        
        Key Findings:
        $findingsText
        
        Recommendations:
        $recommendationsText
        
        Disclaimer:
        Always consult a qualified health professional for clinical diagnosis or treatment.
    """.trimIndent()
}

// Generate PDF using Android PdfDocument and save to Downloads/MedAssist
private fun generateAndSavePdf(context: Context, report: LabReport) {
    val pdfDocument = PdfDocument()
    val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
    val page = pdfDocument.startPage(pageInfo)
    val canvas = page.canvas

    val titlePaint = Paint().apply {
        color = android.graphics.Color.BLACK
        textSize = 18f
        isFakeBoldText = true
    }

    val headerPaint = Paint().apply {
        color = android.graphics.Color.DKGRAY
        textSize = 12f
        isFakeBoldText = true
    }

    val textPaint = Paint().apply {
        color = android.graphics.Color.BLACK
        textSize = 10f
    }

    val normalPaint = Paint().apply {
        color = android.graphics.Color.parseColor("#16A34A")
        textSize = 9f
        isFakeBoldText = true
    }

    val outOfRangePaint = Paint().apply {
        color = android.graphics.Color.parseColor("#EA580C")
        textSize = 9f
        isFakeBoldText = true
    }

    val criticalPaint = Paint().apply {
        color = android.graphics.Color.parseColor("#DC2626")
        textSize = 9f
        isFakeBoldText = true
    }

    var y = 40f

    // MedAssist Header banner
    canvas.drawText("MedAssist AI - Clinical Laboratory Assessment", 40f, y, titlePaint)
    y += 24f

    canvas.drawText("Patient: Anonymized Profile", 40f, y, textPaint)
    y += 14f
    canvas.drawText("Report Document: ${report.fileName}", 40f, y, textPaint)
    y += 14f
    canvas.drawText("Provider: ${report.labName ?: "N/A"}", 40f, y, textPaint)
    y += 14f
    canvas.drawText("Test Date: ${report.reportDate ?: "N/A"}", 40f, y, textPaint)
    y += 30f

    // AI Overview Summary
    canvas.drawText("AI Summary Overview (Powered by RAG)", 40f, y, headerPaint)
    y += 16f

    val summaryText = report.summary ?: "No clinical summary generated."
    val wrappedSummary = wrapText(summaryText, textPaint, 515f) // 595 - 40 - 40
    for (line in wrappedSummary) {
        if (y > 800) break
        canvas.drawText(line, 40f, y, textPaint)
        y += 14f
    }
    y += 20f

    // Biomarkers list table
    canvas.drawText("Biomarker Analysis", 40f, y, headerPaint)
    y += 16f

    // Column Headers
    canvas.drawText("Biomarker Name", 40f, y, headerPaint)
    canvas.drawText("Value", 220f, y, headerPaint)
    canvas.drawText("Reference Range", 340f, y, headerPaint)
    canvas.drawText("Status", 470f, y, headerPaint)
    y += 16f

    // Header divider line
    canvas.drawLine(40f, y - 8f, 555f, y - 8f, Paint().apply { strokeWidth = 1f; color = android.graphics.Color.LTGRAY })

    for (biomarker in report.biomarkers) {
        if (y > 800) {
            // A simple 1-page report is standard, but truncate if it overflows page boundaries
            break
        }

        canvas.drawText(biomarker.name, 40f, y, textPaint)

        val valStr = biomarker.value.toString()
        val unitStr = biomarker.unit
        canvas.drawText("$valStr $unitStr", 220f, y, textPaint)

        val lowVal = biomarker.referenceLow
        val highVal = biomarker.referenceHigh
        canvas.drawText("$lowVal - $highVal $unitStr", 340f, y, textPaint)

        val statusStr = biomarker.status.name
        val statusPaint = when (biomarker.status) {
            BioStatus.LOW, BioStatus.HIGH -> outOfRangePaint
            BioStatus.CRITICAL -> criticalPaint
            else -> normalPaint
        }
        canvas.drawText(statusStr, 470f, y, statusPaint)

        y += 16f
    }

    y += 20f
    
    // Key Findings & Recommendations
    if (report.keyFindings.isNotEmpty()) {
        if (y < 780) {
            canvas.drawText("Key Findings", 40f, y, headerPaint)
            y += 16f
            for (finding in report.keyFindings.take(3)) {
                if (y > 800) break
                canvas.drawText("• $finding", 40f, y, textPaint)
                y += 14f
            }
            y += 10f
        }
    }

    // Disclaimer
    if (y < 810) {
        canvas.drawLine(40f, y, 555f, y, Paint().apply { strokeWidth = 1f; color = android.graphics.Color.LTGRAY })
        y += 16f
        canvas.drawText("Disclaimer: MedAssist AI provides informational analytics only. Always consult a doctor for diagnosis.", 40f, y, Paint().apply { textSize = 8f; color = android.graphics.Color.GRAY })
    }

    pdfDocument.finishPage(page)

    // Save using MediaStore for Android 10+
    try {
        val resolver = context.contentResolver
        val dateStr = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.ROOT).format(Date())
        val displayName = "LabReport_$dateStr.pdf"

        val contentValues = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, displayName)
            put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf")
            put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/MedAssist")
        }

        val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, contentValues)
        if (uri != null) {
            resolver.openOutputStream(uri)?.use { outputStream ->
                pdfDocument.writeTo(outputStream)
            }
            Toast.makeText(context, "PDF saved to Downloads/MedAssist/", Toast.LENGTH_LONG).show()
        } else {
            Toast.makeText(context, "Failed to save PDF", Toast.LENGTH_LONG).show()
        }
    } catch (e: Exception) {
        Toast.makeText(context, "Error saving PDF: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
    } finally {
        pdfDocument.close()
    }
}

// Simple text wrapping helper for Canvas printing
private fun wrapText(text: String, paint: Paint, maxWidth: Float): List<String> {
    val words = text.split(" ")
    val lines = mutableListOf<String>()
    var currentLine = ""
    for (word in words) {
        val testLine = if (currentLine.isEmpty()) word else "$currentLine $word"
        val width = paint.measureText(testLine)
        if (width <= maxWidth) {
            currentLine = testLine
        } else {
            lines.add(currentLine)
            currentLine = word
        }
    }
    if (currentLine.isNotEmpty()) {
        lines.add(currentLine)
    }
    return lines
}
