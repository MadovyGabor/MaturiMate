package com.madovygabor.maturimate.features.learning.presentation

import com.madovygabor.maturimate.testutil.runOnMain
import kotlinx.coroutines.CompletableDeferred
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

class TestSessionViewModelRoundTest : TestSessionViewModelTestBase() {

    @Test
    fun roundHasTheRequiredTasksAndARandomRestInRandomOrder() = runOnMain {
        val seenThird = mutableSetOf<Long>()
        repeat(40) { seed ->
            val state = session(50, seed).ready()
            assertIs<TestUiState.Ready>(state)
            assertEquals(3, state.tasks.size)
            val ids = state.tasks.map { it.id }
            assertTrue(100L in ids && 101L in ids, "required tasks missing in $ids")
            assertFalse(105L in ids)
            seenThird += ids.single { it != 100L && it != 101L }
        }
        // over many rounds every optional task is drawn
        assertEquals(setOf(103L, 104L, 106L), seenThird)
    }

    @Test
    fun aRoundOfAllTheRequiredTasksHasThemAll() = runOnMain {
        val state = session(51).ready()
        assertIs<TestUiState.Ready>(state)
        assertEquals(setOf(102L, 110L, 111L, 112L), state.tasks.map { it.id }.toSet())
        assertEquals("Más formátumok", state.title)
    }

    @Test
    fun aTestWithoutTasksIsEmpty() = runOnMain {
        assertIs<TestUiState.Empty>(session(53).ready())
    }

    @Test
    fun aLessonOrAnUnknownUnitIsNotATest() = runOnMain {
        assertIs<TestUiState.Failed>(session(52).ready())
        assertIs<TestUiState.Failed>(session(999).ready())
    }

    @Test
    fun closingMidTestAsksConfirmationAfterFirstAnswer() = runOnMain {
        val noAnswerVm = session(50)
        noAnswerVm.ready()
        var closed = 0
        val noAnswerDone = CompletableDeferred<Unit>()
        noAnswerVm.closeScreen {
            closed++
            noAnswerDone.complete(Unit)
        }
        noAnswerDone.await()
        assertEquals(1, closed)

        val answeredVm = session(50)
        val first = answeredVm.ready() as TestUiState.Ready
        if (first.task.format.answerMode == com.madovygabor.maturimate.features.learning.domain.model.AnswerMode.CHOICE) {
            answeredVm.select("A")
        } else {
            answeredVm.type("x")
        }
        answeredVm.check()
        var confirmedClosed = 0
        answeredVm.closeScreen { confirmedClosed++ }
        assertEquals(0, confirmedClosed)
        assertTrue((answeredVm.state.value as TestUiState.Ready).confirmExit)

        answeredVm.dismissExit()
        assertFalse((answeredVm.state.value as TestUiState.Ready).confirmExit)

        answeredVm.closeScreen { confirmedClosed++ }
        assertTrue((answeredVm.state.value as TestUiState.Ready).confirmExit)
        val closedDone = CompletableDeferred<Unit>()
        answeredVm.confirmExit {
            confirmedClosed++
            closedDone.complete(Unit)
        }
        closedDone.await()
        assertEquals(1, confirmedClosed)
    }
}
