package com.medassist.ai.data.repository

import com.medassist.ai.data.local.db.dao.LabReportDao
import com.medassist.ai.data.local.db.entity.LabReportEntity
import com.medassist.ai.data.remote.api.LabReportApiService
import com.medassist.ai.data.remote.api.LabReportListItemDto
import com.medassist.ai.data.remote.dto.labreport.BiomarkerDto
import com.medassist.ai.data.remote.dto.labreport.LabReportAnomalyDto
import com.medassist.ai.data.remote.dto.labreport.LabReportStatusDto
import com.medassist.ai.domain.model.Anomaly
import com.medassist.ai.domain.model.BioStatus
import com.medassist.ai.domain.model.Biomarker
import com.medassist.ai.domain.model.LabReport
import com.medassist.ai.domain.repository.LabReportRepository
import kotlinx.coroutines.flow.map
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import retrofit2.Response
import java.text.ParseException
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LabReportRepositoryImpl @Inject constructor(
    private val apiService: LabReportApiService,
    private val localDao: LabReportDao
) : LabReportRepository {

    override suspend fun uploadReport(
        fileBytes: ByteArray,
        fileName: String,
        reportDate: String?,
        notes: String?
    ): Result<String> {
        return try {
            val filePart = MultipartBody.Part.createFormData(
                "file",
                fileName,
                fileBytes.toRequestBody("application/pdf".toMediaTypeOrNull(), 0, fileBytes.size)
            )
            val reportDateBody = reportDate?.toRequestBody("text/plain".toMediaTypeOrNull())
            val notesBody = notes?.toRequestBody("text/plain".toMediaTypeOrNull())

            val response = apiService.uploadReport(filePart, reportDateBody, notesBody)
            if (!response.isSuccessful) {
                return Result.failure(Exception("Upload failed with status code ${response.code()}"))
            }
            val body = response.body() ?: return Result.failure(Exception("Empty response body from upload API"))
            if (!body.success) {
                return Result.failure(Exception(body.message))
            }
            val data = body.data ?: return Result.failure(Exception("No upload data returned"))
            Result.success(data.reportId)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getReportStatus(reportId: String): Result<LabReport> {
        return try {
            val response = apiService.getReportStatus(reportId)
            if (!response.isSuccessful) {
                return Result.failure(Exception("Failed to get report status with code ${response.code()}"))
            }
            val body = response.body() ?: return Result.failure(Exception("Empty response body from status API"))
            if (!body.success) {
                return Result.failure(Exception(body.message))
            }
            val data = body.data ?: return Result.failure(Exception("No status data returned"))
            
            val domainReport = data.toDomain(System.currentTimeMillis())
            // Save details to cache
            localDao.insertReport(domainReport.toEntity())
            Result.success(domainReport)
        } catch (e: Exception) {
            val cached = localDao.getReportById(reportId)?.toDomain()
            if (cached != null) {
                Result.success(cached)
            } else {
                Result.failure(e)
            }
        }
    }

    override suspend fun getReports(page: Int, pageSize: Int): Result<List<LabReport>> {
        return try {
            val response = apiService.listReports(page, pageSize)
            if (!response.isSuccessful) {
                return Result.failure(Exception("Failed to list reports with code ${response.code()}"))
            }
            val body = response.body() ?: return Result.failure(Exception("Empty response body from list API"))
            if (!body.success) {
                return Result.failure(Exception(body.message))
            }
            val data = body.data ?: return Result.failure(Exception("No paginated list data returned"))
            
            val domainReports = data.items.map { item ->
                item.toDomain(parseTimestamp(item.createdAt, System.currentTimeMillis()))
            }
            localDao.insertReports(domainReports.map { it.toEntity() })
            Result.success(domainReports)
        } catch (e: Exception) {
            val cached = localDao.getAllReports().map { it.toDomain() }
            if (cached.isNotEmpty()) {
                Result.success(cached)
            } else {
                Result.failure(e)
            }
        }
    }

    override suspend fun refreshReports(pageSize: Int): Result<List<LabReport>> {
        return try {
            if (pageSize < 1) {
                return Result.failure(IllegalArgumentException("pageSize must be greater than zero"))
            }
            val reports = mutableListOf<LabReport>()
            var page = 1
            var total = Int.MAX_VALUE
            while (reports.size < total) {
                val response = apiService.listReports(page, pageSize)
                if (!response.isSuccessful) {
                    return Result.failure(Exception("Failed to list reports with code ${response.code()}"))
                }
                val body = response.body()
                    ?: return Result.failure(Exception("Empty response body from list API"))
                if (!body.success) {
                    return Result.failure(Exception(body.message))
                }
                val data = body.data ?: return Result.failure(Exception("No paginated list data returned"))
                total = data.total
                val pageReports = data.items.map { item ->
                    item.toDomain(parseTimestamp(item.createdAt, System.currentTimeMillis()))
                }
                reports.addAll(pageReports)
                if (pageReports.isEmpty()) break
                page++
            }
            localDao.replaceAll(reports.map { it.toEntity() })
            Result.success(reports)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun deleteReport(reportId: String): Result<Unit> {
        return try {
            val response = apiService.deleteReport(reportId)
            if (!response.isSuccessful) {
                return Result.failure(Exception("Failed to delete report with code ${response.code()}"))
            }
            val body = response.body() ?: return Result.failure(Exception("Empty response body from delete API"))
            if (!body.success) {
                return Result.failure(Exception(body.message))
            }
            localDao.deleteReportById(reportId)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun deleteReportLocally(reportId: String): Result<Unit> {
        return try {
            localDao.deleteReportById(reportId)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun deleteReportRemotely(reportId: String): Result<Unit> {
        return try {
            val response = apiService.deleteReport(reportId)
            if (!response.isSuccessful) {
                return Result.failure(Exception("API deletion failed with code ${response.code()}"))
            }
            val body = response.body() ?: return Result.failure(Exception("Empty response body from delete API"))
            if (!body.success) {
                return Result.failure(Exception(body.message))
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override fun getReportsFlow(): kotlinx.coroutines.flow.Flow<List<LabReport>> {
        return localDao.getAllReportsFlow().map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override suspend fun restoreReport(report: LabReport): Result<Unit> {
        return try {
            localDao.insertReport(report.toEntity())
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }


    private fun LabReportStatusDto.toDomain(timestamp: Long): LabReport {
        return LabReport(
            reportId = reportId,
            fileName = fileName ?: "Lab Report",
            fileSize = fileSize ?: 0L,
            status = status,
            reportDate = reportDate,
            labName = labName,
            summary = summary,
            biomarkers = biomarkers.map { it.toDomain() },
            keyFindings = aiAnalysis?.keyFindings ?: emptyList(),
            recommendations = aiAnalysis?.recommendations ?: emptyList(),
            anomalies = anomalies.map { it.toDomain() },
            timestamp = timestamp
        )
    }

    private fun LabReportListItemDto.toDomain(timestamp: Long): LabReport {
        return LabReport(
            reportId = uuid,
            fileName = fileName,
            fileSize = fileSize,
            status = status,
            reportDate = reportDate,
            labName = labName,
            summary = summary,
            biomarkers = emptyList(),
            keyFindings = emptyList(),
            recommendations = emptyList(),
            anomalies = emptyList(),
            timestamp = timestamp
        )
    }

    private fun parseTimestamp(value: String, fallback: Long): Long {
        return try {
            SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).apply {
                isLenient = false
                timeZone = TimeZone.getTimeZone("UTC")
            }.parse(value.take(19))?.time ?: fallback
        } catch (_: ParseException) {
            fallback
        }
    }

    private fun BiomarkerDto.toDomain(): Biomarker {
        val valDouble = value ?: 0.0
        val refLow = referenceLow ?: 0.0
        val refHigh = referenceHigh ?: 0.0
        val parsedStatus = when (status?.lowercase(java.util.Locale.ROOT)) {
            "normal" -> BioStatus.NORMAL
            "low" -> BioStatus.LOW
            "high" -> BioStatus.HIGH
            "critical" -> BioStatus.CRITICAL
            else -> {
                if (refLow != 0.0 || refHigh != 0.0) {
                    if (valDouble < refLow) BioStatus.LOW
                    else if (valDouble > refHigh) BioStatus.HIGH
                    else BioStatus.NORMAL
                } else {
                    BioStatus.NORMAL
                }
            }
        }
        return Biomarker(
            name = name,
            value = valDouble,
            unit = unit ?: "",
            referenceLow = refLow,
            referenceHigh = refHigh,
            status = parsedStatus,
            flag = flag
        )
    }

    private fun LabReportAnomalyDto.toDomain(): Anomaly {
        return Anomaly(
            marker = marker,
            finding = finding,
            severity = severity
        )
    }

    private fun LabReport.toEntity(): LabReportEntity {
        return LabReportEntity(
            reportId = reportId,
            fileName = fileName,
            fileSize = fileSize,
            status = status,
            reportDate = reportDate,
            labName = labName,
            summary = summary,
            biomarkers = biomarkers,
            keyFindings = keyFindings,
            recommendations = recommendations,
            anomalies = anomalies,
            timestamp = timestamp
        )
    }

    private fun LabReportEntity.toDomain(): LabReport {
        return LabReport(
            reportId = reportId,
            fileName = fileName,
            fileSize = fileSize,
            status = status,
            reportDate = reportDate,
            labName = labName,
            summary = summary,
            biomarkers = biomarkers,
            keyFindings = keyFindings,
            recommendations = recommendations,
            anomalies = anomalies,
            timestamp = timestamp
        )
    }
}
