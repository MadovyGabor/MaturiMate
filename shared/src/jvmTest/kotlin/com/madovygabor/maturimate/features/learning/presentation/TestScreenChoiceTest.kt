package com.madovygabor.maturimate.features.learning.presentation

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runDesktopComposeUiTest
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
}
