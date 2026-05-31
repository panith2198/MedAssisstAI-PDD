package com.medassist.ai.data.local.db

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.medassist.ai.data.local.db.dao.ConversationDao
import com.medassist.ai.data.local.db.dao.LabReportDao
import com.medassist.ai.data.local.db.dao.SymptomCheckDao
import com.medassist.ai.data.local.db.entity.ConversationEntity
import com.medassist.ai.data.local.db.entity.LabReportEntity
import com.medassist.ai.data.local.db.entity.SymptomCheckEntity
import com.medassist.ai.data.local.db.entity.SymptomCheckFtsEntity

@Database(
    entities = [
        SymptomCheckEntity::class,
        LabReportEntity::class,
        ConversationEntity::class,
        SymptomCheckFtsEntity::class
    ],
    version = 1,
    exportSchema = true
)
@TypeConverters(RoomConverters::class)
abstract class MedAssistDatabase : RoomDatabase() {
    abstract fun symptomCheckDao(): SymptomCheckDao
    abstract fun labReportDao(): LabReportDao
    abstract fun conversationDao(): ConversationDao
}
