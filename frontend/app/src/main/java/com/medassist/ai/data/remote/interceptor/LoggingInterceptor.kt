package com.medassist.ai.data.remote.interceptor

import android.util.Log
import okhttp3.Interceptor
import okhttp3.Response

class LoggingInterceptor : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val t1 = System.nanoTime()
        Log.d("MedAssistNetwork", "Sending request ${request.method} ${request.url}")

        val response = chain.proceed(request)
        val t2 = System.nanoTime()
        Log.d(
            "MedAssistNetwork",
            "Received response for ${request.url} in ${((t2 - t1) / 1e6).toInt()}ms with status ${response.code}"
        )

        return response
    }
}
