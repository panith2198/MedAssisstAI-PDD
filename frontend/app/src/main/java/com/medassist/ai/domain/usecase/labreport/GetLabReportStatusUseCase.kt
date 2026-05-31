package com.medassist.ai.domain.usecase.labreport

import com.medassist.ai.domain.model.LabReport
import com.medassist.ai.domain.repository.LabReportRepository
import javax.inject.Inject

class GetLabReportStatusUseCase @Inject constructor(
    private val labReportRepository: LabReportRepository
) {
    suspend operator fun invoke(reportId: String): Result<LabReport> {
        return labReportRepository.getReportStatus(reportId)
    }
}
