package com.medassist.ai.presentation.labreport

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.medassist.ai.domain.model.Anomaly
import com.medassist.ai.domain.model.Biomarker
import com.medassist.ai.domain.model.LabReport
import com.medassist.ai.domain.repository.LabReportRepository
import com.medassist.ai.domain.usecase.labreport.GetLabReportStatusUseCase
import com.medassist.ai.domain.usecase.labreport.UploadLabReportUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.Locale
import javax.inject.Inject

enum class LabReportStatus {
    IDLE, UPLOADING, PROCESSING, DONE, FAILED
}

data class LabReportUiState(
    val selectedUri: Uri? = null,
    val fileName: String? = null,
    val fileSize: Long = 0L,
    val uploadProgress: Float = 0f,
    val status: LabReportStatus = LabReportStatus.IDLE,
    val biomarkers: List<Biomarker> = emptyList(),
    val summary: String? = null,
    val anomalies: List<Anomaly> = emptyList(),
    val aiAnalysis: LabReport? = null,
    val reportHistory: List<LabReport> = emptyList(),
    val error: String? = null,
    val isLoadingDetails: Boolean = false,
    val showAbnormalOnly: Boolean = false,
    
    // Compatibility properties to support existing code
    val isUploading: Boolean = false,
    val isPolling: Boolean = false,
    val activeReport: LabReport? = null
)

sealed interface LabReportEvent {
    data class FileSelected(val uri: Uri) : LabReportEvent
    object TakePhoto : LabReportEvent
    object RemoveFile : LabReportEvent
    data class Analyze(val notes: String?) : LabReportEvent
    data class ToggleFilter(val showAbnormalOnly: Boolean) : LabReportEvent
    object DownloadPdf : LabReportEvent
    object ShareReport : LabReportEvent
}

sealed interface LabReportEffect {
    data class NavigateToResult(val reportId: String) : LabReportEffect
    data class ShowError(val message: String) : LabReportEffect
    data class ShowSnackbar(val message: String) : LabReportEffect
}

