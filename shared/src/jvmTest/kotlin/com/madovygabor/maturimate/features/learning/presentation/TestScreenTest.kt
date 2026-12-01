package com.madovygabor.maturimate.features.learning.presentation

import kotlin.test.assertFalse
import kotlin.test.assertTrue
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runDesktopComposeUiTest
import com.madovygabor.maturimate.core.presentation.theme.AppTheme
import com.madovygabor.maturimate.features.learning.domain.Answer
import com.madovygabor.maturimate.features.learning.domain.AnswerChecker
import com.madovygabor.maturimate.features.learning.domain.RoundEntry
import com.madovygabor.maturimate.features.learning.domain.RoundKind
import com.madovygabor.maturimate.features.learning.domain.TestRecorder
import com.madovygabor.maturimate.features.learning.domain.model.AcceptedAnswer
import com.madovygabor.maturimate.features.learning.domain.model.KeySlot
import com.madovygabor.maturimate.features.learning.domain.model.OptionRole
import com.madovygabor.maturimate.features.learning.domain.model.Task
import com.madovygabor.maturimate.features.learning.domain.model.TaskFormat
import com.madovygabor.maturimate.features.learning.domain.model.TaskOption
import kotlinx.coroutines.runBlocking
import maturimate.shared.generated.resources.Res
import maturimate.shared.generated.resources.common_next
import maturimate.shared.generated.resources.test_check
import maturimate.shared.generated.resources.test_again
import maturimate.shared.generated.resources.practice_again
import maturimate.shared.generated.resources.practice_back
import maturimate.shared.generated.resources.practice_result_title
import maturimate.shared.generated.resources.test_back_to_path
import maturimate.shared.generated.resources.test_correct
import maturimate.shared.generated.resources.test_result_good
import maturimate.shared.generated.resources.test_pass_needed
import maturimate.shared.generated.resources.test_result_failed
import maturimate.shared.generated.resources.test_empty
import maturimate.shared.generated.resources.test_finish
import maturimate.shared.generated.resources.test_hint_request
import maturimate.shared.generated.resources.test_right_answer
import maturimate.shared.generated.resources.test_why_not
import maturimate.shared.generated.resources.test_wrong
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString
import java.util.Locale
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class TestScreenTest {

    private val defaultLocale: Locale = Locale.getDefault()

    @AfterTest
    fun restoreLocale() = Locale.setDefault(defaultLocale)

    private fun text(key: StringResource) = runBlocking { getString(key) }

    private fun choiceTask(id: Long, format: TaskFormat, question: String, options: List<Pair<String, String>>, right: String, why: Map<String, String> = emptyMap(), explanation: String? = null) =
        Task(
            id, 1, format, question, explanation, 1, null, true,
            options = options.map { (label, text) -> TaskOption(label, text, OptionRole.ANSWER, why[label]) },
            key = listOf(KeySlot(1, right, null)), acceptedAnswers = emptyList(), attachments = emptyList(),
        )

    private val multipleChoice = choiceTask(
        1, TaskFormat.MC_SINGLE, "Melyik szókép azonosít két dolgot?",
        listOf("A" to "hasonlat", "B" to "metafora", "C" to "megszemélyesítés"), right = "B",
        why = mapOf("A" to "A hasonlat összehasonlít."), explanation = "A metafora azonosít.",
    )
    private val trueFalse = choiceTask(2, TaskFormat.TRUE_FALSE, "A hasonlatban szerepel a *mint*.", listOf("I" to "igaz", "H" to "hamis"), right = "I")
    private val shortAnswer = Task(
        3, 1, TaskFormat.SHORT_ANSWER, "Hogy hívjuk?", "Megszemélyesítés.", 1, 1, true,
        options = emptyList(), key = emptyList(), acceptedAnswers = listOf(AcceptedAnswer(1, "megszemélyesítés", false)), attachments = emptyList(),
    )

    private fun option(label: String, text: String, role: OptionRole = OptionRole.ANSWER) = TaskOption(label, text, role)

    private val matching = Task(
        4, 1, TaskFormat.MATCHING, "Párosítsd a példát a szóképpel!", null, 2, null, true,
        options = listOf(option("1", "Olyan, mint a tűz.", OptionRole.PROMPT), option("A", "hasonlat"), option("2", "Te vagy a napom.", OptionRole.PROMPT), option("B", "metafora")),
        key = listOf(KeySlot(1, "A", "1"), KeySlot(2, "B", "2")), acceptedAnswers = emptyList(), attachments = emptyList(),
    )
    private val ordering = Task(
        5, 1, TaskFormat.ORDERING, "Tedd sorrendbe a lépéseket!", null, 1, null, true,
        options = listOf(option("A", "Megnevezem."), option("B", "Elolvasom."), option("C", "Megmagyarázom."), option("D", "Megkeresem.")),
        key = listOf(KeySlot(1, "B", null), KeySlot(2, "D", null), KeySlot(3, "A", null), KeySlot(4, "C", null)), acceptedAnswers = emptyList(), attachments = emptyList(),
    )
    private val gapChoice = Task(
        6, 1, TaskFormat.GAP_CHOICE, "Az [[1]] ismétel, az [[2]] szembeállít.", null, 2, null, true,
        options = listOf(option("A", "anafora"), option("B", "ellentét"), option("C", "fokozás")),
        key = listOf(KeySlot(1, "A", null), KeySlot(2, "B", null)), acceptedAnswers = emptyList(), attachments = emptyList(),
    )
    private val gapFill = Task(
        7, 1, TaskFormat.GAP_FILL, "A metafora [[1]], a hasonlat [[2]].", null, 2, null, true,
        options = emptyList(), key = emptyList(),
        acceptedAnswers = listOf(AcceptedAnswer(1, "azonosít", false), AcceptedAnswer(2, "összehasonlít", false)), attachments = emptyList(),
    )

    private fun ready(
        index: Int, selected: String? = null, typed: String = "", hintShown: Boolean = false, check: Boolean = false,
        choices: Map<Int, String>? = null, texts: Map<Int, String>? = null, activeSlot: Int? = null,
    ): TestUiState.Ready {
        val tasks = listOf(multipleChoice, trueFalse, shortAnswer, matching, ordering, gapChoice, gapFill)
        val state = TestUiState.Ready(
            "Mini teszt", tasks, index,
            choices = choices ?: selected?.let { mapOf(1 to it) }.orEmpty(),
            texts = texts ?: if (typed.isEmpty()) emptyMap() else mapOf(1 to typed),
            activeSlot = activeSlot,
            hintShown = hintShown,
        )
        return if (check) state.copy(result = AnswerChecker.check(state.task, state.answer)) else state
    }

    private class Calls {
        val selected = mutableListOf<String>()
        var typed = ""
        var hint = 0
        var check = 0
        var next = 0
        val picked = mutableListOf<String>()
        val cleared = mutableListOf<Int>()
        val activated = mutableListOf<Int>()
        val typedIn = mutableListOf<Pair<Int, String>>()
    }

    private fun ComposeUiTest.show(state: TestUiState, calls: Calls = Calls(), fontScale: Float = 1f) = setContent {
        AppTheme {
          CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale)) {
            TestContent(
                state = state,
                actions = TestActions(
                    onSelect = { calls.selected += it },
                    onType = { calls.typed = it },
                    onHint = { calls.hint++ },
                    onCheck = { calls.check++ },
                    onNext = { calls.next++ },
                    onPick = { calls.picked += it },
                    onClear = { calls.cleared += it },
                    onActivate = { calls.activated += it },
                    onTypeIn = { slot, text -> calls.typedIn += slot to text },
                ),
            )
          }
        }
    }

    @Test
    fun aLongAnswerOptionWrapsInsteadOfBeingCutAtTheLargestFont() = runDesktopComposeUiTest(412, 915) {
        Locale.setDefault(Locale.forLanguageTag("hu"))
        val long = "Az a szókép, amely két dolgot közvetlenül azonosít, összehasonlító szó nélkül, mint a költői képek többsége"
        val task = matching.copy(options = matching.options.map { if (it.label == "B") it.copy(text = long) else it })
        // the largest font of Android (200 %)
        show(ready(3, activeSlot = 1).copy(tasks = listOf(task), index = 0), fontScale = 2f)

        val layout = mutableListOf<TextLayoutResult>()
        onNodeWithText(long).performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layout) }
        val result = layout.single()
        assertTrue(result.lineCount > 1, "the long option wraps")
        assertFalse(result.hasVisualOverflow, "no part of the option is cut")
        // the short option keeps one line
        val short = mutableListOf<TextLayoutResult>()
        onNodeWithText("hasonlat").performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(short) }
        assertEquals(1, short.single().lineCount)
    }

    @Test
    fun checkNeedsAChoiceAndThenChecks() = runDesktopComposeUiTest(412, 915) {
        Locale.setDefault(Locale.forLanguageTag("hu"))
        val calls = Calls()
        show(ready(0), calls)

        onNodeWithText("metafora").assertIsDisplayed()
        onNodeWithText(text(Res.string.test_check)).assertIsNotEnabled()
        onNodeWithText("metafora").performClick()
        assertEquals(listOf("B"), calls.selected)
    }

    @Test
    fun chosenOptionEnablesTheCheckButton() = runDesktopComposeUiTest(412, 915) {
        Locale.setDefault(Locale.forLanguageTag("hu"))
        val calls = Calls()
        show(ready(0, selected = "B"), calls)

        onNodeWithText(text(Res.string.test_check)).assertIsEnabled().performClick()
        assertEquals(1, calls.check)
    }

    @Test
    fun wrongAnswerShowsTheRightAnswerTheWhyAndTheExplanation() = runDesktopComposeUiTest(412, 915) {
        Locale.setDefault(Locale.forLanguageTag("hu"))
        val calls = Calls()
        show(ready(0, selected = "A", check = true), calls)

        onNodeWithText(text(Res.string.test_wrong)).assertIsDisplayed()
        onNodeWithText(text(Res.string.test_right_answer), substring = true).assertIsDisplayed()
        onNodeWithText(text(Res.string.test_why_not), substring = true).assertIsDisplayed()
        onNodeWithText("A hasonlat összehasonlít.", substring = true).assertIsDisplayed()
        onNodeWithText("A metafora azonosít.", substring = true).assertIsDisplayed()

        onNodeWithText(text(Res.string.common_next)).performClick()
        assertEquals(1, calls.next)
    }

    @Test
    fun rightAnswerShowsOnlyTheExplanation() = runDesktopComposeUiTest(412, 915) {
        Locale.setDefault(Locale.forLanguageTag("hu"))
        show(ready(0, selected = "B", check = true))

        onNodeWithText(text(Res.string.test_correct)).assertIsDisplayed()
        onAllNodesWithText(text(Res.string.test_right_answer), substring = true).assertCountEquals(0)
        onNodeWithText("A metafora azonosít.", substring = true).assertIsDisplayed()
    }

    @Test
    fun trueOrFalseHasTwoBigAnswers() = runDesktopComposeUiTest(412, 915) {
        Locale.setDefault(Locale.forLanguageTag("hu"))
        val calls = Calls()
        show(ready(1), calls)

        onNodeWithText("Igaz").assertIsDisplayed()
        onNodeWithText("Hamis").performClick()
        assertEquals(listOf("H"), calls.selected)
    }

    @Test
    fun shortAnswerOffersAHintAndTakesText() = runDesktopComposeUiTest(412, 915) {
        Locale.setDefault(Locale.forLanguageTag("hu"))
        val calls = Calls()
        show(ready(2), calls)

        onNodeWithText(text(Res.string.test_hint_request)).performClick()
        assertEquals(1, calls.hint)
    }

    @Test
    fun shownHintGivesTheFirstLetterAndTheLength() = runDesktopComposeUiTest(412, 915) {
        Locale.setDefault(Locale.forLanguageTag("hu"))
        show(ready(2, hintShown = true))

        onNodeWithText("Első betű: M · 16 betű").assertIsDisplayed()
    }

    @Test
    fun lastTaskEndsWithFinish() = runDesktopComposeUiTest(412, 915) {
        Locale.setDefault(Locale.forLanguageTag("hu"))
        show(ready(6, texts = mapOf(1 to "azonosít", 2 to "összehasonlít"), check = true))

        onNodeWithText(text(Res.string.test_finish)).assertIsDisplayed()
    }

    @Test
    fun aTestWithoutShowableTasksSaysSo() = runDesktopComposeUiTest(412, 915) {
        Locale.setDefault(Locale.forLanguageTag("hu"))
        show(TestUiState.Empty)

        onNodeWithText(text(Res.string.test_empty)).assertIsDisplayed()
    }

    @Test
    fun matchingShowsThePairsAndTheChips() = runDesktopComposeUiTest(412, 915) {
        Locale.setDefault(Locale.forLanguageTag("hu"))
        val calls = Calls()
        show(ready(3, activeSlot = 1), calls)

        onNodeWithText("Olyan, mint a tűz.").assertIsDisplayed()
        onNodeWithText("Te vagy a napom.").performClick()
        assertEquals(listOf(2), calls.activated)
        onNodeWithText("metafora").performClick()
        assertEquals(listOf("B"), calls.picked)
    }

    @Test
    fun aWrongMatchingShowsThePairsAsTheRightAnswer() = runDesktopComposeUiTest(412, 915) {
        Locale.setDefault(Locale.forLanguageTag("hu"))
        show(ready(3, choices = mapOf(1 to "B", 2 to "A"), check = true))

        onNodeWithText(text(Res.string.test_wrong)).assertIsDisplayed()
        onNodeWithText("Olyan, mint a tűz. → hasonlat; Te vagy a napom. → metafora", substring = true).assertIsDisplayed()
    }

    @Test
    fun orderingNumbersThePickedSteps() = runDesktopComposeUiTest(412, 915) {
        Locale.setDefault(Locale.forLanguageTag("hu"))
        val calls = Calls()
        show(ready(4, choices = mapOf(1 to "B", 2 to "D")), calls)

        onNodeWithText("Elolvasom.").assertIsDisplayed()
        onAllNodesWithText("1").assertCountEquals(1)
        onNodeWithText("Megmagyarázom.").performClick()
        assertEquals(listOf("C"), calls.picked)
    }

    @Test
    fun gapsFromAListShowTheirNumbersAndTheWords() = runDesktopComposeUiTest(412, 915) {
        Locale.setDefault(Locale.forLanguageTag("hu"))
        val calls = Calls()
        show(ready(5, choices = mapOf(1 to "A")), calls)

        // the word is in its gap and still marked in the list
        onAllNodesWithText("anafora").assertCountEquals(2)
        onNodeWithText("fokozás").performClick()
        assertEquals(listOf("C"), calls.picked)
    }

    @Test
    fun typedGapsTakeTextInTheirPlace() = runDesktopComposeUiTest(412, 915) {
        Locale.setDefault(Locale.forLanguageTag("hu"))
        val calls = Calls()
        show(ready(6), calls)

        onNodeWithContentDescription("2. hézag").performTextInput("összehasonlít")
        assertEquals(listOf(2 to "összehasonlít"), calls.typedIn)
    }

    @Test
    fun wrongTypedGapsShowTheRightWords() = runDesktopComposeUiTest(412, 915) {
        Locale.setDefault(Locale.forLanguageTag("hu"))
        show(ready(6, texts = mapOf(1 to "azonosít", 2 to "x"), check = true))

        onNodeWithText("azonosít, összehasonlít", substring = true).assertIsDisplayed()
    }

    private fun entry(task: Task, answer: Answer): RoundEntry {
        val result = AnswerChecker.check(task, answer)
        return RoundEntry(task, answer, result, TestRecorder.earnedPoints(task, result), task.maxPoints)
    }

    private fun result(vararg entries: RoundEntry) = TestUiState.Result("Mini teszt", entries.toList())

    private val twoRightOneWrong = result(
        entry(multipleChoice, Answer.Choice(mapOf(1 to "A"))), // wrong, A has a why
        entry(trueFalse, Answer.Choice(mapOf(1 to "I"))),
        entry(shortAnswer, Answer.Typed(mapOf(1 to "Megszemélyesítés"))),
    )

    @Test
    fun resultShowsTheScoreAndEveryTask() = runDesktopComposeUiTest(412, 915) {
        Locale.setDefault(Locale.forLanguageTag("hu"))
        show(twoRightOneWrong)

        onNodeWithText(text(Res.string.test_result_failed)).assertIsDisplayed()
        onNodeWithText("2 / 3").assertIsDisplayed()
        onNodeWithText("Melyik szókép azonosít két dolgot?").assertIsDisplayed()
        onNodeWithText("A hasonlatban szerepel a mint.").assertIsDisplayed()
    }

    @Test
    fun aRoundThatIsNotPassedSaysWhatIsNeededAndOffersAnotherTry() = runDesktopComposeUiTest(412, 915) {
        Locale.setDefault(Locale.forLanguageTag("hu"))
        var again = 0
        var back = 0
        // one task wrong is already not passed
        val failed = twoRightOneWrong
        setContent {
            AppTheme { TestContent(failed, TestActions(onAgain = { again++ }, onClose = { back++ })) }
        }

        onNodeWithText(text(Res.string.test_result_failed)).assertIsDisplayed()
        onNodeWithText(text(Res.string.test_pass_needed)).assertIsDisplayed()
        // trying again is the main button now; the way back is still there
        onNodeWithText(text(Res.string.test_again)).performClick()
        onNodeWithText(text(Res.string.test_back_to_path)).performClick()
        assertEquals(1, again)
        assertEquals(1, back)
    }

    @Test
    fun aGoodRoundIsPraised() = runDesktopComposeUiTest(412, 915) {
        Locale.setDefault(Locale.forLanguageTag("hu"))
        show(result(entry(trueFalse, Answer.Choice(mapOf(1 to "I"))), entry(shortAnswer, Answer.Typed(mapOf(1 to "Megszemélyesítés")))))

        onNodeWithText(text(Res.string.test_result_good)).assertIsDisplayed()
    }

    @Test
    fun aWrongTaskOpensToTheRightAnswerTheWhyAndTheExplanation() = runDesktopComposeUiTest(412, 915) {
        Locale.setDefault(Locale.forLanguageTag("hu"))
        show(twoRightOneWrong)

        onNodeWithText(text(Res.string.test_right_answer), substring = true).assertDoesNotExist()
        onNodeWithText("Melyik szókép azonosít két dolgot?").performClick()

        onNodeWithText("metafora", substring = true).assertIsDisplayed()
        onNodeWithText("A hasonlat összehasonlít.", substring = true).assertIsDisplayed()
        onNodeWithText("A metafora azonosít.", substring = true).assertIsDisplayed()
    }

    @Test
    fun resultOffersAnotherRoundAndTheWayBack() = runDesktopComposeUiTest(412, 915) {
        Locale.setDefault(Locale.forLanguageTag("hu"))
        var again = 0
        var back = 0
        setContent {
            AppTheme { TestContent(twoRightOneWrong, TestActions(onAgain = { again++ }, onClose = { back++ })) }
        }

        onNodeWithText(text(Res.string.test_again)).performClick()
        onNodeWithText(text(Res.string.test_back_to_path)).performClick()
        assertEquals(1, again)
        assertEquals(1, back)
    }

    // Practice has no passing: no praise or "not passed", no "the next step opens", and the way back is to the practice tab.
    @Test
    fun aPracticeResultOffersAnotherRoundAndSpeaksOfNoPassing() = runDesktopComposeUiTest(412, 915) {
        Locale.setDefault(Locale.forLanguageTag("hu"))
        var again = 0
        var back = 0
        val practice = twoRightOneWrong.copy(kind = RoundKind.PRACTICE)
        setContent {
            AppTheme { TestContent(practice, TestActions(onAgain = { again++ }, onClose = { back++ })) }
        }

        onNodeWithText(text(Res.string.practice_result_title)).assertIsDisplayed()
        onNodeWithText("2 / 3").assertIsDisplayed()
        onNodeWithText(text(Res.string.test_result_failed)).assertDoesNotExist()
        onNodeWithText(text(Res.string.test_pass_needed)).assertDoesNotExist()
        onNodeWithText(text(Res.string.test_back_to_path)).assertDoesNotExist()
        onNodeWithText(text(Res.string.practice_again)).performClick()
        onNodeWithText(text(Res.string.practice_back)).performClick()
        assertEquals(1, again)
        assertEquals(1, back)
    }

    @Test
    fun aPracticeRoundWithEveryAnswerRightIsNotPraisedAsAPassedTest() = runDesktopComposeUiTest(412, 915) {
        Locale.setDefault(Locale.forLanguageTag("hu"))
        show(result(entry(trueFalse, Answer.Choice(mapOf(1 to "I")))).copy(kind = RoundKind.PRACTICE))

        onNodeWithText(text(Res.string.practice_result_title)).assertIsDisplayed()
        onNodeWithText(text(Res.string.test_result_good)).assertDoesNotExist()
        onNodeWithText(text(Res.string.practice_again)).assertIsDisplayed()
    }

    @Test
    fun withNoMistakeLeftTheRoundPraisesAndLeadsBack() = runDesktopComposeUiTest(412, 915) {
        Locale.setDefault(Locale.forLanguageTag("hu"))
        var back = 0
        setContent { AppTheme { TestContent(TestUiState.NoMistakes, TestActions(onClose = { back++ })) } }

        onNodeWithText("Nincs több hibád. Szép munka!").assertIsDisplayed()
        onNodeWithText("Vissza a Gyakorláshoz").performClick()
        assertEquals(1, back)
    }

    @Test
    fun shortAnswerHasItsPlaceholderAndTheLengthOfTheAnswer() = runDesktopComposeUiTest(412, 915) {
        Locale.setDefault(Locale.forLanguageTag("hu"))
        show(ready(2))

        onNodeWithText("Írd ide…").assertIsDisplayed()
        onNodeWithText("1 szó").assertIsDisplayed()
        onNodeWithText("A VÁLASZOD").assertIsDisplayed()
    }

    @Test
    fun orderingNumbersTheStepsInTheOrderTheyArePicked() = runDesktopComposeUiTest(412, 915) {
        Locale.setDefault(Locale.forLanguageTag("hu"))
        val calls = Calls()
        show(ready(4, choices = mapOf(1 to "B", 2 to "D")), calls)

        onNodeWithText("Elolvasom.").assertIsDisplayed()
        onNodeWithText("Megkeresem.").assertIsDisplayed()
        onNodeWithText("Megnevezem.").assertIsDisplayed()
        onNodeWithText("Megmagyarázom.").assertIsDisplayed()
        onNodeWithText("Elolvasom.").performClick()
        assertEquals(listOf("B"), calls.picked)
    }

    @Test
    fun aWrongPairShowsWhatBelongsToIt() = runDesktopComposeUiTest(412, 915) {
        Locale.setDefault(Locale.forLanguageTag("hu"))
        show(ready(3, choices = mapOf(1 to "B", 2 to "A"), check = true))

        onNodeWithText("Helyes: hasonlat").assertIsDisplayed()
        onNodeWithText("Helyes: metafora").assertIsDisplayed()
    }
}
