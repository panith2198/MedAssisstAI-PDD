package com.medassist.ai.data.local.db.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "conversations")
data class ConversationEntity(
    @PrimaryKey val conversationId: String,
    val contextType: String,
    val referenceId: String?,
    val title: String?,
    val messageCount: Int,
    val isArchived: Boolean,
    val createdAt: String,
    val updatedAt: String
)
