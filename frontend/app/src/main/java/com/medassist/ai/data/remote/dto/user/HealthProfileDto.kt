package com.medassist.ai.data.remote.dto.user

import kotlinx.serialization.Serializable
import kotlinx.serialization.SerialName
import kotlinx.serialization.json.*

@Serializable
data class HealthProfileDto(
    val id: Int,
    @SerialName("user_id") val userId: Int,
    @SerialName("height_cm") val heightCm: Double?,
    @SerialName("weight_kg") val weightKg: Double?,
    @SerialName("blood_group") val bloodGroup: String?,
    val allergies: List<String>?,
    @SerialName("chronic_conditions") val chronicConditions: List<String>?,
    @SerialName("current_medications") val currentMedications: List<String>?,
    @SerialName("family_history") val familyHistory: JsonObject?,
    @SerialName("created_at") val createdAt: String,
    @SerialName("updated_at") val updatedAt: String
)

@Suppress("UNCHECKED_CAST")
fun JsonObject.toMap(): Map<String, Any> {
    return this.mapValues { (_, value) ->
        value.toAny()
    }.filterValues { it != null } as Map<String, Any>
}

private fun JsonElement.toAny(): Any? {
    return when (this) {
        is JsonNull -> null
        is JsonPrimitive -> {
            if (isString) {
                this.content
            } else {
                this.booleanOrNull ?: this.intOrNull ?: this.longOrNull ?: this.doubleOrNull ?: this.content
            }
        }
        is JsonArray -> {
            this.mapNotNull { it.toAny() }
        }
        is JsonObject -> {
            this.toMap()
        }
    }
}
