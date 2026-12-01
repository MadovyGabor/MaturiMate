package com.madovygabor.maturimate.features.learning.presentation

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.runDesktopComposeUiTest
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class TestScreenGapsTest : TestScreenTestBase() {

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
}
