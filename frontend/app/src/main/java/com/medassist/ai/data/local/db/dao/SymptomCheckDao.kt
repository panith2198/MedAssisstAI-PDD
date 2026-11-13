package com.medassist.ai.data.local.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.medassist.ai.data.local.db.entity.SymptomCheckEntity

@Dao
interface SymptomCheckDao {
    @Query("SELECT * FROM symptom_checks ORDER BY timestamp DESC")
    suspend fun getAllChecks(): List<SymptomCheckEntity>

    @Query("SELECT * FROM symptom_checks WHERE checkId = :checkId")
    suspend fun getCheckById(checkId: String): SymptomCheckEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCheck(check: SymptomCheckEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChecks(checks: List<SymptomCheckEntity>)

    @Query("DELETE FROM symptom_checks WHERE checkId = :checkId")
    suspend fun deleteCheckById(checkId: String)

    @Query("""
        SELECT symptom_checks.* FROM symptom_checks 
        JOIN symptom_checks_fts ON symptom_checks.rowid = symptom_checks_fts.rowid 
        WHERE symptom_checks_fts MATCH :query
        ORDER BY symptom_checks.timestamp DESC
    """)
    suspend fun searchSymptomChecks(query: String): List<SymptomCheckEntity>

    @Query("""
        SELECT symptom_checks.* FROM symptom_checks 
        JOIN symptom_checks_fts ON symptom_checks.rowid = symptom_checks_fts.rowid 
        WHERE symptom_checks_fts MATCH :query
        ORDER BY symptom_checks.timestamp DESC
    """)
    fun searchSymptomChecksFlow(query: String): kotlinx.coroutines.flow.Flow<List<SymptomCheckEntity>>

    @Query("SELECT * FROM symptom_checks ORDER BY timestamp DESC")
    fun getAllChecksFlow(): kotlinx.coroutines.flow.Flow<List<SymptomCheckEntity>>

    @Query("DELETE FROM symptom_checks")
    suspend fun clearAll()

    @Transaction
    suspend fun replaceAll(checks: List<SymptomCheckEntity>) {
        clearAll()
        if (checks.isNotEmpty()) insertChecks(checks)
    }
}
