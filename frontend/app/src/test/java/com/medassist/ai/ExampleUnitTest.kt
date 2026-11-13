package com.medassist.ai

import com.medassist.ai.data.remote.dto.chat.ConversationListResponseDto
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import org.junit.Test

import org.junit.Assert.*

/**
 * Example local unit test, which will execute on the development machine (host).
 *
 * See [testing documentation](http://d.android.com/tools/testing).
 */
class ExampleUnitTest {
    @Test
    fun addition_isCorrect() {
        assertEquals(4, 2 + 2)
    }

    @Test
    fun conversationListApiContractUsesServerFields() {
        val response = Json { ignoreUnknownKeys = true }.decodeFromString<ConversationListResponseDto>(
            """{"conversations":[{"conversation_id":"conv-123","title":"Web consultation","context_type":"general","reference_id":null,"message_count":4,"created_at":"2026-11-13T10:00:00","updated_at":"2026-11-13T10:05:00"}]}"""
        )

        assertEquals(1, response.conversations.size)
        assertEquals("conv-123", response.conversations.single().conversationId)
        assertEquals("Web consultation", response.conversations.single().title)
        assertEquals(4, response.conversations.single().messageCount)
        assertEquals("2026-11-13T10:05:00", response.conversations.single().updatedAt)
    }
}
