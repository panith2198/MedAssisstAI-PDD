package com.medassist.ai.presentation.profile

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.medassist.ai.data.remote.dto.user.HealthProfileDto
import com.medassist.ai.data.remote.dto.user.UserDto
import com.medassist.ai.domain.model.HealthProfile
import com.medassist.ai.domain.model.User
import com.medassist.ai.domain.repository.UserRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import javax.inject.Inject

data class ProfileUiState(
    val user: UserDto? = null,
    val healthProfile: HealthProfileDto? = null,
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val fieldErrors: Map<String, String> = emptyMap(),
    val avatarUri: String = "",
    val bmi: Float = 0f,
    val editMode: Boolean = false,
    
    // Form variables
    val name: String = "",
    val phone: String = "",
    val dob: String = "",
    val gender: String = "",
    val height: String = "170",
    val weight: String = "70",
    val bloodGroup: String = "",
    val allergies: List<String> = emptyList(),
    val chronicConditions: List<String> = emptyList(),
    val currentMedications: List<String> = emptyList()
)

sealed interface ProfileEvent {
    data class NameChanged(val name: String) : ProfileEvent
    data class PhoneChanged(val phone: String) : ProfileEvent
    data class DobChanged(val dob: String) : ProfileEvent
    data class GenderChanged(val gender: String) : ProfileEvent
    data class HeightChanged(val height: String) : ProfileEvent
    data class WeightChanged(val weight: String) : ProfileEvent
    data class BloodGroupChanged(val bloodGroup: String) : ProfileEvent
    data class AllergiesChanged(val allergies: List<String>) : ProfileEvent
    data class ConditionsChanged(val conditions: List<String>) : ProfileEvent
    data class MedicationsChanged(val medications: List<String>) : ProfileEvent
    object SaveProfile : ProfileEvent
    data class PickAvatar(val uri: Uri, val context: Context) : ProfileEvent
    object BMICalculate : ProfileEvent
    data class SetEditMode(val enabled: Boolean) : ProfileEvent
}

