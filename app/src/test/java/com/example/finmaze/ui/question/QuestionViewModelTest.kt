package com.example.finmaze.ui.question

import com.example.finmaze.domain.AnswerRecord
import com.example.finmaze.domain.BlueLmException
import com.example.finmaze.domain.FinMazeAiService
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
    private val explainResult: Result<ConceptLesson>,
) : FinMazeAiService {
    var callCount = 0
        private set

    override suspend fun explain(partId: String, optionId: String, profile: UserProfile): Result<ConceptLesson> {
        callCount++
        return explainResult
    }

    override suspend fun analyze(answers: List<AnswerRecord>, profile: UserProfile): Result<PersonalityReport> {
        throw UnsupportedOperationException("not used in this test")
    }
}

class QuestionViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val profile = UserProfile(age = 20, occupation = "學生", education = EducationLevel.COLLEGE)

    @Test
    fun `starts loading then becomes Success when the service succeeds`() = runTest {
        val lesson = ConceptLesson(partId = "part1", explanation = "做得好", advice = "保持警觉")
        val service = FakeFinMazeAiService(Result.success(lesson))

        val vm = QuestionViewModel(partId = "part1", optionId = "C", profile = profile, service = service)

        assertEquals(QuestionUiState.Success(lesson), vm.uiState.value)
        assertEquals(1, service.callCount)
    }

    @Test
    fun `becomes Error with the BlueLmException message when the service fails`() = runTest {
        val service = FakeFinMazeAiService(Result.failure(BlueLmException.RateLimited))

        val vm = QuestionViewModel(partId = "part1", optionId = "A", profile = profile, service = service)

        val state = vm.uiState.value
        assertTrue(state is QuestionUiState.Error)
        assertEquals("請求太頻繁,請稍候再試。", (state as QuestionUiState.Error).message)
    }

    @Test
    fun `retry calls the service again`() = runTest {
        val service = FakeFinMazeAiService(Result.failure(BlueLmException.Unknown))
        val vm = QuestionViewModel("part1", "B", profile, service)

        vm.retry()

        assertEquals(2, service.callCount)
    }

    @Test
    fun `useFallback produces Success from QuestionContent fallback copy without calling the service again`() = runTest {
        val service = FakeFinMazeAiService(Result.failure(BlueLmException.QuotaExceeded))
        val vm = QuestionViewModel("part1", "A", profile, service)

        vm.useFallback()

        val state = vm.uiState.value
        assertTrue(state is QuestionUiState.Success)
        val lesson = (state as QuestionUiState.Success).lesson
        assertEquals("part1", lesson.partId)
        assertTrue(lesson.explanation.contains("预收费诈骗"))
        assertEquals(1, service.callCount)
    }
}
