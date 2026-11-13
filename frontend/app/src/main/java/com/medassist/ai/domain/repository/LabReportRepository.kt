package com.medassist.ai.domain.repository

import com.medassist.ai.domain.model.LabReport

interface LabReportRepository {
    suspend fun uploadReport(
        fileBytes: ByteArray,
        fileName: String,
        reportDate: String?,
        notes: String?
    ): Result<String>

    suspend fun getReportStatus(reportId: String): Result<LabReport>
    
    suspend fun getReports(page: Int, pageSize: Int): Result<List<LabReport>>

    suspend fun refreshReports(pageSize: Int): Result<List<LabReport>>
    
    suspend fun deleteReport(reportId: String): Result<Unit>

    suspend fun deleteReportLocally(reportId: String): Result<Unit>

    suspend fun deleteReportRemotely(reportId: String): Result<Unit>

    fun getReportsFlow(): kotlinx.coroutines.flow.Flow<List<LabReport>>

    suspend fun restoreReport(report: LabReport): Result<Unit>
}