sealed interface ProfileEffect {
    data class ShowSnackbar(val message: String) : ProfileEffect
    data class ShowError(val message: String) : ProfileEffect
}

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val userRepository: UserRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProfileUiState())
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    private val _effects = Channel<ProfileEffect>(Channel.BUFFERED)
    val effects = _effects.receiveAsFlow()

    init {
        loadUserProfile()
    }

    fun loadUserProfile() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, fieldErrors = emptyMap()) }
            val result = userRepository.getProfile()
            result.fold(
                onSuccess = { domainUser ->
                    val userDto = domainUser.toDto()
                    val hpDto = domainUser.healthProfile?.toDto()
                    _uiState.update { state ->
                        state.copy(
                            isLoading = false,
                            user = userDto,
                            healthProfile = hpDto,
                            name = userDto.fullName,
                            phone = userDto.phone ?: "",
                            dob = userDto.dateOfBirth ?: "",
                            gender = when (userDto.gender) {
                                "M" -> "Male"
                                "F" -> "Female"
                                "O" -> "Other"
                                else -> ""
                            },
                            height = hpDto?.heightCm?.toInt()?.toString() ?: "170",
                            weight = hpDto?.weightKg?.toInt()?.toString() ?: "70",
                            bloodGroup = hpDto?.bloodGroup ?: "",
                            allergies = hpDto?.allergies ?: emptyList(),
                            chronicConditions = hpDto?.chronicConditions ?: emptyList(),
                            currentMedications = hpDto?.currentMedications ?: emptyList(),
                            bmi = calculateBmi(
                                hpDto?.heightCm?.toString() ?: "170",
                                hpDto?.weightKg?.toString() ?: "70"
                            )
                        )
                    }
                },
                onFailure = { throwable ->
                    _uiState.update { it.copy(isLoading = false) }
                    _effects.trySend(ProfileEffect.ShowError(throwable.localizedMessage ?: "Failed to load profile."))
                }
            )
        }
    }

    fun onEvent(event: ProfileEvent) {
        when (event) {
            is ProfileEvent.NameChanged -> {
                _uiState.update { it.copy(name = event.name, fieldErrors = it.fieldErrors - "name") }
            }
            is ProfileEvent.PhoneChanged -> {
                _uiState.update { it.copy(phone = event.phone, fieldErrors = it.fieldErrors - "phone") }
            }
            is ProfileEvent.DobChanged -> {
                _uiState.update { it.copy(dob = event.dob) }
            }
            is ProfileEvent.GenderChanged -> {
                _uiState.update { it.copy(gender = event.gender) }
            }
            is ProfileEvent.HeightChanged -> {
                _uiState.update {
                    val nextBmi = calculateBmi(event.height, it.weight)
                    it.copy(height = event.height, bmi = nextBmi)
                }
            }
            is ProfileEvent.WeightChanged -> {
                _uiState.update {
                    val nextBmi = calculateBmi(it.height, event.weight)
                    it.copy(weight = event.weight, bmi = nextBmi)
                }
            }
            is ProfileEvent.BloodGroupChanged -> {
                _uiState.update { it.copy(bloodGroup = event.bloodGroup) }
            }
            is ProfileEvent.AllergiesChanged -> {
                _uiState.update { it.copy(allergies = event.allergies) }
            }
            is ProfileEvent.ConditionsChanged -> {
                _uiState.update { it.copy(chronicConditions = event.conditions) }
            }
            is ProfileEvent.MedicationsChanged -> {
                _uiState.update { it.copy(currentMedications = event.medications) }
            }
            is ProfileEvent.SetEditMode -> {
                _uiState.update { it.copy(editMode = event.enabled, fieldErrors = emptyMap()) }
            }
            is ProfileEvent.PickAvatar -> {
                compressAndSetAvatar(event.context, event.uri)
            }
            is ProfileEvent.BMICalculate -> {
                _uiState.update {
                    it.copy(bmi = calculateBmi(it.height, it.weight))
                }
            }
            is ProfileEvent.SaveProfile -> {
                saveProfile()
            }
        }
    }

    private fun saveProfile() {
        if (!validateFields()) {
            _effects.trySend(ProfileEffect.ShowError("Please fill in all required fields correctly."))
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }
            val state = _uiState.value

            val apiGender = when (state.gender) {
                "Male" -> "M"
                "Female" -> "F"
                "Other" -> "O"
                else -> "U"
            }

            val profileRes = userRepository.updateProfile(
                fullName = state.name,
                phone = state.phone.takeIf { it.isNotEmpty() },
                dateOfBirth = state.dob.takeIf { it.isNotEmpty() },
                gender = apiGender,
                preferredLang = state.user?.preferredLang ?: "en"
            )

            if (profileRes.isSuccess) {
                val healthRes = userRepository.updateHealthProfile(
                    heightCm = state.height.toDoubleOrNull(),
                    weightKg = state.weight.toDoubleOrNull(),
                    bloodGroup = state.bloodGroup.takeIf { it.isNotEmpty() },
                    allergies = state.allergies,
                    chronicConditions = state.chronicConditions,
                    currentMedications = state.currentMedications
                )

                if (healthRes.isSuccess) {
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            editMode = false
                        )
                    }
                    _effects.send(ProfileEffect.ShowSnackbar("Profile saved"))
                    loadUserProfile()
                } else {
                    _uiState.update { it.copy(isSaving = false) }
                    _effects.send(ProfileEffect.ShowError(healthRes.exceptionOrNull()?.localizedMessage ?: "Failed to save health profile"))
                }
            } else {
                _uiState.update { it.copy(isSaving = false) }
                _effects.send(ProfileEffect.ShowError(profileRes.exceptionOrNull()?.localizedMessage ?: "Failed to save profile basic details"))
            }
        }
    }

    private fun validateFields(): Boolean {
        val errors = mutableMapOf<String, String>()
        val state = _uiState.value
        if (state.name.trim().isEmpty()) {
            errors["name"] = "Name cannot be empty"
        }
        if (state.phone.isNotEmpty() && state.phone.trim().length < 7) {
            errors["phone"] = "Invalid phone number length"
        }
        _uiState.update { it.copy(fieldErrors = errors) }
        return errors.isEmpty()
    }

    private fun compressAndSetAvatar(context: Context, uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            val compressedUri = compressAvatar(context, uri)
            if (compressedUri != null) {
                _uiState.update { it.copy(avatarUri = compressedUri.toString()) }
                _effects.send(ProfileEffect.ShowSnackbar("Avatar updated locally"))
            } else {
                _effects.send(ProfileEffect.ShowError("Failed to compress avatar"))
            }
        }
    }

    private fun compressAvatar(context: Context, uri: Uri): Uri? {
        return try {
            val inputStream = context.contentResolver.openInputStream(uri)
            val bitmap = android.graphics.BitmapFactory.decodeStream(inputStream)
            inputStream?.close()

            if (bitmap == null) return null

            val width = bitmap.width
            val height = bitmap.height
            val maxSize = 800
            val (newWidth, newHeight) = if (width > height) {
                val ratio = width.toFloat() / height.toFloat()
                if (width > maxSize) {
                    maxSize to (maxSize / ratio).toInt()
                } else {
                    width to height
                }
            } else {
                val ratio = height.toFloat() / width.toFloat()
                if (height > maxSize) {
                    (maxSize / ratio).toInt() to maxSize
                } else {
                    width to height
                }
            }

            val resizedBitmap = android.graphics.Bitmap.createScaledBitmap(bitmap, newWidth, newHeight, true)

            val compressedFile = File(context.cacheDir, "avatar_compressed.jpg")
            val outputStream = FileOutputStream(compressedFile)
            resizedBitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG, 85, outputStream)
            outputStream.flush()
            outputStream.close()

            Uri.fromFile(compressedFile)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    private fun calculateBmi(heightStr: String, weightStr: String): Float {
        val h = heightStr.toDoubleOrNull() ?: return 0f
        val w = weightStr.toDoubleOrNull() ?: return 0f
        if (h <= 0.0 || w <= 0.0) return 0f
        val heightM = h / 100.0
        return (w / (heightM * heightM)).toFloat()
    }

    private fun User.toDto(): UserDto {
        return UserDto(
            id = id,
            uuid = uuid,
            email = email,
            fullName = fullName,
            phone = phone,
            dateOfBirth = dateOfBirth,
            gender = gender,
            preferredLang = preferredLang,
            isActive = isActive,
            isVerified = isVerified,
            role = role,
            createdAt = "",
            updatedAt = "",
            healthProfile = healthProfile?.toDto()
        )
    }

    private fun HealthProfile.toDto(): HealthProfileDto {
        return HealthProfileDto(
            id = id,
            userId = userId,
            heightCm = heightCm,
            weightKg = weightKg,
            bloodGroup = bloodGroup,
            allergies = allergies,
            chronicConditions = chronicConditions,
            currentMedications = currentMedications,
            familyHistory = null,
            createdAt = "",
            updatedAt = ""
        )
    }
}
