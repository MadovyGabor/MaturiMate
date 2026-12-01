package com.madovygabor.maturimate.features.learning.presentation

import com.madovygabor.maturimate.core.domain.error.OperationResult
import com.madovygabor.maturimate.features.learning.domain.Answer
import com.madovygabor.maturimate.features.learning.domain.AnswerResult
import com.madovygabor.maturimate.features.learning.domain.LearningError
import com.madovygabor.maturimate.features.learning.domain.RoundEntry
import com.madovygabor.maturimate.features.learning.domain.RoundKind
import com.madovygabor.maturimate.features.learning.domain.RoundSource
import com.madovygabor.maturimate.features.learning.domain.RoundStart
import com.madovygabor.maturimate.features.learning.domain.model.KeySlot
import com.madovygabor.maturimate.features.learning.domain.model.OptionRole
import com.madovygabor.maturimate.features.learning.domain.model.Task
import com.madovygabor.maturimate.features.learning.domain.model.TaskFormat
import com.madovygabor.maturimate.features.learning.domain.model.TaskOption
import com.madovygabor.maturimate.testutil.runOnMain
import kotlin.random.Random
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

    @Test
    fun wrongWhysCollectsDistinctNonBlankExplanationsAcrossAllWrongSlots() {
        val task = Task(
            id = 500L,
            topicId = 1L,
            format = TaskFormat.GAP_CHOICE,
            questionText = "Az [[1]], a [[2]] és a [[3]].",
            explanation = null,
            maxPoints = 3,
            answerWordLimit = null,
            isActive = true,
            options = listOf(
                TaskOption("A", "anafora", OptionRole.ANSWER, why = "Az anafora ismétel."),
                TaskOption("B", "ellentét", OptionRole.ANSWER, why = "   "),
                TaskOption("C", "fokozás", OptionRole.ANSWER, why = "Az anafora ismétel."),
                TaskOption("D", "inverzió", OptionRole.ANSWER, why = "  A szórendet cseréli fel. "),
            ),
            key = listOf(
                KeySlot(1, "A", null),
                KeySlot(2, "C", null),
                KeySlot(3, "D", null),
            ),
            acceptedAnswers = emptyList(),
            attachments = emptyList(),
        )
        val answer = Answer.Choice(mapOf(1 to "D", 2 to "B", 3 to "A"))
        val result = AnswerResult(slots = mapOf(1 to false, 2 to false, 3 to false))

        assertEquals(
            listOf("A szórendet cseréli fel.", "Az anafora ismétel."),
            wrongWhys(task, answer, result),
        )
    }

    @Test
    fun multiSlotWhyExplanationsAreExposedOnCheckedReadyState() = runOnMain {
        val multiWhyTask = Task(
            id = 501L,
            topicId = 1L,
            format = TaskFormat.GAP_CHOICE,
            questionText = "Az [[1]] és az [[2]].",
            explanation = null,
            maxPoints = 2,
            answerWordLimit = null,
            isActive = true,
            options = listOf(
                TaskOption("A", "anafora", OptionRole.ANSWER, why = "Első ok."),
                TaskOption("B", "ellentét", OptionRole.ANSWER, why = "Második ok."),
                TaskOption("C", "fokozás", OptionRole.ANSWER, why = null),
            ),
            key = listOf(KeySlot(1, "C", null), KeySlot(2, "C", null)),
            acceptedAnswers = emptyList(),
            attachments = emptyList(),
        )
        val source = object : RoundSource {
            override val kind = RoundKind.TEST
            override suspend fun start(random: Random) = RoundStart.Ready("T", listOf(multiWhyTask), "a1")
            override suspend fun answer(attemptId: String, task: Task, answer: Answer, result: AnswerResult): OperationResult<Unit, LearningError> = OperationResult.Success(Unit)
            override suspend fun finish(attemptId: String, entries: List<RoundEntry>): OperationResult<Unit, LearningError> = OperationResult.Success(Unit)
            override suspend fun abandon(attemptId: String, entries: List<RoundEntry>): OperationResult<Unit, LearningError> = OperationResult.Success(Unit)
        }
        val vm = TestSessionViewModel(source, Random(1))
        vm.ready()

        vm.pick("A")
        vm.pick("B")
        vm.check()

        assertEquals(listOf("Első ok.", "Második ok."), vm.current.wrongWhys)
    }
}
