package com.madovygabor.maturimate.features.learning.presentation

import com.madovygabor.maturimate.core.domain.error.OperationResult
import com.madovygabor.maturimate.core.presentation.utils.UiText
import com.madovygabor.maturimate.core.presentation.utils.snackbar.SnackbarController
import com.madovygabor.maturimate.core.presentation.utils.snackbar.SnackbarKind
import com.madovygabor.maturimate.features.learning.domain.Answer
import com.madovygabor.maturimate.features.learning.domain.AnswerResult
import com.madovygabor.maturimate.features.learning.domain.LearningError
import com.madovygabor.maturimate.features.learning.domain.RoundEntry
import com.madovygabor.maturimate.features.learning.domain.RoundKind
import com.madovygabor.maturimate.features.learning.domain.RoundSource
import com.madovygabor.maturimate.features.learning.domain.RoundStart
import com.madovygabor.maturimate.features.learning.domain.model.Attempt
import com.madovygabor.maturimate.features.learning.domain.model.AttemptStatus
import com.madovygabor.maturimate.features.learning.domain.model.KeySlot
import com.madovygabor.maturimate.features.learning.domain.model.OptionRole
import com.madovygabor.maturimate.features.learning.domain.model.Task
import com.madovygabor.maturimate.features.learning.domain.model.TaskFormat
import com.madovygabor.maturimate.features.learning.domain.model.TaskOption
import com.madovygabor.maturimate.features.learning.domain.model.UnitProgressStatus
import com.madovygabor.maturimate.testutil.awaitCondition
import com.madovygabor.maturimate.testutil.awaitFirst
import com.madovygabor.maturimate.testutil.runOnMain
import kotlinx.coroutines.CompletableDeferred
import maturimate.shared.generated.resources.Res
import maturimate.shared.generated.resources.test_save_error
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

class TestSessionViewModelResultTest : TestSessionViewModelTestBase() {

    @Test
    fun theEndOfTheRoundShowsHowEveryTaskWent() = runOnMain {
        val viewModel = session(50)
        viewModel.ready()
        viewModel.solve(); viewModel.checkAndNext()          // right
        viewModel.solveWrongly(); viewModel.checkAndNext()   // wrong
        viewModel.solve(); viewModel.check()
        assertTrue(viewModel.current.isLast)

        viewModel.next()

        val result = viewModel.state.value
        assertIs<TestUiState.Result>(result)
        assertEquals(3, result.total)
        assertEquals(2, result.correctCount)
        assertEquals(listOf(true, false, true), result.entries.map { it.correct })
        // one task was wrong, so the round is not passed
        assertFalse(result.passed)
    }

    @Test
    fun aRoundThatIsNotPassedDoesNotMarkTheUnitDone() = runOnMain {
        val viewModel = session(50)
        viewModel.ready()
        repeat(3) { viewModel.solveWrongly(); viewModel.checkAndNext() }

        val result = viewModel.state.value
        assertIs<TestUiState.Result>(result)
        assertFalse(result.passed)
        awaitCondition { (progress.attemptsOfUnit(50) as OperationResult.Success).data.singleOrNull()?.status == AttemptStatus.FINISHED }
        assertEquals(listOf(UnitProgressStatus.IN_PROGRESS), (progress.unitProgress() as OperationResult.Success).data.map { it.status })
    }

    @Test
    fun aFinishedRoundIsRecordedAndTheUnitIsDone() = runOnMain {
        val viewModel = session(51)
        viewModel.ready()
        repeat(4) { viewModel.solve(); viewModel.checkAndNext() }
        assertIs<TestUiState.Result>(viewModel.state.value)

        awaitCondition {
            progress.unitProgress().let { it is OperationResult.Success && it.data.singleOrNull()?.status == UnitProgressStatus.COMPLETED }
        }

        val attempt = (progress.attemptsOfUnit(51) as OperationResult.Success).data.single()
        assertEquals(AttemptStatus.FINISHED, attempt.status)
        // ordering 1, matching 2, gaps from a list 2 and typed gaps 2
        assertEquals(7, attempt.earnedPoints)
        assertEquals(7, attempt.maxPoints)
        assertEquals(4, (progress.answersOfAttempt(attempt.id) as OperationResult.Success).data.size)
        assertEquals(UnitProgressStatus.COMPLETED, (progress.unitProgress() as OperationResult.Success).data.single().status)
        assertEquals(1, (progress.taskProgress(110) as OperationResult.Success).data!!.timesCorrect)
    }

