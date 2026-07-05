package com.example.finmaze.ui.analysis

import com.example.finmaze.domain.AnswerRecord
import com.example.finmaze.domain.BlueLmException
import com.example.finmaze.domain.FinMazeAiService
import com.example.finmaze.domain.PersonalityFallback
import com.example.finmaze.domain.model.ConceptLesson
import com.example.finmaze.domain.model.EducationLevel
import com.example.finmaze.domain.model.PersonalityReport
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

private class FakeFinMazeAiService(
    private val analyzeResult: Result<PersonalityReport>,
) : FinMazeAiService {
    var callCount = 0
        private set

    override suspend fun explain(partId: String, optionId: String, profile: UserProfile): Result<ConceptLesson> {
        throw UnsupportedOperationException("not used in this test")
    }

    override suspend fun analyze(answers: List<AnswerRecord>, profile: UserProfile): Result<PersonalityReport> {
        callCount++
        return analyzeResult
    }
}

class AnalysisViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val profile = UserProfile(age = 20, occupation = "學生", education = EducationLevel.COLLEGE)
    private val answers = listOf(
        AnswerRecord("part1", "C"),
        AnswerRecord("part2", "C"),
        AnswerRecord("part3", "C"),
    )

    @Test
    fun `starts loading then becomes Success when the service succeeds`() = runTest {
        val report = PersonalityReport(personality = "你是守护者", knowledgeAdvice = "持续查证")
        val service = FakeFinMazeAiService(Result.success(report))

        val vm = AnalysisViewModel(answers = answers, profile = profile, service = service)

        assertEquals(AnalysisUiState.Success(report), vm.uiState.value)
        assertEquals(1, service.callCount)
    }

    @Test
    fun `becomes Error with the BlueLmException message when the service fails`() = runTest {
        val service = FakeFinMazeAiService(Result.failure(BlueLmException.QuotaExceeded))

        val vm = AnalysisViewModel(answers = answers, profile = profile, service = service)

        val state = vm.uiState.value
        assertTrue(state is AnalysisUiState.Error)
        assertEquals("今日 AI 用量已達上限,請明日再試,或查看基本說明。", (state as AnalysisUiState.Error).message)
    }

    @Test
    fun `retry calls the service again`() = runTest {
        val service = FakeFinMazeAiService(Result.failure(BlueLmException.Unknown))
        val vm = AnalysisViewModel(answers, profile, service)

        vm.retry()

        assertEquals(2, service.callCount)
    }

    @Test
    fun `useFallback produces Success from the shared PersonalityFallback copy without calling the service again`() = runTest {
        val service = FakeFinMazeAiService(Result.failure(BlueLmException.NoPermission))
        val vm = AnalysisViewModel(answers, profile, service)

        vm.useFallback()

        val state = vm.uiState.value
        assertTrue(state is AnalysisUiState.Success)
        val report = (state as AnalysisUiState.Success).report
        assertEquals(PersonalityFallback.PERSONALITY, report.personality)
        assertEquals(PersonalityFallback.ADVICE, report.knowledgeAdvice)
        assertEquals(1, service.callCount)
    }
}
