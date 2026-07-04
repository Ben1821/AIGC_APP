package com.example.finmaze.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ChatMessageDto(
    val role: String,
    val content: String,
)

@Serializable
data class ChatRequestDto(
    val model: String,
    val messages: List<ChatMessageDto>,
    val temperature: Double? = null,
    @SerialName("max_tokens") val maxTokens: Int? = null,
    val stream: Boolean? = null,
    val businessid: String
)

@Serializable
data class ChatChoiceDto(
    val index: Int? = null,
    @SerialName("finish_reason") val finishReason: String? = null,
    val message: ChatMessageDto? = null,
)

@Serializable
data class ChatResponseDto(
    val choices: List<ChatChoiceDto>? = null,
    val code: Int? = null,
    val msg: String? = null,
)
