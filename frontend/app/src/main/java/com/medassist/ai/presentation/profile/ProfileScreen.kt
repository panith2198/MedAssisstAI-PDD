package com.medassist.ai.presentation.profile

import android.app.Activity
import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import com.yalantis.ucrop.UCrop
import com.medassist.ai.presentation.components.MedAssistTopBar
import com.medassist.ai.presentation.components.MedCard
import com.medassist.ai.presentation.components.MedIcons
import com.medassist.ai.presentation.components.MedPrimaryButton
import com.medassist.ai.presentation.components.MedSecondaryButton
import com.medassist.ai.presentation.components.MedTextField
import com.medassist.ai.presentation.components.FlowRow
import com.medassist.ai.presentation.theme.*
import kotlinx.coroutines.delay
import java.io.File
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(
    viewModel: ProfileViewModel,
    onNavigateBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val isDark = isSystemInDarkTheme()
    val context = LocalContext.current
    val scrollState = rememberScrollState()

    val sharedPrefs = remember { context.getSharedPreferences("med_assist_profile", Context.MODE_PRIVATE) }
    
    // Save avatarUri to shared prefs whenever it's updated in VM state
    LaunchedEffect(uiState.avatarUri) {
        if (uiState.avatarUri.isNotEmpty()) {
            sharedPrefs.edit().putString("avatar_uri", uiState.avatarUri).apply()
        }
    }

    val avatarUriStr = uiState.avatarUri.ifEmpty {
        sharedPrefs.getString("avatar_uri", "") ?: ""
    }

    // Dynamic Height Slider state
    var heightSliderVal by remember { mutableStateOf(170f) }
    LaunchedEffect(uiState.height) {
        uiState.height.toFloatOrNull()?.let {
            if (it in 100f..250f) {
                heightSliderVal = it
            }
        }
    }

    // Date Picker state
    var showDatePicker by remember { mutableStateOf(false) }

    // Camera/Gallery options picker sheet
    var showPhotoOptionsSheet by remember { mutableStateOf(false) }
    var tempCameraFile by remember { mutableStateOf<File?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }

    // Collect UI Effects
    LaunchedEffect(viewModel.effects) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is ProfileEffect.ShowSnackbar -> {
                    snackbarHostState.showSnackbar(effect.message)
                }
                is ProfileEffect.ShowError -> {
                    snackbarHostState.showSnackbar(effect.message)
                }
            }
        }
    }

    // UCrop Launcher
    val uCropLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK && result.data != null) {
            val resultUri = UCrop.getOutput(result.data!!)
            if (resultUri != null) {
                viewModel.onEvent(ProfileEvent.PickAvatar(resultUri, context))
            }
        }
    }

    val launchCrop = { sourceUri: Uri ->
        val destinationUri = Uri.fromFile(File(context.cacheDir, "cropped_avatar_${System.currentTimeMillis()}.jpg"))
        val uCropIntent = UCrop.of(sourceUri, destinationUri)
            .withAspectRatio(1f, 1f)
            .withMaxResultSize(400, 400)
            .withOptions(UCrop.Options().apply {
                setCompressionQuality(90)
                setHideBottomControls(false)
                setFreeStyleCropEnabled(true)
                setToolbarColor(context.getColor(com.medassist.ai.R.color.med_primary))
                setStatusBarColor(context.getColor(com.medassist.ai.R.color.med_primary))
                setToolbarWidgetColor(context.getColor(android.R.color.white))
            })
            .getIntent(context)
        uCropLauncher.launch(uCropIntent)
    }

    // Gallery Picker launcher
    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            launchCrop(uri)
        }
    }

    // Camera Capture launcher
    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        if (success) {
            tempCameraFile?.let { file ->
                val cameraUri = FileProvider.getUriForFile(context, "com.medassist.ai.fileprovider", file)
                launchCrop(cameraUri)
            }
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            MedAssistTopBar(
                title = "Health Profile",
                onBackClick = onNavigateBack,
                actions = {
                    if (!uiState.editMode && uiState.user != null) {
                        IconButton(
                            onClick = { viewModel.onEvent(ProfileEvent.SetEditMode(true)) },
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (isDark) MedSurfaceVariantDark else MedSurfaceVariant)
                        ) {
                            Icon(
                                imageVector = MedIcons.Edit,
                                contentDescription = "Edit Profile",
                                tint = MedPrimary
                            )
                        }
                    }
                }
            )
        },
        bottomBar = {
            if (uiState.editMode) {
                Surface(
                    tonalElevation = 8.dp,
                    shadowElevation = 16.dp,
                    color = if (isDark) MedSurfaceDark else MedSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        MedSecondaryButton(
                            text = "Cancel",
                            onClick = { viewModel.onEvent(ProfileEvent.SetEditMode(false)) },
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                        )
                        MedPrimaryButton(
                            text = "Save Profile",
                            onClick = {
                                viewModel.onEvent(ProfileEvent.SaveProfile)
                            },
                            isLoading = uiState.isSaving,
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp),
                            leadingIcon = Icons.Rounded.Check
                        )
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
            if (uiState.isLoading && uiState.user == null) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = MedPrimary)
                }
            } else {
                val headerGradient = Brush.verticalGradient(
                    colors = if (isDark) {
                        listOf(MedPrimary.copy(alpha = 0.12f), Color.Transparent)
                    } else {
                        listOf(MedPrimary.copy(alpha = 0.06f), Color.Transparent)
                    }
                )

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(scrollState),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Profile Header & Avatar Block
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(headerGradient)
                            .padding(vertical = 24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val interactionSource = remember { MutableInteractionSource() }
                            val isPressed by interactionSource.collectIsPressedAsState()
                            val avatarScale by animateFloatAsState(
                                targetValue = if (isPressed) 0.95f else 1f,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                    stiffness = Spring.StiffnessLow
                                ),
                                label = "AvatarPressedScale"
                            )

                            Box(
                                modifier = Modifier
                                    .size(96.dp)
                                    .graphicsLayer {
                                        scaleX = avatarScale
                                        scaleY = avatarScale
                                    }
                                    .clickable(
                                        interactionSource = interactionSource,
                                        indication = null,
                                        enabled = uiState.editMode
                                    ) {
                                        showPhotoOptionsSheet = true
                                    }
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(88.dp)
                                        .clip(CircleShape)
                                        .background(if (isDark) MedSurfaceVariantDark else MedSurfaceVariant)
                                        .shadow(4.dp, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (avatarUriStr.isNotEmpty()) {
                                        AsyncImage(
                                            model = avatarUriStr,
                                            contentDescription = "Avatar Photo",
                                            modifier = Modifier.fillMaxSize(),
                                            contentScale = ContentScale.Crop
                                        )
                                    } else {
                                        val initials = (uiState.user?.fullName ?: "")
                                            .split(" ")
                                            .take(2)
                                            .mapNotNull { it.firstOrNull() }
                                            .joinToString("")
                                            .uppercase()

                                        Text(
                                            text = initials.ifEmpty { "U" },
                                            style = MaterialTheme.typography.headlineLarge.copy(
                                                fontWeight = FontWeight.Bold,
                                                color = MedPrimary
                                            )
                                        )
                                    }
                                }

                                if (uiState.editMode) {
                                    // Camera edit badge bottom-right
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(if (isDark) MedSurfaceDark else MedSurface)
                                            .align(Alignment.BottomEnd)
                                            .shadow(2.dp, CircleShape)
                                            .padding(2.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .clip(CircleShape)
                                                .background(MedPrimary),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.CameraAlt,
                                                contentDescription = "Change photo",
                                                modifier = Modifier.size(14.dp),
                                                tint = Color.White
                                            )
                                        }
                                    }
                                }
                            }

                            uiState.user?.let { user ->
                                Text(
                                    text = user.fullName,
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                    color = if (isDark) MedOnBackgroundDark else MedOnBackground
                                )
                                Text(
                                    text = user.email,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (isDark) MedOnSurfaceVariantDark else MedOnSurfaceVariant
                                )
                            }
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        if (!uiState.editMode) {
                            // ─── READ-ONLY DETAILS VIEW ─────────────────────────────────
                            val hp = uiState.healthProfile

                            MedCard {
                                Text(
                                    text = "Personal Details",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (isDark) MedOnSurfaceDark else MedOnSurface
                                )
                                Spacer(Modifier.height(8.dp))
                                ProfileRow(label = "Date of Birth", value = uiState.user?.dateOfBirth ?: "Not Set", isDark = isDark)
                                ProfileRow(
                                    label = "Gender",
                                    value = when (uiState.user?.gender) {
                                        "M" -> "Male"
                                        "F" -> "Female"
                                        "O" -> "Other"
                                        else -> "Not Set"
                                    },
                                    isDark = isDark
                                )
                                ProfileRow(label = "Phone Number", value = uiState.user?.phone ?: "Not Set", isDark = isDark)
                            }

                            MedCard {
                                Text(
                                    text = "Vitals & Metrics",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (isDark) MedOnSurfaceDark else MedOnSurface
                                )
                                Spacer(Modifier.height(8.dp))
                                ProfileRow(label = "Height", value = hp?.heightCm?.let { "${it.roundToInt()} cm" } ?: "Not Set", isDark = isDark)
                                ProfileRow(label = "Weight", value = hp?.weightKg?.let { "${it.roundToInt()} kg" } ?: "Not Set", isDark = isDark)
                                ProfileRow(label = "Blood Group", value = hp?.bloodGroup ?: "Not Set", isDark = isDark)
                                
                                if (uiState.bmi > 0f) {
                                    Spacer(Modifier.height(8.dp))
                                    HorizontalDivider(color = if (isDark) MedOutlineDark else MedOutlineVariant)
                                    Spacer(Modifier.height(8.dp))
                                    BmiBanner(bmi = uiState.bmi, isDark = isDark)
                                }
                            }

                            MedCard {
                                Text(
                                    text = "Clinical History",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (isDark) MedOnSurfaceDark else MedOnSurface
                                )
                                Spacer(Modifier.height(8.dp))
                                ClinicalRow(label = "Allergies", items = hp?.allergies ?: emptyList(), isDark = isDark)
                                ClinicalRow(label = "Chronic Conditions", items = hp?.chronicConditions ?: emptyList(), isDark = isDark)
                                ClinicalRow(label = "Active Medications", items = hp?.currentMedications ?: emptyList(), isDark = isDark)
                            }
                        } else {
                            // ─── EDIT MODE FORM ──────────────────────────────────────────
                            MedCard {
                                Text(
                                    text = "Personal Details",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (isDark) MedOnSurfaceDark else MedOnSurface
                                )
                                Spacer(Modifier.height(8.dp))
                                MedTextField(
                                    value = uiState.name,
                                    onValueChange = { viewModel.onEvent(ProfileEvent.NameChanged(it)) },
                                    label = "Full Name",
                                    isError = uiState.fieldErrors["name"] != null,
                                    errorMessage = uiState.fieldErrors["name"]
                                )
                                Spacer(Modifier.height(8.dp))
                                MedTextField(
                                    value = uiState.phone,
                                    onValueChange = { viewModel.onEvent(ProfileEvent.PhoneChanged(it)) },
                                    label = "Phone Number",
                                    isError = uiState.fieldErrors["phone"] != null,
                                    errorMessage = uiState.fieldErrors["phone"]
                                )
                                Spacer(Modifier.height(8.dp))

                                // Date of Birth DatePicker trigger
                                OutlinedTextField(
                                    value = uiState.dob,
                                    onValueChange = {},
                                    label = { Text("Date of Birth (YYYY-MM-DD)") },
                                    readOnly = true,
                                    trailingIcon = {
                                        IconButton(onClick = { showDatePicker = true }) {
                                            Icon(
                                                imageVector = Icons.Rounded.CalendarToday,
                                                contentDescription = "Select Date",
                                                tint = MedPrimary
                                            )
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { showDatePicker = true },
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = MedPrimary,
                                        unfocusedBorderColor = if (isDark) MedOutlineDark else MedOutlineVariant,
                                        focusedTextColor = if (isDark) MedOnSurfaceDark else MedOnSurface,
                                        unfocusedTextColor = if (isDark) MedOnSurfaceDark else MedOnSurface
                                    ),
                                    shape = RoundedCornerShape(8.dp)
                                )

                                Spacer(Modifier.height(12.dp))
                                Text(
                                    text = "Gender",
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (isDark) MedOnSurfaceVariantDark else MedOnSurfaceVariant,
                                    modifier = Modifier.padding(bottom = 6.dp)
                                )
                                // Gender selection chips
                                val genderOptions = listOf("Male", "Female", "Other")
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    genderOptions.forEach { option ->
                                        val isSelected = uiState.gender.equals(option, ignoreCase = true)
                                        FilterChip(
                                            selected = isSelected,
                                            onClick = { viewModel.onEvent(ProfileEvent.GenderChanged(option)) },
                                            label = { Text(option, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center) },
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
                            }

                            MedCard {
                                Text(
                                    text = "Vitals & Metrics",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (isDark) MedOnSurfaceDark else MedOnSurface
                                )
                                Spacer(Modifier.height(12.dp))
                                
                                // Height text field and slider
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "Height: ${uiState.height.ifEmpty { "0" }} cm",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = if (isDark) MedOnSurfaceDark else MedOnSurface,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Box(modifier = Modifier.width(80.dp)) {
                                        MedTextField(
                                            value = uiState.height,
                                            onValueChange = { viewModel.onEvent(ProfileEvent.HeightChanged(it)) },
                                            label = "Height (cm)"
                                        )
                                    }
                                }
                                Slider(
                                    value = heightSliderVal,
                                    onValueChange = {
                                        viewModel.onEvent(ProfileEvent.HeightChanged(it.roundToInt().toString()))
                                    },
                                    valueRange = 100f..250f,
                                    colors = SliderDefaults.colors(
                                        thumbColor = MedPrimary,
                                        activeTrackColor = MedPrimary,
                                        inactiveTrackColor = if (isDark) MedOutlineDark else MedOutlineVariant
                                    )
                                )
                                
                                Spacer(Modifier.height(8.dp))
                                MedTextField(
                                    value = uiState.weight,
                                    onValueChange = { viewModel.onEvent(ProfileEvent.WeightChanged(it)) },
                                    label = "Weight (kg)"
                                )
                                
                                if (uiState.bmi > 0f) {
                                    Spacer(Modifier.height(12.dp))
                                    HorizontalDivider(color = if (isDark) MedOutlineDark else MedOutlineVariant)
                                    Spacer(Modifier.height(12.dp))
                                    BmiBanner(bmi = uiState.bmi, isDark = isDark)
                                }

                                Spacer(Modifier.height(12.dp))
                                Text(
                                    text = "Blood Group",
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (isDark) MedOnSurfaceVariantDark else MedOnSurfaceVariant,
                                    modifier = Modifier.padding(bottom = 6.dp)
                                )
                                // Blood Group chips list
                                val bloodGroupsList = listOf("A+", "A-", "B+", "B-", "AB+", "AB-", "O+", "O-")
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    bloodGroupsList.forEach { bgOption ->
                                        val isSelected = uiState.bloodGroup == bgOption
                                        FilterChip(
                                            selected = isSelected,
                                            onClick = { viewModel.onEvent(ProfileEvent.BloodGroupChanged(bgOption)) },
                                            label = { Text(bgOption) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = MedPrimary,
                                                selectedLabelColor = Color.White,
                                                containerColor = if (isDark) MedSurfaceVariantDark else MedSurfaceVariant,
                                                labelColor = if (isDark) MedOnSurfaceDark else MedOnSurface
                                            )
                                        )
                                    }
                                }
                            }

                            MedCard {
                                Text(
                                    text = "Clinical History",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (isDark) MedOnSurfaceDark else MedOnSurface
                                )
                                Spacer(Modifier.height(12.dp))
                                ChipInput(
                                    label = "Allergies",
                                    chips = uiState.allergies,
                                    onChipsChanged = { viewModel.onEvent(ProfileEvent.AllergiesChanged(it)) },
                                    placeholder = "Type allergy and press Enter or comma",
                                    isDark = isDark
                                )
                                Spacer(Modifier.height(16.dp))
                                ChipInput(
                                    label = "Chronic Conditions",
                                    chips = uiState.chronicConditions,
                                    onChipsChanged = { viewModel.onEvent(ProfileEvent.ConditionsChanged(it)) },
                                    placeholder = "Type condition and press Enter or comma",
                                    isDark = isDark
                                )
                                Spacer(Modifier.height(16.dp))
                                ChipInput(
                                    label = "Active Medications",
                                    chips = uiState.currentMedications,
                                    onChipsChanged = { viewModel.onEvent(ProfileEvent.MedicationsChanged(it)) },
                                    placeholder = "Type medication and press Enter or comma",
                                    isDark = isDark
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(24.dp))
                }
            }
        }
    }

    // Material 3 Date Picker Dialog
    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = System.currentTimeMillis()
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { millis ->
                        val formatter = SimpleDateFormat("yyyy-MM-dd", Locale.US)
                        viewModel.onEvent(ProfileEvent.DobChanged(formatter.format(Date(millis))))
                    }
                    showDatePicker = false
                }) {
                    Text("Confirm")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    // Bottom Sheet for Photo Source selection
    if (showPhotoOptionsSheet) {
        AlertDialog(
            onDismissRequest = { showPhotoOptionsSheet = false },
            title = {
                Text(
                    text = "Select Avatar Photo Source",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = if (isDark) MedOnSurfaceDark else MedOnSurface
                )
            },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                showPhotoOptionsSheet = false
                                tempCameraFile = File(context.cacheDir, "camera_capture_${System.currentTimeMillis()}.jpg").apply {
                                    parentFile?.mkdirs()
                                }
                                val cameraUri = FileProvider.getUriForFile(context, "com.medassist.ai.fileprovider", tempCameraFile!!)
                                cameraLauncher.launch(cameraUri)
                            }
                            .padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(imageVector = Icons.Rounded.PhotoCamera, contentDescription = "Camera", tint = MedPrimary)
                        Spacer(modifier = Modifier.width(16.dp))
                        Text(text = "Take Photo", style = MaterialTheme.typography.bodyLarge, color = if (isDark) MedOnSurfaceDark else MedOnSurface)
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                showPhotoOptionsSheet = false
                                galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            }
                            .padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(imageVector = Icons.Rounded.Collections, contentDescription = "Gallery", tint = MedPrimary)
                        Spacer(modifier = Modifier.width(16.dp))
                        Text(text = "Choose from Gallery", style = MaterialTheme.typography.bodyLarge, color = if (isDark) MedOnSurfaceDark else MedOnSurface)
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showPhotoOptionsSheet = false }) {
                    Text("Cancel")
                }
            },
            shape = RoundedCornerShape(16.dp),
            containerColor = if (isDark) MedSurfaceDark else MedSurface
        )
    }
}

