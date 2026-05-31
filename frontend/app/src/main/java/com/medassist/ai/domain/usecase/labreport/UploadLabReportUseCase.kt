package com.medassist.ai.domain.usecase.labreport

import com.medassist.ai.domain.repository.LabReportRepository
import javax.inject.Inject

class UploadLabReportUseCase @Inject constructor(
    private val labReportRepository: LabReportRepository
) {
    suspend operator fun invoke(
        fileBytes: ByteArray,
        fileName: String,
        reportDate: String?,
        notes: String?
    ): Result<String> {
        return labReportRepository.uploadReport(fileBytes, fileName, reportDate, notes)
    }
}
