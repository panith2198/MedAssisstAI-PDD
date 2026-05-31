package com.medassist.ai.data.remote.interceptor

import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.Json
import com.medassist.ai.data.local.preferences.TokenManager
import com.medassist.ai.data.remote.dto.auth.TokenRefreshRequestDto
import com.medassist.ai.data.remote.dto.auth.TokenRefreshResponseDto
import com.medassist.ai.data.remote.dto.common.ApiResponseDto
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import javax.inject.Inject
import javax.inject.Provider
import javax.inject.Named
import kotlinx.coroutines.channels.Channel

class TokenRefreshInterceptor @Inject constructor(
    private val tokenManagerProvider: Provider<TokenManager>,
    @Named("refreshClient") private val refreshClient: OkHttpClient
) : Interceptor {
    private val json = Json { ignoreUnknownKeys = true }
    private val mediaType = "application/json; charset=utf-8".toMediaType()

    companion object {
        private val mutex = Mutex()
        // Shared channel to notify the app of logout events
        val logoutChannel = Channel<Unit>(Channel.BUFFERED)
    }

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val response = chain.proceed(request)

        val path = request.url.encodedPath
        // Do not intercept refresh or login endpoints to prevent recursive 401 loops
        if (response.code == 401 && !path.contains("/auth/refresh") && !path.contains("/auth/login")) {
            return runBlocking {
                mutex.withLock {
                    val tokenManager = tokenManagerProvider.get()
                    val currentToken = tokenManager.getAccessToken()
                    val refreshToken = tokenManager.getRefreshToken()

                    if (!refreshToken.isNullOrEmpty()) {
                        // Double check if another thread refreshed the token
                        val latestToken = tokenManager.getAccessToken()
                        if (latestToken != currentToken && !latestToken.isNullOrEmpty()) {
                            response.close()
                            val retriedRequest = request.newBuilder()
                                .header("Authorization", "Bearer $latestToken")
                                .build()
                            return@runBlocking chain.proceed(retriedRequest)
                        }

                        response.close()

                        // Call /auth/refresh synchronously using refreshClient
                        val originalUrl = request.url
                        val refreshUrl = HttpUrl.Builder()
                            .scheme(originalUrl.scheme)
                            .host(originalUrl.host)
                            .port(originalUrl.port)
                            .addPathSegment("api")
                            .addPathSegment("v1")
                            .addPathSegment("auth")
                            .addPathSegment("refresh")
                            .build()

                        val refreshPayload = json.encodeToString(TokenRefreshRequestDto.serializer(), TokenRefreshRequestDto(refreshToken))
                        val refreshBody = refreshPayload.toRequestBody(mediaType)

                        val refreshRequest = Request.Builder()
                            .url(refreshUrl)
                            .post(refreshBody)
                            .build()

                        try {
                            val refreshResponse = refreshClient.newCall(refreshRequest).execute()
                            if (refreshResponse.isSuccessful) {
                                val bodyJson = refreshResponse.body?.string()
                                val bodyDto = bodyJson?.let {
                                    val serializer = ApiResponseDto.serializer(TokenRefreshResponseDto.serializer())
                                    json.decodeFromString(serializer, it)
                                }
                                if (bodyDto != null && bodyDto.success && bodyDto.data != null) {
                                    val data = bodyDto.data
                                    tokenManager.saveAccessToken(data.accessToken)
                                    val retriedRequest = request.newBuilder()
                                        .header("Authorization", "Bearer ${data.accessToken}")
                                        .build()
                                    return@runBlocking chain.proceed(retriedRequest)
                                }
                            }
                            
                            // If we reach here, refresh failed (e.g. 401 again)
                            tokenManager.clearTokens()
                            logoutChannel.trySend(Unit)
                        } catch (e: Exception) {
                            tokenManager.clearTokens()
                            logoutChannel.trySend(Unit)
                        }
                    }
                }
                response
            }
        }
        return response
    }
}