@Composable
fun ProfileRow(label: String, value: String, isDark: Boolean) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
            color = if (isDark) MedOnSurfaceVariantDark else MedOnSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
            color = if (isDark) MedOnSurfaceDark else MedOnSurface
        )
    }
}

@Composable
fun ClinicalRow(label: String, items: List<String>, isDark: Boolean) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
            color = if (isDark) MedOnSurfaceVariantDark else MedOnSurfaceVariant,
            modifier = Modifier.padding(bottom = 6.dp)
        )
        if (items.isEmpty()) {
            Text(
                text = "None",
                style = MaterialTheme.typography.bodyMedium,
                color = if (isDark) MedOnSurfaceDark else MedOnSurface
            )
        } else {
            @OptIn(ExperimentalLayoutApi::class)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items.forEach { item ->
                    SuggestionChip(
                        onClick = {},
                        label = { Text(item) },
                        colors = SuggestionChipDefaults.suggestionChipColors(
                            containerColor = if (isDark) MedSurfaceVariantDark else MedSurfaceVariant,
                            labelColor = if (isDark) MedOnSurfaceDark else MedOnSurface
                        ),
                        border = null,
                        shape = RoundedCornerShape(12.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun BmiBanner(bmi: Float, isDark: Boolean) {
    val bmiScaled = (bmi * 10).roundToInt()
    val animatedBmiScaled by animateIntAsState(
        targetValue = bmiScaled,
        animationSpec = tween(durationMillis = 600, easing = FastOutSlowInEasing),
        label = "BmiCountAnimation"
    )
    val animatedBmi = animatedBmiScaled / 10f

    val (categoryText, categoryColor) = when {
        animatedBmi < 18.5f -> "Underweight" to Color(0xFF2196F3) // Blue
        animatedBmi < 25.0f -> "Normal weight" to Color(0xFF4CAF50) // Green
        animatedBmi < 30.0f -> "Overweight" to Color(0xFFFFC107) // Amber
        else -> "Obese" to Color(0xFFE91E63) // Red
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(categoryColor.copy(alpha = 0.1f))
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Calculated BMI",
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                color = if (isDark) MedOnSurfaceVariantDark else MedOnSurfaceVariant
            )
            Text(
                text = String.format(Locale.US, "%.1f", animatedBmi),
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                color = if (isDark) MedOnSurfaceDark else MedOnSurface
            )
        }
        
        Card(
            colors = CardDefaults.cardColors(containerColor = categoryColor),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text(
                text = categoryText,
                color = Color.White,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChipInput(
    label: String,
    chips: List<String>,
    onChipsChanged: (List<String>) -> Unit,
    placeholder: String = "Type and press Enter or comma",
    maxChips: Int = 10,
    isDark: Boolean
) {
    var textValue by remember { mutableStateOf("") }

    val addChip = {
        val trimmed = textValue.trim().removeSuffix(",").trim()
        if (trimmed.isNotEmpty() && !chips.contains(trimmed) && chips.size < maxChips) {
            onChipsChanged(chips + trimmed)
            textValue = ""
        }
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
            color = if (isDark) MedOnSurfaceVariantDark else MedOnSurfaceVariant,
            modifier = Modifier.padding(bottom = 6.dp)
        )

        // FlowRow to display current chips
        FlowRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            chips.forEach { chipText ->
                AnimatedInputChip(
                    text = chipText,
                    onRemove = {
                        onChipsChanged(chips.filter { it != chipText })
                    },
                    isDark = isDark
                )
            }
        }

        if (chips.size < maxChips) {
            OutlinedTextField(
                value = textValue,
                onValueChange = { input ->
                    if (input.endsWith(",") || input.endsWith("\n")) {
                        textValue = input
                        addChip()
                    } else {
                        textValue = input
                    }
                },
                placeholder = { Text(placeholder) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { addChip() }),
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MedPrimary,
                    unfocusedBorderColor = if (isDark) MedOutlineDark else MedOutlineVariant,
                    focusedLabelColor = MedPrimary,
                    unfocusedLabelColor = if (isDark) MedOnSurfaceVariantDark else MedOnSurfaceVariant,
                    focusedTextColor = if (isDark) MedOnSurfaceDark else MedOnSurface,
                    unfocusedTextColor = if (isDark) MedOnSurfaceDark else MedOnSurface
                ),
                shape = RoundedCornerShape(8.dp)
            )
        } else {
            Text(
                text = "Maximum of $maxChips items reached.",
                style = MaterialTheme.typography.bodySmall,
                color = if (isDark) MedOnSurfaceVariantDark else MedOnSurfaceVariant,
                modifier = Modifier.padding(top = 2.dp)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnimatedInputChip(
    text: String,
    onRemove: () -> Unit,
    isDark: Boolean
) {
    var visible by remember { mutableStateOf(true) }
    LaunchedEffect(visible) {
        if (!visible) {
            delay(150)
            onRemove()
        }
    }
    AnimatedVisibility(
        visible = visible,
        enter = scaleIn(initialScale = 0f, animationSpec = tween(150)) + fadeIn(),
        exit = scaleOut(targetScale = 0f, animationSpec = tween(150)) + fadeOut()
    ) {
        InputChip(
            selected = false,
            onClick = {},
            label = {
                Text(
                    text = text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
                )
            },
            trailingIcon = {
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(if (isDark) Color.White.copy(alpha = 0.15f) else Color.Black.copy(alpha = 0.1f))
                        .clickable { visible = false },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Remove",
                        modifier = Modifier.size(10.dp),
                        tint = if (isDark) MedOnSurfaceDark else MedOnSurface
                    )
                }
            },
            colors = InputChipDefaults.inputChipColors(
                containerColor = if (isDark) MedSurfaceVariantDark else MedSurfaceVariant,
                labelColor = if (isDark) MedOnSurfaceDark else MedOnSurface
            ),
            border = null,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.height(32.dp)
        )
    }
}
