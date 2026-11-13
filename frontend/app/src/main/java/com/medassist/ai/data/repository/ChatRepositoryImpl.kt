package com.medassist.ai.data.repository

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonPrimitive
import com.medassist.ai.BuildConfig
import com.medassist.ai.data.local.db.dao.ConversationDao
import com.medassist.ai.data.local.db.entity.ConversationEntity
import com.medassist.ai.data.remote.api.ChatApiService
import com.medassist.ai.data.remote.dto.chat.ConversationCreateRequestDto
import com.medassist.ai.data.remote.dto.chat.SendMessageRequestDto
import com.medassist.ai.domain.model.Conversation
import com.medassist.ai.domain.model.Message
import com.medassist.ai.domain.model.MessageSource
import com.medassist.ai.domain.repository.ChatRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import retrofit2.Response
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.sse.EventSource
import okhttp3.sse.EventSourceListener
import okhttp3.sse.EventSources
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ChatRepositoryImpl @Inject constructor(
    private val apiService: ChatApiService,
    private val localDao: ConversationDao,
    private val okHttpClient: OkHttpClient
) : ChatRepository {

    private val json = Json { ignoreUnknownKeys = true }

    override suspend fun createConversation(
        contextType: String,
        referenceId: String?,
        title: String?
    ): Result<String> {
        return try {
            val response = apiService.createConversation(
                ConversationCreateRequestDto(
                    contextType = contextType,
                    referenceId = referenceId,
                    title = title
                )
            )
            if (!response.isSuccessful) {
                return Result.failure(Exception("Failed to create conversation with status code ${response.code()}"))
            }
            val body = response.body() ?: return Result.failure(Exception("Empty response body from create conversation API"))
            if (!body.success) {
                return Result.failure(Exception(body.message))
            }
            val data = body.data ?: return Result.failure(Exception("No conversation data payload returned"))
            
            // Cache conversation locally
            val entity = ConversationEntity(
                conversationId = data.conversationId,
                contextType = contextType,
                referenceId = referenceId,
                title = title ?: "Chat Session",
                messageCount = 0,
                isArchived = false,
                createdAt = data.createdAt,
                updatedAt = data.createdAt
            )
            localDao.insertConversation(entity)
            Result.success(data.conversationId)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun sendMessage(
        conversationId: String,
        content: String,
        language: String
    ): Result<Message> {
        return try {
            val request = SendMessageRequestDto(content, language)
            val response = apiService.sendMessage(conversationId, request)
            if (!response.isSuccessful) {
                return Result.failure(Exception("Send message failed with status code ${response.code()}"))
            }
            val body = response.body() ?: return Result.failure(Exception("Empty response body from sendMessage API"))
            if (!body.success) {
                return Result.failure(Exception(body.message))
            }
            val data = body.data ?: return Result.failure(Exception("No message data returned"))
            
            val domainMessage = Message(
                messageId = data.messageId,
                role = data.role,
                content = data.content,
                language = language,
                createdAt = System.currentTimeMillis(),
                sources = data.sources.map { MessageSource(it.title, it.chunkId) }
            )

            // Update conversation count/update time locally if cached
            val cached = localDao.getConversationById(conversationId)
            if (cached != null) {
                localDao.insertConversation(
                    cached.copy(
                        messageCount = cached.messageCount + 2,
                        updatedAt = System.currentTimeMillis().toString()
                    )
                )
            }

            Result.success(domainMessage)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override fun sendMessageStream(
        conversationId: String,
        content: String,
        language: String
    ): Flow<String> = callbackFlow {
        val requestBody = json.encodeToString(SendMessageRequestDto.serializer(), SendMessageRequestDto(content, language))
            .toRequestBody("application/json; charset=utf-8".toMediaType())

        val request = Request.Builder()
            .url(BuildConfig.BASE_URL + "api/v1/chat/conversations/$conversationId/messages")
            .post(requestBody)
            .header("Accept", "text/event-stream")
            .build()

        val listener = object : EventSourceListener() {
            override fun onEvent(eventSource: EventSource, id: String?, type: String?, data: String) {
                if (data.isNotEmpty()) {
                    try {
                        val jsonObject = json.parseToJsonElement(data) as? JsonObject
                        val token = jsonObject?.get("content")?.jsonPrimitive?.content
                        if (token != null) {
                            trySend(token)
                        }
                    } catch (e: Exception) {
                        // ignore malformed lines
                    }
                }
            }

            override fun onFailure(eventSource: EventSource, t: Throwable?, response: okhttp3.Response?) {
                close(t ?: Exception("SSE streaming failed"))
            }

            override fun onClosed(eventSource: EventSource) {
                close()
            }
        }

        val eventSource = EventSources.createFactory(okHttpClient).newEventSource(request, listener)

        awaitClose {
            eventSource.cancel()
            kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
                val cached = localDao.getConversationById(conversationId)
                if (cached != null) {
                    localDao.insertConversation(
                        cached.copy(
                            messageCount = cached.messageCount + 2,
                            updatedAt = System.currentTimeMillis().toString()
                        )
                    )
                }
            }
        }
    }

    override suspend fun getMessages(conversationId: String): Result<List<Message>> {
        return try {
            val response = apiService.getConversationMessages(conversationId)
            if (!response.isSuccessful) {
                return Result.failure(Exception("Failed to get messages with status code ${response.code()}"))
            }
            val body = response.body() ?: return Result.failure(Exception("Empty response body from get messages API"))
            if (!body.success) {
                return Result.failure(Exception(body.message))
            }
            val data = body.data ?: return Result.failure(Exception("No messages history returned"))
            
            val domainMessages = data.messages.map { dto ->
                Message(
                    messageId = dto.messageId,
                    role = dto.role,
                    content = dto.content,
                    language = dto.language,
                    createdAt = try { dto.createdAt.toLong() } catch(e: Exception) { System.currentTimeMillis() },
                    sources = emptyList()
                )
            }
            Result.success(domainMessages)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    @Suppress("UNUSED_PARAMETER")
    override suspend fun getConversations(page: Int, pageSize: Int): Result<List<Conversation>> {
        return try {
            val response = apiService.getConversations()
            if (!response.isSuccessful) {
                return Result.failure(Exception("Failed to get conversations with status code ${response.code()}"))
            }
            val body = response.body() ?: return Result.failure(Exception("Empty response body from conversations API"))
            if (!body.success) {
                return Result.failure(Exception(body.message))
            }
            val data = body.data ?: return Result.failure(Exception("No conversations returned"))
            val conversations = data.conversations.map { item ->
                Conversation(
                    conversationId = item.conversationId,
                    contextType = item.contextType,
                    referenceId = item.referenceId?.toString(),
                    title = item.title,
                    messageCount = item.messageCount,
                    isArchived = false,
                    createdAt = item.createdAt,
                    updatedAt = item.updatedAt
                )
            }
            localDao.replaceAll(conversations.map { it.toEntity() })
            Result.success(conversations)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun deleteConversation(conversationId: String): Result<Unit> {
        return try {
            val response = apiService.deleteConversation(conversationId)
            if (!response.isSuccessful) {
                return Result.failure(Exception("Failed to delete conversation with status code ${response.code()}"))
            }
            val body = response.body()
                ?: return Result.failure(Exception("Empty response body from delete conversation API"))
            if (!body.success) {
                return Result.failure(Exception(body.message))
            }
            localDao.deleteConversationById(conversationId)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun clearConversationMessages(conversationId: String): Result<Unit> {
        return try {
            val response = apiService.clearConversationMessages(conversationId)
            if (!response.isSuccessful) {
                return Result.failure(Exception("Failed to clear conversation with status code ${response.code()}"))
            }
            val body = response.body()
                ?: return Result.failure(Exception("Empty response body from clear conversation API"))
            if (!body.success) {
                return Result.failure(Exception(body.message))
            }
            val cached = localDao.getConversationById(conversationId)
            if (cached != null) {
                localDao.insertConversation(
                    cached.copy(
                        messageCount = 0,
                        updatedAt = System.currentTimeMillis().toString()
                    )
                )
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override fun getConversationsFlow(): Flow<List<Conversation>> {
        return localDao.getAllConversationsFlow().map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override suspend fun restoreConversation(conversation: Conversation): Result<Unit> {
        return try {
            localDao.insertConversation(conversation.toEntity())
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun Conversation.toEntity(): ConversationEntity {
        return ConversationEntity(
            conversationId = conversationId,
            contextType = contextType,
            referenceId = referenceId,
            title = title,
            messageCount = messageCount,
            isArchived = isArchived,
            createdAt = createdAt,
            updatedAt = updatedAt
        )
    }


    private fun ConversationEntity.toDomain(): Conversation {
        return Conversation(
            conversationId = conversationId,
            contextType = contextType,
            referenceId = referenceId,
            title = title,
            messageCount = messageCount,
            isArchived = isArchived,
            createdAt = createdAt,
            updatedAt = updatedAt
        )
    }
}
