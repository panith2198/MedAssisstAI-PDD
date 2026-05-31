package com.medassist.ai.presentation.labreport

import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.draganddrop.dragAndDropTarget
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draganddrop.DragAndDropEvent
import androidx.compose.ui.draganddrop.DragAndDropTarget
import androidx.compose.ui.draganddrop.toAndroidDragEvent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.medassist.ai.R
import com.medassist.ai.presentation.components.MedAssistTopBar
import com.medassist.ai.presentation.components.MedCard
import com.medassist.ai.presentation.components.MedIcons
import com.medassist.ai.presentation.components.MedPrimaryButton
import com.medassist.ai.presentation.components.MedTextField
import com.medassist.ai.presentation.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@OptIn(ExperimentalComposeUiApi::class, ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun LabReportUploadScreen(
    viewModel: LabReportViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToResult: (String) -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val isDark = isSystemInDarkTheme()
    val context = LocalContext.current
    val scrollState = rememberScrollState()
    val scope = rememberCoroutineScope()

    var notesText by remember { mutableStateOf("") }
    var selectedFileName by remember { mutableStateOf<String?>(null) }
    var selectedFileBytes by remember { mutableStateOf<ByteArray?>(null) }
    var selectedFileSize by remember { mutableLongStateOf(0L) }

    var isDragging by remember { mutableStateOf(false) }
    var validationErrorMsg by remember { mutableStateOf<String?>(null) }

    var showDatePicker by remember { mutableStateOf(false) }
    var selectedDateStr by remember { mutableStateOf<String?>(null) }
    var selectedDateMillis by remember { mutableStateOf<Long?>(null) }

    // Progress States
    var currentProgress by remember { mutableFloatStateOf(0f) }
    var statusText by remember { mutableStateOf("") }
    var isAnalysisComplete by remember { mutableStateOf(false) }

    // Analysis Statistics States
    var cameraTempUri by remember { mutableStateOf<Uri?>(null) }
    var showCompletionDialog by remember { mutableStateOf(false) }
    var analysisStartTime by remember { mutableStateOf<Long?>(null) }
    var analysisDurationSeconds by remember { mutableFloatStateOf(0f) }
    var completionTimeStr by remember { mutableStateOf("") }
    var completedReportId by remember { mutableStateOf<String?>(null) }

    // Notification Permission check
    var hasNotificationPermission by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                androidx.core.content.ContextCompat.checkSelfPermission(
                    context,
                    android.Manifest.permission.POST_NOTIFICATIONS
                ) == android.content.pm.PackageManager.PERMISSION_GRANTED
            } else {
                true
            }
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        hasNotificationPermission = isGranted
    }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotificationPermission) {
            permissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    // Reset helpers
    fun clearSelection() {
        selectedFileName = null
        selectedFileBytes = null
        selectedFileSize = 0L
        isAnalysisComplete = false
        currentProgress = 0f
        statusText = ""
    }

    // File selection callback handler
    val handleSelectedUri: (Uri) -> Unit = { uri ->
        validateFileAndGetInfo(
            context = context,
            uri = uri,
            onSuccess = { name, bytes, size ->
                selectedFileName = name
                selectedFileBytes = bytes
                selectedFileSize = size
            },
            onError = { error ->
                validationErrorMsg = error
            }
        )
    }

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        uri?.let { handleSelectedUri(it) }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        if (success) {
            cameraTempUri?.let { uri ->
                try {
                    context.contentResolver.openInputStream(uri)?.use { stream ->
                        val bytes = stream.readBytes()
                        selectedFileName = "camera_capture.jpg"
                        selectedFileBytes = bytes
                        selectedFileSize = bytes.size.toLong()
                    }
                } catch (e: Exception) {
                    validationErrorMsg = "Failed to load camera image: ${e.localizedMessage}"
                }
            }
        }
    }

    fun launchCameraIntent() {
        try {
            val tempFile = File(context.getExternalFilesDir("lab_reports"), "temp_camera_capture_${System.currentTimeMillis()}.jpg")
            val uri = FileProvider.getUriForFile(
                context,
                "com.medassist.ai.fileprovider",
                tempFile
            )
            cameraTempUri = uri
            cameraLauncher.launch(uri)
        } catch (e: Exception) {
            validationErrorMsg = "Failed to initialize camera: ${e.localizedMessage}"
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            launchCameraIntent()
        } else {
            validationErrorMsg = "Camera permission is required to take photos of lab reports."
        }
    }

    // Drag-and-drop target integration
    val dragAndDropTarget = remember {
        object : DragAndDropTarget {
            override fun onDrop(event: DragAndDropEvent): Boolean {
                isDragging = false
                val dragEvent = event.toAndroidDragEvent()
                val clipData = dragEvent.clipData
                if (clipData != null && clipData.itemCount > 0) {
                    val uri = clipData.getItemAt(0).uri
                    if (uri != null) {
                        handleSelectedUri(uri)
                        return true
                    }
                }
                return false
            }

            override fun onEntered(event: DragAndDropEvent) {
                isDragging = true
            }

            override fun onExited(event: DragAndDropEvent) {
                isDragging = false
            }
        }
    }

    // Animate colors for Drag Hover State
    val animBorderColor by animateColorAsState(
        targetValue = if (isDragging) {
            if (isDark) MedPrimaryDark else MedPrimary
        } else {
            if (isDark) MedOutlineDark else MedOutline
        },
        animationSpec = tween(150),
        label = "BorderColor"
    )

    val animBgColor by animateColorAsState(
        targetValue = if (isDragging) {
            if (isDark) MedPrimaryContainerDark else MedPrimaryContainer.copy(alpha = 0.4f)
        } else {
            if (isDark) MedSurfaceDark else MedSurface
        },
        animationSpec = tween(150),
        label = "BgColor"
    )

    // Animated Done checkmark scaling
    val scaleCheck by animateFloatAsState(
        targetValue = if (isAnalysisComplete) 1f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "CheckScale"
    )

    // Process State updates
    LaunchedEffect(uiState.isUploading) {
        if (uiState.isUploading) {
            currentProgress = 0f
            isAnalysisComplete = false
            statusText = "Uploading (0%)..."
            while (currentProgress < 0.9f) {
                delay(100)
                currentProgress += 0.05f
                val percent = (currentProgress * 100).toInt()
                statusText = "Uploading ($percent%)..."
            }
        }
    }

    LaunchedEffect(uiState.isPolling) {
        if (uiState.isPolling) {
            currentProgress = 0.9f
            var stage = 0
            while (uiState.isPolling) {
                statusText = if (stage == 0) {
                    "Extracting text..."
                } else {
                    "Analyzing with AI..."
                }
                delay(2000)
                stage = 1 - stage
                if (currentProgress < 0.98f) {
                    currentProgress += 0.01f
                }
            }
        }
    }

    Scaffold(
        topBar = {
            MedAssistTopBar(
                title = "Lab Biomarker Analyzer",
                onBackClick = onNavigateBack
            )
        },
        containerColor = if (isDark) MedBackgroundDark else MedBackground
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                // Header details
                MedCard {
                    Text(
                        text = "Biomarker Analyzer",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (isDark) MedOnSurfaceDark else MedOnSurface
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Upload a PDF or image of your laboratory test. Our AI will identify anomalies and plot trends relative to standard reference ranges.",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isDark) MedOnSurfaceVariantDark else MedOnSurfaceVariant
                    )
                }

                // File Upload Dropzone or FilePreviewCard
                if (selectedFileName == null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(animBgColor)
                            .dragAndDropTarget(
                                shouldStartDragAndDrop = { true },
                                target = dragAndDropTarget
                            )
                            .clickable { filePickerLauncher.launch(arrayOf("application/pdf", "image/*")) }
                            .padding(2.dp)
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val dashLength = 4.dp.toPx()
                            val gapLength = 8.dp.toPx()
                            val stroke = if (isDragging) {
                                Stroke(width = 2.dp.toPx())
                            } else {
                                Stroke(
                                    width = 2.dp.toPx(),
                                    pathEffect = PathEffect.dashPathEffect(
                                        floatArrayOf(dashLength, gapLength),
                                        0f
                                    )
                                )
                            }
                            drawRoundRect(
                                color = animBorderColor,
                                cornerRadius = CornerRadius(16.dp.toPx(), 16.dp.toPx()),
                                style = stroke
                            )
                        }

                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CloudUpload,
                                contentDescription = null,
                                tint = if (isDragging) {
                                    if (isDark) MedPrimaryDark else MedPrimary
                                } else {
                                    if (isDark) MedOnSurfaceVariantDark else MedOutline
                                },
                                modifier = Modifier.size(48.dp)
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "Upload Lab Report",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (isDark) MedOnSurfaceDark else MedOnSurface
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "PDF, JPG, or PNG · Max 10MB",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isDark) MedOnSurfaceVariantDark else MedOnSurfaceVariant
                            )
                        }
                    }

                    // OR Divider
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        HorizontalDivider(
                            modifier = Modifier.weight(1f),
                            color = if (isDark) MedOutlineDark else MedOutlineVariant
                        )
                        Text(
                            text = "OR",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                            color = if (isDark) MedOnSurfaceVariantDark else MedOnSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                        HorizontalDivider(
                            modifier = Modifier.weight(1f),
                            color = if (isDark) MedOutlineDark else MedOutlineVariant
                        )
                    }

                    // Camera Outlined Button
                    OutlinedButton(
                        onClick = {
                            val permissionCheck = androidx.core.content.ContextCompat.checkSelfPermission(
                                context,
                                android.Manifest.permission.CAMERA
                            )
                            if (permissionCheck == android.content.pm.PackageManager.PERMISSION_GRANTED) {
                                launchCameraIntent()
                            } else {
                                cameraPermissionLauncher.launch(android.Manifest.permission.CAMERA)
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MedPrimary
                        ),
                        border = BorderStroke(1.dp, MedPrimary)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CameraAlt,
                            contentDescription = null,
                            tint = if (isDark) MedPrimaryDark else MedPrimary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Take Photo")
                    }
                } else {
                    FilePreviewCard(
                        fileName = selectedFileName!!,
                        fileSize = selectedFileSize,
                        onRemove = { clearSelection() },
                        isDark = isDark
                    )
                }

                // Date Picker row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Test Date",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = if (isDark) MedOnBackgroundDark else MedOnBackground
                    )
                    FilterChip(
                        selected = selectedDateStr != null,
                        onClick = { showDatePicker = true },
                        label = {
                            Text(text = selectedDateStr ?: "Select Date")
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.CalendarMonth,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    )
                }

                // Notes Field (limited to 2 lines for compactness)
                MedTextField(
                    value = notesText,
                    onValueChange = { notesText = it },
                    label = "Additional Notes (e.g. Fasting state)",
                    singleLine = false,
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.weight(1f))

                // Processing/Progress Section
                if (uiState.isUploading || uiState.isPolling || isAnalysisComplete) {
                    val progressBarColor = when {
                        isAnalysisComplete -> if (isDark) BioNormal else BioNormal
                        uiState.isPolling -> if (isDark) MedPrimaryDark else MedPrimary
                        else -> if (isDark) MedSecondaryDark else MedSecondary
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateContentSize()
                            .padding(vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            if (isAnalysisComplete) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = "Success",
                                    tint = if (isDark) BioNormal else BioNormal,
                                    modifier = Modifier
                                        .scale(scaleCheck)
                                        .size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                            }
                            Text(
                                text = statusText,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (isAnalysisComplete) {
                                    if (isDark) BioNormal else BioNormal
                                } else {
                                    if (isDark) MedOnBackgroundDark else MedOnBackground
                                }
                            )
                        }

                        LinearProgressIndicator(
                            progress = { currentProgress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp)),
                            color = progressBarColor,
                            trackColor = if (isDark) MedOutlineDark else MedOutlineVariant
                        )
                    }
                }

                // Error Section
                if (uiState.status == LabReportStatus.FAILED || uiState.error != null) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isDark) UrgencyEmergencyContainerDark else UrgencyEmergencyContainer
                        ),
                        border = BorderStroke(1.dp, if (isDark) UrgencyEmergencyDark else UrgencyEmergency)
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Info,
                                contentDescription = "Error",
                                tint = if (isDark) UrgencyEmergencyDark else UrgencyEmergency,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = uiState.error ?: "Analysis failed. Please try again.",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = if (isDark) UrgencyEmergencyDark else UrgencyEmergencyOn,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // Analyze button
                val buttonText = when {
                    isAnalysisComplete -> "Analysis Complete"
                    uiState.isUploading -> "Uploading..."
                    uiState.isPolling -> "Analyzing with AI..."
                    uiState.status == LabReportStatus.FAILED -> "Retry Analysis"
                    else -> "Analyze Report"
                }

                val completedColors = ButtonDefaults.buttonColors(
                    containerColor = BioNormal,
                    contentColor = Color.White,
                    disabledContainerColor = BioNormal,
                    disabledContentColor = Color.White
                )

                val buttonColors = when {
                    isAnalysisComplete -> completedColors
                    else -> null
                }

                val buttonEnabled = (selectedFileBytes != null && 
                                    !uiState.isUploading && 
                                    !uiState.isPolling) || 
                                    isAnalysisComplete

                MedPrimaryButton(
                    text = buttonText,
                    onClick = {
                        if (isAnalysisComplete) {
                            showCompletionDialog = true
                            return@MedPrimaryButton
                        }
                        if (uiState.status == LabReportStatus.FAILED) {
                            viewModel.clearError()
                        }
                        
                        val bytes = selectedFileBytes
                        val name = selectedFileName
                        if (bytes != null && name != null) {
                            analysisStartTime = System.currentTimeMillis()
                            viewModel.uploadLabReport(
                                fileBytes = bytes,
                                fileName = name,
                                reportDate = selectedDateStr,
                                notes = notesText
                            ) { reportId ->
                                scope.launch {
                                    completedReportId = reportId
                                    val endTime = System.currentTimeMillis()
                                    val durationMs = endTime - (analysisStartTime ?: endTime)
                                    analysisDurationSeconds = durationMs / 1000f
                                    
                                    val timeFormat = SimpleDateFormat("hh:mm a", Locale.getDefault())
                                    completionTimeStr = timeFormat.format(Date(endTime))
                                    
                                    isAnalysisComplete = true
                                    currentProgress = 1.0f
                                    statusText = "Complete!"
                                    
                                    // Trigger Push Notification
                                    com.medassist.ai.presentation.util.NotificationHelper.showAnalysisCompleteNotification(
                                        context = context,
                                        fileName = name,
                                        completionTime = completionTimeStr,
                                        duration = String.format(Locale.ROOT, "%.1f seconds", analysisDurationSeconds)
                                    )
                                    
                                    showCompletionDialog = true
                                }
                            }
                        }
                    },
                    enabled = buttonEnabled,
                    isLoading = uiState.isUploading || uiState.isPolling,
                    leadingIcon = if (isAnalysisComplete) Icons.Rounded.CheckCircle else MedIcons.Analyze,
                    colors = buttonColors,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }

    // Completion Stats Dialog
    if (showCompletionDialog) {
        AlertDialog(
            onDismissRequest = { showCompletionDialog = false },
            title = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
                    val pulseScale by infiniteTransition.animateFloat(
                        initialValue = 1f,
                        targetValue = 1.15f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(1000, easing = FastOutSlowInEasing),
                            repeatMode = RepeatMode.Reverse
                        ),
                        label = "pulseScale"
                    )
                    
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .scale(pulseScale)
                            .background(
                                color = BioNormal.copy(alpha = 0.2f),
                                shape = androidx.compose.foundation.shape.CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = "Success",
                            tint = BioNormal,
                            modifier = Modifier.size(40.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "Analysis Complete",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (isDark) MedOnBackgroundDark else MedOnBackground
                    )
                }
            },
            text = {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isDark) MedSurfaceVariantDark else MedSurfaceVariant
                    ),
                    border = BorderStroke(1.dp, if (isDark) MedOutlineDark else MedOutlineVariant)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "File Name",
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (isDark) MedOnSurfaceVariantDark else MedOnSurfaceVariant
                            )
                            Text(
                                text = selectedFileName ?: "Unknown",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (isDark) MedOnSurfaceDark else MedOnSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false).padding(start = 16.dp)
                            )
                        }
                        
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Completion Time",
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (isDark) MedOnSurfaceVariantDark else MedOnSurfaceVariant
                            )
                            Text(
                                text = completionTimeStr,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (isDark) MedOnSurfaceDark else MedOnSurface
                            )
                        }

                        var progressTime by remember { mutableFloatStateOf(0f) }
                        LaunchedEffect(Unit) {
                            animate(
                                initialValue = 0f,
                                targetValue = analysisDurationSeconds,
                                animationSpec = tween(1500, easing = LinearOutSlowInEasing)
                            ) { value, _ ->
                                progressTime = value
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Analysis Time",
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (isDark) MedOnSurfaceVariantDark else MedOnSurfaceVariant
                            )
                            Text(
                                text = String.format(Locale.ROOT, "%.1f s", progressTime),
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (isDark) MedSecondaryDark else MedSecondary
                            )
                        }
                    }
                }
            },
            confirmButton = {
                MedPrimaryButton(
                    text = "View Full Report",
                    onClick = {
                        showCompletionDialog = false
                        completedReportId?.let { onNavigateToResult(it) }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            dismissButton = {
                TextButton(
                    onClick = { showCompletionDialog = false },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Close", color = if (isDark) MedOnSurfaceVariantDark else MedOnSurfaceVariant)
                }
            },
            containerColor = if (isDark) MedSurfaceDark else MedSurface
        )
    }

    // Validation error alert dialog
    if (validationErrorMsg != null) {
        AlertDialog(
            onDismissRequest = { validationErrorMsg = null },
            title = {
                Text(
                    text = "Unsupported File",
                    fontWeight = FontWeight.Bold
                )
            },
            text = { Text(validationErrorMsg!!) },
            confirmButton = {
                TextButton(onClick = { validationErrorMsg = null }) {
                    Text("Dismiss")
                }
            }
        )
    }

    // Date Picker Dialog
    if (showDatePicker) {
        ReportDatePickerDialog(
            initialSelectedDateMillis = selectedDateMillis,
            onDateSelected = { millis ->
                selectedDateMillis = millis
                selectedDateStr = formatDate(millis)
            },
            onDismiss = { showDatePicker = false }
        )
    }
}

