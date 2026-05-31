package com.medassist.ai.data.remote.dto.labreport

import kotlinx.serialization.Serializable
import kotlinx.serialization.SerialName

@Serializable
data class LabReportUploadResponseDto(
    @SerialName("report_id") val reportId: String,
    val status: String,
    val message: String,
    @SerialName("poll_url") val pollUrl: String
)
