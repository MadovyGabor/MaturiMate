package com.madovygabor.maturimate.features.learning.presentation.test

import com.madovygabor.maturimate.features.learning.presentation.TestUiState

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.runDesktopComposeUiTest
import com.madovygabor.maturimate.core.presentation.theme.AppTheme
import com.madovygabor.maturimate.features.learning.domain.Answer
import com.madovygabor.maturimate.features.learning.domain.RoundKind
import maturimate.shared.generated.resources.Res
import maturimate.shared.generated.resources.lesson_close
import maturimate.shared.generated.resources.practice_again
import maturimate.shared.generated.resources.practice_back
import maturimate.shared.generated.resources.practice_result_title
import maturimate.shared.generated.resources.test_again
import maturimate.shared.generated.resources.test_back_to_path
import maturimate.shared.generated.resources.test_empty
import maturimate.shared.generated.resources.test_finish
import maturimate.shared.generated.resources.test_pass_needed
import maturimate.shared.generated.resources.test_result_failed
import maturimate.shared.generated.resources.test_result_good
import maturimate.shared.generated.resources.test_right_answer
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class TestScreenTest : TestScreenTestBase() {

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
    fun loadingStateShowsCloseButton() = runDesktopComposeUiTest(412, 915) {
        Locale.setDefault(Locale.forLanguageTag("hu"))
        val calls = Calls()
        show(TestUiState.Loading, calls)

        onNodeWithContentDescription(text(Res.string.lesson_close)).performClick()
        assertEquals(1, calls.close)
    }

    @Test
    fun titleOverrideReplacesRoundHeaderOnReady() = runDesktopComposeUiTest(412, 915) {
        Locale.setDefault(Locale.forLanguageTag("hu"))
        show(ready(0), titleOverride = "Frissített cím")

        onNodeWithText("Frissített cím").assertIsDisplayed()
    }

    @Test
    fun titleOverrideReplacesRoundHeaderOnResult() = runDesktopComposeUiTest(412, 915) {
        Locale.setDefault(Locale.forLanguageTag("hu"))
        show(twoRightOneWrong.copy(kind = RoundKind.PRACTICE), titleOverride = "Frissített gyakorlás")

        onNodeWithText("Frissített gyakorlás").assertIsDisplayed()
    }

    @Test
    fun keyboardShortcutsSelectOptionCheckAndEscapeClose() = runDesktopComposeUiTest(412, 915) {
        Locale.setDefault(Locale.forLanguageTag("hu"))
        val calls = Calls()
        show(ready(0, selected = "B"), calls)
        waitForIdle()

        onRoot().performKeyInput {
            pressKey(Key.Two)
            pressKey(Key.Enter)
            pressKey(Key.Escape)
        }
        assertEquals(listOf("B"), calls.selected)
        assertEquals(1, calls.check)
        assertEquals(1, calls.close)
    }

    @Test
    fun keyboardEnterAdvancesAfterAnswerIsChecked() = runDesktopComposeUiTest(412, 915) {
        Locale.setDefault(Locale.forLanguageTag("hu"))
        val calls = Calls()
        show(ready(0, selected = "B", check = true), calls)
        waitForIdle()

        onRoot().performKeyInput { pressKey(Key.Enter) }
        assertEquals(1, calls.next)
    }
}
