package com.madovygabor.maturimate.features.learning.presentation

import com.madovygabor.maturimate.core.domain.error.OperationResult
import com.madovygabor.maturimate.features.learning.domain.LearningError
import com.madovygabor.maturimate.features.learning.domain.model.Attempt
import com.madovygabor.maturimate.features.learning.domain.model.AttemptStatus
import com.madovygabor.maturimate.features.learning.domain.model.UnitProgressStatus
import com.madovygabor.maturimate.testutil.awaitCondition
import com.madovygabor.maturimate.testutil.awaitFirst
import com.madovygabor.maturimate.testutil.runOnMain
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
}
