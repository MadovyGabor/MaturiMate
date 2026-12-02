package com.madovygabor.maturimate.features.learning.presentation.test

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.runDesktopComposeUiTest
import androidx.compose.ui.text.TextLayoutResult
import maturimate.shared.generated.resources.Res
import maturimate.shared.generated.resources.test_wrong
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class TestScreenMatchingOrderingTest : TestScreenTestBase() {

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
    fun aWrongPairShowsWhatBelongsToIt() = runDesktopComposeUiTest(412, 915) {
        Locale.setDefault(Locale.forLanguageTag("hu"))
        show(ready(3, choices = mapOf(1 to "B", 2 to "A"), check = true))

        onNodeWithText("Helyes: hasonlat").assertIsDisplayed()
        onNodeWithText("Helyes: metafora").assertIsDisplayed()
    }
}
