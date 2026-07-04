package com.example.finmaze.data.remote

import com.example.finmaze.data.remote.dto.ChatRequestDto
import com.example.finmaze.data.remote.dto.ChatResponseDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.QueryMap

interface BlueLmApi {
    @POST("chat/completions")
    suspend fun chatCompletions(
        @QueryMap params: Map<String, String>,
        @Body body: ChatRequestDto,
    ): Response<ChatResponseDto>
}
