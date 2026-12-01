package com.madovygabor.maturimate.features.learning.presentation

import com.madovygabor.maturimate.features.learning.domain.model.TaskFormat
import com.madovygabor.maturimate.testutil.runOnMain
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TestSessionViewModelAnswerTest : TestSessionViewModelTestBase() {

    @Test
    fun checkingNeedsAnAnswerAndThenGivesTheResult() = runOnMain {
        val viewModel = session(50)
        viewModel.ready()
        viewModel.advanceTo(TaskFormat.MC_SINGLE)

        viewModel.check()
        assertFalse(viewModel.current.checked)
        viewModel.solveWrongly()
        assertTrue(viewModel.current.canCheck)
        viewModel.check()
        assertTrue(viewModel.current.checked)
        assertFalse(viewModel.current.result!!.correct)
    }

    @Test
    fun theChosenOptionKeepsItsWhyForTheFeedback() = runOnMain {
        val viewModel = session(50)
        viewModel.ready()
        // task 100 is required in every round of test 50 and has an explained option A
        while (viewModel.current.task.id != 100L) {
            viewModel.solve()
            viewModel.checkAndNext()
        }

        viewModel.select("A")
        viewModel.check()
        assertEquals("A hasonlat összehasonlít.", viewModel.current.chosenOption?.why)
    }

    @Test
    fun aCheckedAnswerCannotBeChangedAndNextNeedsChecking() = runOnMain {
        val viewModel = session(50)
        viewModel.ready()

        viewModel.next()
        assertEquals(0, viewModel.current.index)
        viewModel.advanceTo(TaskFormat.MC_SINGLE)
        viewModel.solve()
        val right = viewModel.current.selected
        viewModel.check()
        viewModel.solveWrongly()
        assertEquals(right, viewModel.current.selected)
    }

    @Test
    fun nextStartsTheNextTaskFresh() = runOnMain {
        val viewModel = session(50)
        viewModel.ready()
        viewModel.solve(); viewModel.check()
        viewModel.next()

        assertEquals(1, viewModel.current.index)
        assertNull(viewModel.current.selected)
        assertFalse(viewModel.current.checked)
    }

    @Test
    fun matchingFillsTheActivePairAndMovesOn() = runOnMain {
        val viewModel = session(51)
        viewModel.ready()
        viewModel.advanceTo(TaskFormat.MATCHING)

        assertEquals(1, viewModel.current.activeSlot)
        viewModel.pick("A")
        assertEquals(mapOf(1 to "A"), viewModel.current.choices)
        assertEquals(2, viewModel.current.activeSlot)
        assertFalse(viewModel.current.canCheck)

        viewModel.pick("B")
        assertNull(viewModel.current.activeSlot)
        viewModel.check()
        assertTrue(viewModel.current.result!!.correct)
    }

    @Test
    fun aPairCanBeChosenAgainAndAWrongPairIsMarked() = runOnMain {
        val viewModel = session(51)
        viewModel.ready()
        viewModel.advanceTo(TaskFormat.MATCHING)

        viewModel.pick("A"); viewModel.pick("A")
        viewModel.activate(1)
        viewModel.pick("B")
        assertEquals(mapOf(1 to "B", 2 to "A"), viewModel.current.choices)
        viewModel.check()
        assertEquals(mapOf(1 to false, 2 to false), viewModel.current.result!!.slots)
    }

    @Test
    fun orderingNumbersTheStepsInTheOrderTheyArePicked() = runOnMain {
        val viewModel = session(51)
        viewModel.ready()
        viewModel.advanceTo(TaskFormat.ORDERING)

        listOf("B", "D", "A", "C").forEach { viewModel.pick(it) }
        assertEquals(mapOf(1 to "B", 2 to "D", 3 to "A", 4 to "C"), viewModel.current.choices)
        viewModel.check()
        assertTrue(viewModel.current.result!!.correct)
    }

    @Test
    fun anOrderingStepPickedAgainGoesBackAndTheRestMoveUp() = runOnMain {
        val viewModel = session(51)
        viewModel.ready()
        viewModel.advanceTo(TaskFormat.ORDERING)

        listOf("B", "D", "A").forEach { viewModel.pick(it) }
        viewModel.pick("D")
        assertEquals(mapOf(1 to "B", 2 to "A"), viewModel.current.choices)
        assertFalse(viewModel.current.canCheck)
        viewModel.pick("C"); viewModel.pick("D")
        assertEquals(mapOf(1 to "B", 2 to "A", 3 to "C", 4 to "D"), viewModel.current.choices)
    }

    @Test
    fun wordsFillTheFirstEmptyGapAndATapOnAGapEmptiesIt() = runOnMain {
        val viewModel = session(51)
        viewModel.ready()
        viewModel.advanceTo(TaskFormat.GAP_CHOICE)

        viewModel.pick("A"); viewModel.pick("A")
        assertEquals(mapOf(1 to "A"), viewModel.current.choices)
        viewModel.pick("B")
        viewModel.clear(1)
        assertEquals(mapOf(2 to "B"), viewModel.current.choices)
        viewModel.pick("A")
        assertEquals(mapOf(1 to "A", 2 to "B"), viewModel.current.choices)
        viewModel.check()
        assertTrue(viewModel.current.result!!.correct)
    }

    @Test
    fun typedGapsAreFilledOneByOne() = runOnMain {
        val viewModel = session(51)
        viewModel.ready()
        viewModel.advanceTo(TaskFormat.GAP_FILL)

        viewModel.typeIn(1, "azonosít")
        assertFalse(viewModel.current.canCheck)
        viewModel.typeIn(2, "összehasonlít")
        viewModel.check()
        assertTrue(viewModel.current.result!!.correct)
    }

    @Test
    fun shortAnswerIsHintedAndChecked() = runOnMain {
        // the third task of test 50 is the short answer in some rounds; find one
        var viewModel: TestSessionViewModel? = null
        for (seed in 0..40) {
            val candidate = session(50, seed)
            if (candidate.ready().let { it is TestUiState.Ready && it.tasks.any { t -> t.id == 103L } }) { viewModel = candidate; break }
        }
        val vm = viewModel!!
        vm.advanceTo(TaskFormat.SHORT_ANSWER)

        assertFalse(vm.current.canCheck)
        vm.showHint()
        assertTrue(vm.current.hintShown)
        assertEquals('m', vm.current.hint!!.firstLetter)
        vm.type("Megszemélyesítés")
        vm.check()
        assertTrue(vm.current.result!!.correct)
    }
}