@Composable
fun FilePreviewCard(
    fileName: String,
    fileSize: Long,
    onRemove: () -> Unit,
    isDark: Boolean
) {
    val isPdf = fileName.endsWith(".pdf", ignoreCase = true)
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isDark) MedSurfaceVariantDark else MedSurfaceVariant
        ),
        border = BorderStroke(
            1.dp,
            if (isDark) MedOutlineDark else MedOutlineVariant
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (isPdf) Icons.Rounded.PictureAsPdf else Icons.Rounded.Image,
                contentDescription = null,
                tint = if (isPdf) Color(0xFFEF4444) else Color(0xFF3B82F6),
                modifier = Modifier.size(36.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = fileName,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                    color = if (isDark) MedOnSurfaceDark else MedOnSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = formatFileSize(fileSize),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isDark) MedOnSurfaceVariantDark else MedOnSurfaceVariant
                )
            }
            IconButton(onClick = onRemove) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Remove file",
                    tint = if (isDark) MedOnSurfaceVariantDark else MedOnSurfaceVariant
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportDatePickerDialog(
    initialSelectedDateMillis: Long?,
    onDateSelected: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    val datePickerState = rememberDatePickerState(
        initialSelectedDateMillis = initialSelectedDateMillis
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    datePickerState.selectedDateMillis?.let { onDateSelected(it) }
                    onDismiss()
                }
            ) {
                Text("OK")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    ) {
        DatePicker(state = datePickerState)
    }
}

