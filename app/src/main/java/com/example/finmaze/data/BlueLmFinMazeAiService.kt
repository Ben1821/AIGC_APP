package com.example.finmaze.data

import com.example.finmaze.BuildConfig
import com.example.finmaze.data.remote.BlueLmApi
import com.example.finmaze.data.remote.dto.ChatMessageDto
import com.example.finmaze.data.remote.dto.ChatRequestDto
import com.example.finmaze.domain.AnswerRecord
import com.example.finmaze.domain.AnswerSummary
import com.example.finmaze.domain.BlueLmErrorMapper
import com.example.finmaze.domain.BlueLmException
import com.example.finmaze.domain.ConceptLessonPromptBuilder
import com.example.finmaze.domain.ConceptLessonResponseParser
import com.example.finmaze.domain.FinMazeAiService
import com.example.finmaze.domain.PersonalityFallback
import com.example.finmaze.domain.PersonalityPromptBuilder
import com.example.finmaze.domain.PersonalityResponseParser
import com.example.finmaze.domain.QuestionContent
import com.example.finmaze.domain.model.ConceptLesson
import com.example.finmaze.domain.model.PersonalityReport
import com.example.finmaze.domain.model.UserProfile
import kotlinx.coroutines.delay
import java.io.IOException
import java.util.UUID

class BlueLmFinMazeAiService(private val api: BlueLmApi) : FinMazeAiService {

    override suspend fun explain(
        partId: String,
        optionId: String,
        profile: UserProfile,
    ): Result<ConceptLesson> {
        val entry = QuestionContent.byQuestionId[partId] ?: return Result.failure(BlueLmException.Unknown)
        val option = entry.options.find { it.id == optionId } ?: return Result.failure(BlueLmException.Unknown)
        val fallbackAdvice = entry.fallback[optionId]?.advice.orEmpty()

        val request = ChatRequestDto(
            model = "Doubao-Seed-2.0-pro",
            messages = listOf(
                ChatMessageDto(role = "system", content = ConceptLessonPromptBuilder.SYSTEM_PROMPT),
                ChatMessageDto(
                    role = "user",
                    content = ConceptLessonPromptBuilder.buildUserPrompt(entry.scenarioLabel, option.text, profile),
                ),
            ),
            businessid = "aigc" + BuildConfig.BLUELM_APP_ID,
        )

        return callWithRetry(request) { content ->
            val (explanation, advice) = ConceptLessonResponseParser.parse(content, fallbackAdvice)
            ConceptLesson(partId = partId, explanation = explanation, advice = advice)
        }
    }

    override suspend fun analyze(
        answers: List<AnswerRecord>,
        profile: UserProfile,
    ): Result<PersonalityReport> {
        val summaries = mutableListOf<AnswerSummary>()
        for (answer in answers) {
            val entry = QuestionContent.byQuestionId[answer.partId] ?: return Result.failure(BlueLmException.Unknown)
            val option = entry.options.find { it.id == answer.optionId } ?: return Result.failure(BlueLmException.Unknown)
            summaries.add(AnswerSummary(scenarioLabel = entry.scenarioLabel, optionText = option.text))
        }

        val request = ChatRequestDto(
            model = "Doubao-Seed-2.0-pro",
            messages = listOf(
                ChatMessageDto(role = "system", content = PersonalityPromptBuilder.SYSTEM_PROMPT),
                ChatMessageDto(
                    role = "user",
                    content = PersonalityPromptBuilder.buildUserPrompt(profile, summaries),
                ),
            ),
            temperature = 0.7,
            maxTokens = 1536,
            businessid = "aigc" + BuildConfig.BLUELM_APP_ID,
        )

        return callWithRetry(request) { content ->
            val (personality, advice) = PersonalityResponseParser.parse(
                content,
                defaultPersonality = PersonalityFallback.PERSONALITY,
                defaultAdvice = PersonalityFallback.ADVICE,
            )
            PersonalityReport(personality = personality, knowledgeAdvice = advice)
        }
    }

    private suspend fun <T> callWithRetry(
        request: ChatRequestDto,
        rateLimitAttempt: Int = 0,
        useCamelCaseRequestId: Boolean = false,
        onSuccess: (String) -> T,
    ): Result<T> {
        val requestId = UUID.randomUUID().toString()
        val params = if (useCamelCaseRequestId) {
            mapOf("requestId" to requestId)
        } else {
            mapOf("request_id" to requestId)
        }

        val response = try {
            api.chatCompletions(params, request)
        } catch (e: IOException) {
            return Result.failure(BlueLmException.Network(e))
        }

        val body = response.body()
        val error = BlueLmErrorMapper.mapCode(body?.code, body?.msg, response.code())

        if (error == BlueLmException.ParamError && !useCamelCaseRequestId) {
            return callWithRetry(request, rateLimitAttempt, useCamelCaseRequestId = true, onSuccess = onSuccess)
        }
        if (error == BlueLmException.RateLimited && rateLimitAttempt < RATE_LIMIT_BACKOFF_MS.size) {
            delay(RATE_LIMIT_BACKOFF_MS[rateLimitAttempt])
            return callWithRetry(request, rateLimitAttempt + 1, useCamelCaseRequestId, onSuccess)
        }
        if (error != null) {
            return Result.failure(error)
        }

        val content = body?.choices?.firstOrNull()?.message?.content
            ?: return Result.failure(BlueLmException.Unknown)

        return Result.success(onSuccess(content))
    }

    companion object {
        private val RATE_LIMIT_BACKOFF_MS = listOf(1_000L, 2_000L)
    }
}