    @Test
    fun leavingInTheMiddleAbandonsTheAttemptAndKeepsTheAnswers() = runOnMain {
        val viewModel = session(51)
        viewModel.ready()
        viewModel.solve(); viewModel.checkAndNext()

        viewModel.leave()

        awaitCondition { (progress.attemptsOfUnit(51) as OperationResult.Success<List<Attempt>, LearningError>).data.single().status == AttemptStatus.ABANDONED }
        val attempt = (progress.attemptsOfUnit(51) as OperationResult.Success).data.single()
        assertEquals(1, (progress.answersOfAttempt(attempt.id) as OperationResult.Success).data.size)
        // the unit was opened, and is not done
        assertEquals(listOf(UnitProgressStatus.IN_PROGRESS), (progress.unitProgress() as OperationResult.Success).data.map { it.status })
    }

    @Test
    fun againStartsANewRound() = runOnMain {
        val viewModel = session(51)
        viewModel.ready()
        repeat(4) { viewModel.solve(); viewModel.checkAndNext() }
        assertIs<TestUiState.Result>(viewModel.state.value)

        viewModel.load()
        viewModel.state.awaitFirst { it is TestUiState.Ready }

        assertEquals(0, viewModel.current.index)
        assertEquals(emptyList(), viewModel.current.entries)
        awaitCondition { (progress.attemptsOfUnit(51) as OperationResult.Success).data.size == 2 }
    }

    @Test
    fun closeScreenAndLoadAwaitInFlightSavesBeforeContinuing() = runOnMain {
        val sampleTask = Task(
            id = 600L,
            topicId = 1L,
            format = TaskFormat.MC_SINGLE,
            questionText = "Kérdés?",
            explanation = null,
            maxPoints = 1,
            answerWordLimit = null,
            isActive = true,
            options = listOf(
                TaskOption("A", "jó", OptionRole.ANSWER),
                TaskOption("B", "rossz", OptionRole.ANSWER),
            ),
            key = listOf(KeySlot(1, "A", null)),
            acceptedAnswers = emptyList(),
            attachments = emptyList(),
        )
        val abandonGate = CompletableDeferred<Unit>()
        var starts = 0
        val source = object : RoundSource {
            override val kind = RoundKind.TEST
            override suspend fun start(random: Random): RoundStart {
                starts++
                return RoundStart.Ready("Teszt", listOf(sampleTask, sampleTask.copy(id = 601L)), "att-$starts")
            }
            override suspend fun answer(attemptId: String, task: Task, answer: Answer, result: AnswerResult): OperationResult<Unit, LearningError> = OperationResult.Success(Unit)
            override suspend fun finish(attemptId: String, entries: List<RoundEntry>): OperationResult<Unit, LearningError> = OperationResult.Success(Unit)
            override suspend fun abandon(attemptId: String, entries: List<RoundEntry>): OperationResult<Unit, LearningError> {
                abandonGate.await()
                return OperationResult.Success(Unit)
            }
        }
        val vm = TestSessionViewModel(source, Random(1))
        vm.ready()
        assertEquals(1, starts)

        var closedCount = 0
        val closedDone = CompletableDeferred<Unit>()
        vm.closeScreen {
            closedCount++
            closedDone.complete(Unit)
        }
        vm.closeScreen { closedCount++ }
        assertEquals(0, closedCount)

        abandonGate.complete(Unit)
        closedDone.await()
        assertEquals(1, closedCount)

        vm.load()
        vm.state.awaitFirst { it is TestUiState.Ready }
        assertEquals(2, starts)
    }

