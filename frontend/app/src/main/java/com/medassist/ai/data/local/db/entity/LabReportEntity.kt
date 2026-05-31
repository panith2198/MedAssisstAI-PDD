package com.medassist.ai.data.local.db.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.medassist.ai.domain.model.Anomaly
import com.medassist.ai.domain.model.Biomarker

@Entity(tableName = "lab_reports")
data class LabReportEntity(
    @PrimaryKey val reportId: String,
    val fileName: String,
    val fileSize: Long,
    val status: String,
    val reportDate: String?,
    val labName: String?,
    val summary: String?,
    val biomarkers: List<Biomarker>,
    val keyFindings: List<String>,
    val recommendations: List<String>,
    val anomalies: List<Anomaly>,
    val timestamp: Long
)