// Utility file validation and metadata parsing
private fun validateFileAndGetInfo(
    context: Context,
    uri: Uri,
    onSuccess: (String, ByteArray, Long) -> Unit,
    onError: (String) -> Unit
) {
    try {
        val resolver = context.contentResolver
        val name = getFileName(context, uri) ?: "lab_report.pdf"
        val size = getFileSize(context, uri)
        val mimeType = resolver.getType(uri)

        val isValidMime = mimeType != null && (
            mimeType.startsWith("image/") ||
            mimeType == "application/pdf"
        )
        val ext = name.substringAfterLast('.', "").lowercase(Locale.ROOT)
        val isValidExt = ext in listOf("pdf", "jpg", "jpeg", "png")

        if (!isValidMime && !isValidExt) {
            onError("Unsupported file format. Please upload a PDF, JPG, or PNG report.")
            return
        }

        if (size > 10 * 1024 * 1024) {
            onError("File size exceeds the 10MB limit (Current: ${formatFileSize(size)}).")
            return
        }

        resolver.openInputStream(uri)?.use { stream ->
            val bytes = stream.readBytes()
            onSuccess(name, bytes, size)
        } ?: onError("Failed to read the file contents.")
    } catch (e: Exception) {
        onError("Error reading file: ${e.localizedMessage ?: "Unknown error"}")
    }
}

private fun getFileSize(context: Context, uri: Uri): Long {
    var size: Long = 0
    if (uri.scheme == "content") {
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (sizeIndex != -1) {
                    size = cursor.getLong(sizeIndex)
                }
            }
        }
    }
    return size
}

private fun getFileName(context: Context, uri: Uri): String? {
    var result: String? = null
    if (uri.scheme == "content") {
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (index != -1) {
                    result = cursor.getString(index)
                }
            }
        }
    }
    if (result == null) {
        result = uri.path
        val cut = result?.lastIndexOf('/') ?: -1
        if (cut != -1) {
            result = result?.substring(cut + 1)
        }
    }
    return result
}

private fun formatFileSize(size: Long): String {
    if (size <= 0) return "0 B"
    val units = arrayOf("B", "KB", "MB", "GB")
    val digitGroups = (Math.log10(size.toDouble()) / Math.log10(1024.0)).toInt()
    return String.format(Locale.ROOT, "%.1f %s", size / Math.pow(1024.0, digitGroups.toDouble()), units[digitGroups])
}

private fun formatDate(millis: Long): String {
    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT)
    sdf.timeZone = TimeZone.getTimeZone("UTC")
    return sdf.format(Date(millis))
}
