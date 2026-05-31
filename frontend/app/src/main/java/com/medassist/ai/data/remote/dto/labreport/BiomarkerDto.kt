package com.medassist.ai.data.remote.dto.labreport

import kotlinx.serialization.Serializable
import kotlinx.serialization.SerialName

@Serializable
data class BiomarkerDto(
    val name: String,
    val value: Double?,
    val unit: String?,
    val status: String?,
    val flag: String?,
    @SerialName("reference_low") val referenceLow: Double? = null,
    @SerialName("reference_high") val referenceHigh: Double? = null
)