@HiltViewModel
class LabReportViewModel @Inject constructor(
    private val uploadLabReportUseCase: UploadLabReportUseCase,
    private val getLabReportStatusUseCase: GetLabReportStatusUseCase,
    private val labReportRepository: LabReportRepository,
    @ApplicationContext private val context: Context
) : ViewModel() {

    private val _uiState = MutableStateFlow(LabReportUiState())
    val uiState: StateFlow<LabReportUiState> = _uiState.asStateFlow()

    private val _effect = Channel<LabReportEffect>(Channel.BUFFERED)
    val effect = _effect.receiveAsFlow()

    private var pollingJob: Job? = null
    private var simulatedUploadJob: Job? = null

    fun onEvent(event: LabReportEvent) {
        when (event) {
            is LabReportEvent.FileSelected -> handleFileSelected(event.uri)
            is LabReportEvent.TakePhoto -> {
                // Photo capture handled by camera launcher in UI, updates state directly or triggers upload
            }
            is LabReportEvent.RemoveFile -> handleRemoveFile()
            is LabReportEvent.Analyze -> handleAnalyze(event.notes)
            is LabReportEvent.ToggleFilter -> {
                _uiState.update { it.copy(showAbnormalOnly = event.showAbnormalOnly) }
            }
            is LabReportEvent.DownloadPdf -> {
                viewModelScope.launch {
                    _effect.send(LabReportEffect.ShowSnackbar("Generating PDF Report..."))
                }
            }
            is LabReportEvent.ShareReport -> {
                viewModelScope.launch {
                    _effect.send(LabReportEffect.ShowSnackbar("Preparing report for sharing..."))
                }
            }
        }
    }

    private fun handleFileSelected(uri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(error = null) }
            val resolver = context.contentResolver
            val name = getFileName(uri) ?: "lab_report.pdf"
            val size = getFileSize(uri)
            val mimeType = resolver.getType(uri)

            val isValidMime = mimeType != null && (
                mimeType.startsWith("image/") ||
                mimeType == "application/pdf"
            )
            val ext = name.substringAfterLast('.', "").lowercase(Locale.ROOT)
            val isValidExt = ext in listOf("pdf", "jpg", "jpeg", "png")

            if (!isValidMime && !isValidExt) {
                _uiState.update { it.copy(error = "Unsupported file format. Please upload PDF, JPG, or PNG.") }
                _effect.send(LabReportEffect.ShowError("Unsupported file format. Please upload PDF, JPG, or PNG."))
                return@launch
            }

            if (size > 10 * 1024 * 1024) {
                _uiState.update { it.copy(error = "File size exceeds the 10MB limit.") }
                _effect.send(LabReportEffect.ShowError("File size exceeds 10MB."))
                return@launch
            }

            _uiState.update {
                it.copy(
                    selectedUri = uri,
                    fileName = name,
                    fileSize = size,
                    status = LabReportStatus.IDLE
                )
            }
        }
    }

    private fun handleRemoveFile() {
        simulatedUploadJob?.cancel()
        pollingJob?.cancel()
        _uiState.update {
            it.copy(
                selectedUri = null,
                fileName = null,
                fileSize = 0L,
                uploadProgress = 0f,
                status = LabReportStatus.IDLE,
                error = null
            )
        }
    }

    private fun handleAnalyze(notes: String?) {
        val uri = _uiState.value.selectedUri ?: return
        val name = _uiState.value.fileName ?: "lab_report.pdf"

        viewModelScope.launch {
            try {
                val resolver = context.contentResolver
                val bytes = resolver.openInputStream(uri)?.use { it.readBytes() }
                if (bytes == null) {
                    _uiState.update { it.copy(error = "Failed to read file.") }
                    _effect.send(LabReportEffect.ShowError("Failed to read file."))
                    return@launch
                }

                uploadLabReport(bytes, name, notes = notes) { reportId ->
                    viewModelScope.launch {
                        _effect.send(LabReportEffect.NavigateToResult(reportId))
                    }
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(error = e.localizedMessage ?: "Analysis failed.") }
                _effect.send(LabReportEffect.ShowError(e.localizedMessage ?: "Analysis failed."))
            }
        }
    }

    // Direct upload method to maintain backward compatibility
    fun uploadLabReport(
        fileBytes: ByteArray,
        fileName: String,
        reportDate: String? = null,
        notes: String? = null,
        onUploadSuccess: (String) -> Unit
    ) {
        pollingJob?.cancel()
        simulatedUploadJob?.cancel()

        _uiState.update {
            it.copy(
                status = LabReportStatus.UPLOADING,
                isUploading = true,
                error = null,
                uploadProgress = 0f
            )
        }

        // Simulate upload progress
        simulatedUploadJob = viewModelScope.launch {
            var progress = 0f
            while (progress < 0.9f) {
                delay(100)
                progress += 0.05f
                _uiState.update { it.copy(uploadProgress = progress) }
            }
        }

        viewModelScope.launch {
            val result = uploadLabReportUseCase(fileBytes, fileName, reportDate, notes)
            simulatedUploadJob?.cancel()
            
            result.fold(
                onSuccess = { reportId ->
                    _uiState.update {
                        it.copy(
                            uploadProgress = 1.0f,
                            status = LabReportStatus.PROCESSING,
                            isUploading = false,
                            isPolling = true
                        )
                    }
                    startPolling(reportId, onUploadSuccess)
                },
                onFailure = { throwable ->
                    _uiState.update {
                        it.copy(
                            status = LabReportStatus.FAILED,
                            isUploading = false,
                            error = throwable.localizedMessage ?: "Failed to upload document."
                        )
                    }
                    _effect.send(LabReportEffect.ShowError(throwable.localizedMessage ?: "Upload failed."))
                }
            )
        }
    }

    private fun startPolling(reportId: String, onFinished: (String) -> Unit) {
        pollingJob = viewModelScope.launch {
            var isCompleted = false
            var attempts = 0
            val maxAttempts = 10 // Max 10 retries as requested

            while (!isCompleted && attempts < maxAttempts) {
                delay(2000) // Call every 2 seconds as requested
                
                val result = getLabReportStatusUseCase(reportId)
                result.fold(
                    onSuccess = { report ->
                        when (report.status.lowercase(Locale.ROOT)) {
                            "done" -> {
                                isCompleted = true
                                _uiState.update {
                                    it.copy(
                                        status = LabReportStatus.DONE,
                                        isPolling = false,
                                        activeReport = report,
                                        aiAnalysis = report,
                                        biomarkers = report.biomarkers,
                                        summary = report.summary,
                                        anomalies = report.anomalies
                                    )
                                }
                                onFinished(reportId)
                            }
                            "failed" -> {
                                isCompleted = true
                                _uiState.update {
                                    it.copy(
                                        status = LabReportStatus.FAILED,
                                        isPolling = false,
                                        error = "Biomarker parsing failed. The document may not be a standard lab report."
                                    )
                                }
                                _effect.send(LabReportEffect.ShowError("Parsing failed. Invalid lab report."))
                            }
                            else -> {
                                // Keep polling
                            }
                        }
                    },
                    onFailure = {
                        // Retry on exception
                    }
                )
                attempts++
            }

            if (!isCompleted) {
                _uiState.update {
                    it.copy(
                        status = LabReportStatus.FAILED,
                        isPolling = false,
                        error = "Analysis timed out. Please check your History tab later."
                    )
                }
                _effect.send(LabReportEffect.ShowError("Analysis timed out."))
            }
        }
    }

    fun loadReportDetails(reportId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingDetails = true, error = null) }
            val result = labReportRepository.getReportStatus(reportId)
            result.fold(
                onSuccess = { report ->
                    _uiState.update {
                        it.copy(
                            isLoadingDetails = false,
                            activeReport = report,
                            aiAnalysis = report,
                            biomarkers = report.biomarkers,
                            summary = report.summary,
                            anomalies = report.anomalies
                        )
                    }
                },
                onFailure = { throwable ->
                    _uiState.update {
                        it.copy(
                            isLoadingDetails = false,
                            error = throwable.localizedMessage ?: "Failed to load report details."
                        )
                    }
                    _effect.send(LabReportEffect.ShowError(throwable.localizedMessage ?: "Failed to load details."))
                }
            )
        }
    }

    fun cancelPolling() {
        pollingJob?.cancel()
        simulatedUploadJob?.cancel()
        _uiState.update {
            it.copy(
                isPolling = false,
                isUploading = false,
                status = LabReportStatus.IDLE
            )
        }
    }

    fun clearError() {
        _uiState.update { it.copy(error = null) }
    }

    override fun onCleared() {
        cancelPolling()
        super.onCleared()
    }

    private fun getFileName(uri: Uri): String? {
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

    private fun getFileSize(uri: Uri): Long {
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
}