    @Test
    fun practiceCloseScreenShowsResultFirstThenClosesOnce() = runOnMain {
        val sampleTask = Task(
            id = 602L,
            topicId = 1L,
            format = TaskFormat.MC_SINGLE,
            questionText = "Kérdés?",
            explanation = null,
            maxPoints = 1,
            answerWordLimit = null,
            isActive = true,
            options = listOf(
                TaskOption("A", "jó", OptionRole.ANSWER),
                TaskOption("B", "rossz", OptionRole.ANSWER),
            ),
            key = listOf(KeySlot(1, "A", null)),
            acceptedAnswers = emptyList(),
            attachments = emptyList(),
        )
        var finishedCalls = 0
        val source = object : RoundSource {
            override val kind = RoundKind.PRACTICE
            override suspend fun start(random: Random) = RoundStart.Ready("Gyakorlás", listOf(sampleTask, sampleTask.copy(id = 603L)), "p1")
            override suspend fun answer(attemptId: String, task: Task, answer: Answer, result: AnswerResult): OperationResult<Unit, LearningError> = OperationResult.Success(Unit)
            override suspend fun finish(attemptId: String, entries: List<RoundEntry>): OperationResult<Unit, LearningError> {
                finishedCalls++
                return OperationResult.Success(Unit)
            }
            override suspend fun abandon(attemptId: String, entries: List<RoundEntry>): OperationResult<Unit, LearningError> = OperationResult.Success(Unit)
        }
        val vm = TestSessionViewModel(source, Random(1))
        vm.ready()
        vm.select("A")
        vm.check()

        var closedCount = 0
        vm.closeScreen { closedCount++ }
        assertIs<TestUiState.Result>(vm.state.value)
        assertEquals(0, closedCount)

        val done = CompletableDeferred<Unit>()
        vm.closeScreen {
            closedCount++
            done.complete(Unit)
        }
        done.await()
        vm.closeScreen { closedCount++ }
        assertEquals(1, closedCount)
        assertEquals(1, finishedCalls)
    }

    @Test
    fun saveFailureEmitsTestSaveErrorSnackbar() = runOnMain {
        val sampleTask = Task(
            id = 604L,
            topicId = 1L,
            format = TaskFormat.MC_SINGLE,
            questionText = "Kérdés?",
            explanation = null,
            maxPoints = 1,
            answerWordLimit = null,
            isActive = true,
            options = listOf(TaskOption("A", "jó", OptionRole.ANSWER)),
            key = listOf(KeySlot(1, "A", null)),
            acceptedAnswers = emptyList(),
            attachments = emptyList(),
        )
        val source = object : RoundSource {
            override val kind = RoundKind.TEST
            override suspend fun start(random: Random) = RoundStart.Ready("Teszt", listOf(sampleTask), "att-err")
            override suspend fun answer(attemptId: String, task: Task, answer: Answer, result: AnswerResult): OperationResult<Unit, LearningError> =
                OperationResult.Error(LearningError.DATABASE_ERROR)
            override suspend fun finish(attemptId: String, entries: List<RoundEntry>): OperationResult<Unit, LearningError> = OperationResult.Success(Unit)
            override suspend fun abandon(attemptId: String, entries: List<RoundEntry>): OperationResult<Unit, LearningError> = OperationResult.Success(Unit)
        }
        val snackbar = SnackbarController()
        val vm = TestSessionViewModel(source, Random(1), snackbarController = snackbar)
        vm.ready()
        vm.select("A")
        vm.check()

        val event = snackbar.events.awaitFirst()
        assertEquals(UiText.StringRes(Res.string.test_save_error), event.message)
        assertEquals(SnackbarKind.ERROR, event.kind)
    }
}
