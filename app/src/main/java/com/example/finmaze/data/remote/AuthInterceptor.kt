package com.example.finmaze.data.remote

import okhttp3.Interceptor
import okhttp3.Response

class AuthInterceptor(private val appKey: String) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request().newBuilder()
            .addHeader("Content-Type", "application/json; charset=utf-8")
            .addHeader("Authorization", "Bearer $appKey")
            .build()
        return chain.proceed(request)
    }
}
