package com.madovygabor.maturimate.features.learning.presentation.test

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.runDesktopComposeUiTest
import com.madovygabor.maturimate.features.learning.domain.model.KeySlot
import com.madovygabor.maturimate.features.learning.domain.model.OptionRole
import com.madovygabor.maturimate.features.learning.domain.model.Task
import com.madovygabor.maturimate.features.learning.domain.model.TaskFormat
import com.madovygabor.maturimate.features.learning.domain.model.TaskOption
import maturimate.shared.generated.resources.Res
import maturimate.shared.generated.resources.common_next
import maturimate.shared.generated.resources.test_check
import maturimate.shared.generated.resources.test_correct
import maturimate.shared.generated.resources.test_hint_request
import maturimate.shared.generated.resources.test_right_answer
import maturimate.shared.generated.resources.test_why_not
import maturimate.shared.generated.resources.test_wrong
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class TestScreenChoiceTest : TestScreenTestBase() {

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
    fun shortAnswerHasItsPlaceholderAndTheLengthOfTheAnswer() = runDesktopComposeUiTest(412, 915) {
        Locale.setDefault(Locale.forLanguageTag("hu"))
        show(ready(2))

        onNodeWithText("Írd ide…").assertIsDisplayed()
        onNodeWithText("1 szó").assertIsDisplayed()
        onNodeWithText("A VÁLASZOD").assertIsDisplayed()
    }

    @Test
    fun trueFalseIconFollowsIsTrueNotTheLabel() = runDesktopComposeUiTest(412, 915) {
        Locale.setDefault(Locale.forLanguageTag("hu"))
        assertEquals(Icons.Rounded.Check, trueFalseIcon(TaskOption("P", "igaz", OptionRole.ANSWER, isTrue = true)))
        assertEquals(Icons.Rounded.Close, trueFalseIcon(TaskOption("N", "hamis", OptionRole.ANSWER, isTrue = false)))
        // a missing value does not crash
        assertEquals(Icons.Rounded.Close, trueFalseIcon(TaskOption("X", "?", OptionRole.ANSWER)))

        // labels are free (P/N), the order too: the icons come from isTrue
        val reversed = choiceTask(
            90, TaskFormat.TRUE_FALSE, "Igaz-e?",
            listOf("N" to "hamis", "P" to "igaz"), right = "P",
        )
        val calls = Calls()
        show(ready(0).copy(tasks = listOf(reversed), index = 0), calls)

        onNodeWithText("Igaz").performClick()
        assertEquals(listOf("P"), calls.selected)
    }

    @Test
    fun shortAnswerImeDoneTriggersCheck() = runDesktopComposeUiTest(412, 915) {
        Locale.setDefault(Locale.forLanguageTag("hu"))
        val calls = Calls()
        show(ready(2, typed = "megszemélyesítés"), calls)

        onNodeWithText("megszemélyesítés").performImeAction()
        assertEquals(1, calls.check)
    }

    @Test
    fun multipleWrongWhysAreShownAndBlankExplanationIsOmitted() = runDesktopComposeUiTest(412, 915) {
        Locale.setDefault(Locale.forLanguageTag("hu"))
        val multiWhyTask = Task(
            id = 91L,
            topicId = 1L,
            format = TaskFormat.GAP_CHOICE,
            questionText = "Az [[1]] és az [[2]].",
            explanation = "   ",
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
        val state = ready(0, choices = mapOf(1 to "A", 2 to "B"))
            .copy(tasks = listOf(multiWhyTask), index = 0)
            .let { it.copy(result = com.madovygabor.maturimate.features.learning.domain.AnswerChecker.check(it.task, it.answer)) }
        show(state)

        onNodeWithText("Első ok.", substring = true).assertIsDisplayed()
        onNodeWithText("Második ok.", substring = true).assertIsDisplayed()
    }
}
