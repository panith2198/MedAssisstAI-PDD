package com.medassist.ai.data.local.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.medassist.ai.data.local.db.entity.LabReportEntity

@Dao
interface LabReportDao {
    @Query("SELECT * FROM lab_reports ORDER BY timestamp DESC")
    suspend fun getAllReports(): List<LabReportEntity>

    @Query("SELECT * FROM lab_reports WHERE reportId = :reportId")
    suspend fun getReportById(reportId: String): LabReportEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReport(report: LabReportEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReports(reports: List<LabReportEntity>)

    @Query("DELETE FROM lab_reports WHERE reportId = :reportId")
    suspend fun deleteReportById(reportId: String)

    @Query("DELETE FROM lab_reports")
    suspend fun clearAll()

    @Query("SELECT * FROM lab_reports ORDER BY timestamp DESC")
    fun getAllReportsFlow(): kotlinx.coroutines.flow.Flow<List<LabReportEntity>>

    @Transaction
    suspend fun replaceAll(reports: List<LabReportEntity>) {
        clearAll()
        if (reports.isNotEmpty()) insertReports(reports)
    }
}
