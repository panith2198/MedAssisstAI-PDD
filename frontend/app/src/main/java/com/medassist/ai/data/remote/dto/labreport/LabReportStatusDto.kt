package com.medassist.ai.data.remote.dto.labreport

import kotlinx.serialization.Serializable
import kotlinx.serialization.SerialName

@Serializable
data class LabReportStatusDto(
    val status: String,
    @SerialName("report_id") val reportId: String,
    val biomarkers: List<BiomarkerDto> = emptyList(),
    val summary: String?,
    @SerialName("ai_analysis") val aiAnalysis: LabReportAiAnalysisDto?,
    val anomalies: List<LabReportAnomalyDto> = emptyList(),
    @SerialName("file_name") val fileName: String? = null,
    @SerialName("file_size_bytes") val fileSize: Long? = null,
    @SerialName("report_date") val reportDate: String? = null,
    @SerialName("lab_name") val labName: String? = null
)

@Serializable
data class LabReportAiAnalysisDto(
    @SerialName("key_findings") val keyFindings: List<String> = emptyList(),
    val recommendations: List<String> = emptyList()
)

@Serializable
data class LabReportAnomalyDto(
    val marker: String,
    val finding: String,
    val severity: String
)
