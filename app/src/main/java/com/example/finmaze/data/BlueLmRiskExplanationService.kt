package com.example.finmaze.data

import com.example.finmaze.data.remote.BlueLmApi
import com.example.finmaze.data.remote.dto.ChatMessageDto
import com.example.finmaze.data.remote.dto.ChatRequestDto
import com.example.finmaze.domain.BlueLmErrorMapper
import com.example.finmaze.domain.BlueLmException
import com.example.finmaze.domain.RiskExplanationPromptBuilder
import com.example.finmaze.domain.RiskExplanationResponseParser
import com.example.finmaze.domain.RiskExplanationService
import com.example.finmaze.domain.ScenarioContent
import com.example.finmaze.domain.model.RiskExplanation
import com.example.finmaze.domain.model.RiskLevel
import com.example.finmaze.domain.model.UserProfile
import kotlinx.coroutines.delay
import java.io.IOException
import java.util.UUID

class BlueLmRiskExplanationService(private val api: BlueLmApi) : RiskExplanationService {

    override suspend fun explain(
        scenarioId: String,
        optionId: String,
        profile: UserProfile,
    ): Result<RiskExplanation> {
        val scenario = ScenarioContent.byId[scenarioId] ?: return Result.failure(BlueLmException.Unknown)
        val option = scenario.options.find { it.id == optionId } ?: return Result.failure(BlueLmException.Unknown)
        val fallbackAdvice = scenario.fallback[optionId]?.advice.orEmpty()

        val request = ChatRequestDto(
            model = "Doubao-Seed-2.0-pro",
            messages = listOf(
                ChatMessageDto(role = "system", content = RiskExplanationPromptBuilder.SYSTEM_PROMPT),
                ChatMessageDto(
                    role = "user",
                    content = RiskExplanationPromptBuilder.buildUserPrompt(scenarioId, option.text, profile),
                ),
            ),
            businessid = "aigc" + com.example.finmaze.BuildConfig.BLUELM_APP_ID
        )

        return callWithRetry(
            request = request,
            scenarioId = scenarioId,
            riskLevel = option.riskLevel,
            fallbackAdvice = fallbackAdvice,
        )
    }

    private suspend fun callWithRetry(
        request: ChatRequestDto,
        scenarioId: String,
        riskLevel: RiskLevel,
        fallbackAdvice: String,
        rateLimitAttempt: Int = 0,
        useCamelCaseRequestId: Boolean = false,
    ): Result<RiskExplanation> {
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
            return callWithRetry(request, scenarioId, riskLevel, fallbackAdvice, rateLimitAttempt, useCamelCaseRequestId = true)
        }
        if (error == BlueLmException.RateLimited && rateLimitAttempt < RATE_LIMIT_BACKOFF_MS.size) {
            delay(RATE_LIMIT_BACKOFF_MS[rateLimitAttempt])
            return callWithRetry(request, scenarioId, riskLevel, fallbackAdvice, rateLimitAttempt + 1, useCamelCaseRequestId)
        }
        if (error != null) {
            return Result.failure(error)
        }

        val content = body?.choices?.firstOrNull()?.message?.content
            ?: return Result.failure(BlueLmException.Unknown)

        val (explanation, advice) = RiskExplanationResponseParser.parse(content, fallbackAdvice)
        return Result.success(RiskExplanation(scenarioId, riskLevel, explanation, advice))
    }

    companion object {
        private val RATE_LIMIT_BACKOFF_MS = listOf(1_000L, 2_000L)
    }
}
