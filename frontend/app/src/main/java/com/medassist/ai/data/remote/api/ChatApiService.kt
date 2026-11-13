package com.medassist.ai.data.remote.api

import com.medassist.ai.data.remote.dto.chat.*
import com.medassist.ai.data.remote.dto.common.ApiResponseDto
import kotlinx.serialization.json.JsonObject
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.*

interface ChatApiService {
    @POST("api/v1/chat/conversations")
    suspend fun createConversation(
        @Body request: ConversationCreateRequestDto
    ): Response<ApiResponseDto<ConversationCreateResponseDto>>

    @GET("api/v1/chat/conversations")
    suspend fun getConversations(): Response<ApiResponseDto<ConversationListResponseDto>>

    @POST("api/v1/chat/conversations/{conv_id}/messages")
    suspend fun sendMessage(
        @Path("conv_id") conversationId: String,
        @Body request: SendMessageRequestDto
    ): Response<ApiResponseDto<ChatMessageResponseV2Dto>>

    @Streaming
    @Headers("Accept: text/event-stream")
    @POST("api/v1/chat/conversations/{conv_id}/messages")
    suspend fun sendMessageStream(
        @Path("conv_id") conversationId: String,
        @Body request: SendMessageRequestDto
    ): ResponseBody

    @GET("api/v1/chat/conversations/{conv_id}/messages")
    suspend fun getConversationMessages(
        @Path("conv_id") conversationId: String
    ): Response<ApiResponseDto<ConversationMessageHistoryResponseDto>>

    @DELETE("api/v1/chat/conversations/{conv_id}")
    suspend fun deleteConversation(
        @Path("conv_id") conversationId: String
    ): Response<ApiResponseDto<JsonObject>>

    @DELETE("api/v1/chat/conversations/{conv_id}/messages")
    suspend fun clearConversationMessages(
        @Path("conv_id") conversationId: String
    ): Response<ApiResponseDto<JsonObject>>
}
