package com.medassist.ai.domain.model

data class LabReport(
    val reportId: String,
    val fileName: String,
    val fileSize: Long,
    val status: String, // "processing", "done", "failed"
    val reportDate: String?,
    val labName: String?,
    val summary: String?,
    val biomarkers: List<Biomarker>,
    val keyFindings: List<String>,
    val recommendations: List<String>,
    val anomalies: List<Anomaly>,
    val timestamp: Long
)

data class Anomaly(
    val marker: String,
    val finding: String,
    val severity: String // "low", "medium", "high", "critical"
)
