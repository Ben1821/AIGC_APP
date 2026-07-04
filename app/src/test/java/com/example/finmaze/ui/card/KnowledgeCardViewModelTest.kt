package com.example.finmaze.ui.card

import com.example.finmaze.domain.BlueLmException
import com.example.finmaze.domain.RiskExplanationService
import com.example.finmaze.domain.model.AgeGroup
import com.example.finmaze.domain.model.FinanceLevel
import com.example.finmaze.domain.model.RiskExplanation
import com.example.finmaze.domain.model.RiskLevel
import com.example.finmaze.domain.model.UserProfile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TestWatcher
import org.junit.runner.Description

@OptIn(ExperimentalCoroutinesApi::class)
class MainDispatcherRule(
    private val dispatcher: TestDispatcher = UnconfinedTestDispatcher(),
) : TestWatcher() {
    override fun starting(description: Description) {
        Dispatchers.setMain(dispatcher)
    }

    override fun finished(description: Description) {
        Dispatchers.resetMain()
    }
}

private class FakeRiskExplanationService(
    private val result: Result<RiskExplanation>,
) : RiskExplanationService {
    var callCount = 0
        private set

    override suspend fun explain(scenarioId: String, optionId: String, profile: UserProfile): Result<RiskExplanation> {
        callCount++
        return result
    }
}

class KnowledgeCardViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val profile = UserProfile(AgeGroup.UNDERGRADUATE, FinanceLevel.BEGINNER)

    @Test
    fun `starts loading then becomes Success when the service succeeds`() = runTest {
        val explanation = RiskExplanation(
            scenarioId = "scenario_night_market_job_scam",
            riskLevel = RiskLevel.SAFE,
            explanation = "做得好",
            advice = "保持警觉",
        )
        val service = FakeRiskExplanationService(Result.success(explanation))

        val vm = KnowledgeCardViewModel(
            scenarioId = "scenario_night_market_job_scam",
            optionId = "opt_verify_official",
            profile = profile,
            service = service,
        )

        assertEquals(CardUiState.Success(explanation), vm.uiState.value)
        assertEquals(1, service.callCount)
    }

    @Test
    fun `becomes Error with the BlueLmException message when the service fails`() = runTest {
        val service = FakeRiskExplanationService(Result.failure(BlueLmException.RateLimited))

        val vm = KnowledgeCardViewModel(
            scenarioId = "scenario_night_market_job_scam",
            optionId = "opt_pay_deposit",
            profile = profile,
            service = service,
        )

        val state = vm.uiState.value
        assertTrue(state is CardUiState.Error)
        assertEquals("請求太頻繁,請稍候再試。", (state as CardUiState.Error).message)
    }

    @Test
    fun `retry calls the service again`() = runTest {
        val service = FakeRiskExplanationService(Result.failure(BlueLmException.Unknown))
        val vm = KnowledgeCardViewModel("scenario_night_market_job_scam", "opt_ignore", profile, service)

        vm.retry()

        assertEquals(2, service.callCount)
    }

    @Test
    fun `useFallback produces Success from ScenarioContent fallback copy without calling the service again`() = runTest {
        val service = FakeRiskExplanationService(Result.failure(BlueLmException.QuotaExceeded))
        val vm = KnowledgeCardViewModel("scenario_night_market_job_scam", "opt_pay_deposit", profile, service)

        vm.useFallback()

        val state = vm.uiState.value
        assertTrue(state is CardUiState.Success)
        val explanation = (state as CardUiState.Success).explanation
        assertEquals(RiskLevel.HIGH, explanation.riskLevel)
        assertTrue(explanation.explanation.contains("预收费诈骗"))
        assertEquals(1, service.callCount)
    }
}
