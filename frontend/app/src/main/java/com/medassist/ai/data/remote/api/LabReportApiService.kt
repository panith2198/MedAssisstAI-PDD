package com.medassist.ai.data.remote.api

import kotlinx.serialization.Serializable
import kotlinx.serialization.SerialName
import kotlinx.serialization.json.JsonObject
import com.medassist.ai.data.remote.dto.common.ApiResponseDto
import com.medassist.ai.data.remote.dto.labreport.LabReportStatusDto
import com.medassist.ai.data.remote.dto.labreport.LabReportUploadResponseDto
import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.Response
import retrofit2.http.*

@Serializable
data class LabReportListItemDto(
    val id: Int,
    val uuid: String,
    @SerialName("user_id") val userId: Int,
    @SerialName("file_name") val fileName: String,
    @SerialName("file_type") val fileType: String,
    @SerialName("file_size_bytes") val fileSize: Long,
    @SerialName("report_date") val reportDate: String?,
    @SerialName("lab_name") val labName: String?,
    val summary: String?,
    val status: String,
    @SerialName("created_at") val createdAt: String,
    @SerialName("updated_at") val updatedAt: String
)

@Serializable
data class LabReportListResponseDto(
    val items: List<LabReportListItemDto>,
    val total: Int
)

interface LabReportApiService {
    @Multipart
    @POST("api/v1/lab-reports/upload")
    suspend fun uploadReport(
        @Part file: MultipartBody.Part,
        @Part("report_date") reportDate: RequestBody? = null,
        @Part("notes") notes: RequestBody? = null
    ): Response<ApiResponseDto<LabReportUploadResponseDto>>

    @GET("api/v1/lab-reports/{report_id}/status")
    suspend fun getReportStatus(
        @Path("report_id") reportId: String
    ): Response<ApiResponseDto<LabReportStatusDto>>

    @GET("api/v1/lab-reports")
    suspend fun listReports(
        @Query("page") page: Int,
        @Query("page_size") pageSize: Int
    ): Response<ApiResponseDto<LabReportListResponseDto>>

    @DELETE("api/v1/lab-reports/{report_id}")
    suspend fun deleteReport(
        @Path("report_id") reportId: String
    ): Response<ApiResponseDto<JsonObject>>
}
