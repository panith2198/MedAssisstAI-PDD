package com.medassist.ai.data.local.db

import androidx.room.TypeConverter
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.medassist.ai.domain.model.Anomaly
import com.medassist.ai.domain.model.Biomarker
import com.medassist.ai.domain.model.DifferentialDiagnosis

class RoomConverters {
    private val gson = Gson()

    @TypeConverter
    fun fromStringList(value: List<String>?): String? {
        return gson.toJson(value)
    }

    @TypeConverter
    fun toStringList(value: String?): List<String>? {
        val type = object : TypeToken<List<String>>() {}.type
        return gson.fromJson(value, type)
    }

    @TypeConverter
    fun fromDifferentialList(value: List<DifferentialDiagnosis>?): String? {
        return gson.toJson(value)
    }

    @TypeConverter
    fun toDifferentialList(value: String?): List<DifferentialDiagnosis>? {
        val type = object : TypeToken<List<DifferentialDiagnosis>>() {}.type
        return gson.fromJson(value, type)
    }

    @TypeConverter
    fun fromBiomarkerList(value: List<Biomarker>?): String? {
        return gson.toJson(value)
    }

    @TypeConverter
    fun toBiomarkerList(value: String?): List<Biomarker>? {
        val type = object : TypeToken<List<Biomarker>>() {}.type
        return gson.fromJson(value, type)
    }

    @TypeConverter
    fun fromAnomalyList(value: List<Anomaly>?): String? {
        return gson.toJson(value)
    }

    @TypeConverter
    fun toAnomalyList(value: String?): List<Anomaly>? {
        val type = object : TypeToken<List<Anomaly>>() {}.type
        return gson.fromJson(value, type)
    }
}
