package com.madovygabor.maturimate.core.presentation.uiComponents

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.runDesktopComposeUiTest
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.madovygabor.maturimate.core.presentation.theme.AppTheme
import kotlinx.coroutines.runBlocking
import maturimate.shared.generated.resources.Res
import maturimate.shared.generated.resources.test_result_collapsed
import maturimate.shared.generated.resources.test_result_expanded
import maturimate.shared.generated.resources.test_state_correct
import maturimate.shared.generated.resources.test_state_empty
import maturimate.shared.generated.resources.test_state_wrong
import org.jetbrains.compose.resources.getString
import java.util.Locale
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class TaskComponentsAccessibilityTest {

    private val defaultLocale: Locale = Locale.getDefault()

    @AfterTest
    fun restoreLocale() = Locale.setDefault(defaultLocale)

    @Test
    fun answerControlsExposeLocalizedStateDescriptions() = runDesktopComposeUiTest {
        Locale.setDefault(Locale.forLanguageTag("hu"))
        val correctText = runBlocking { getString(Res.string.test_state_correct) }
        val wrongText = runBlocking { getString(Res.string.test_state_wrong) }
        val emptyText = runBlocking { getString(Res.string.test_state_empty) }
        setContent {
            AppTheme {
                Column {
                    AppAnswerOption("A", "OptRight", AnswerState.CORRECT, {})
                    AppTrueFalseCard("Igaz", Icons.Rounded.Check, AnswerState.WRONG, {})
                    AppMatchPair("Prompt", "Answer", "válassz", active = false, AnswerState.CORRECT, {})
                    AppGapField("válasz", {}, description = "1. hézag", state = AnswerState.WRONG, readOnly = true)
                    AppGapSlot(2, null, AnswerState.DEFAULT, {}, description = "2. hézag")
                    AppTextField("szöveg", {}, label = null, readOnly = true, correct = true)
                }
            }
        }

        assertEquals(correctText, onNodeWithText("OptRight").fetchSemanticsNode().config.getOrNull(SemanticsProperties.StateDescription))
        assertEquals(wrongText, onNodeWithText("Igaz").fetchSemanticsNode().config.getOrNull(SemanticsProperties.StateDescription))
        assertEquals(correctText, onNodeWithText("Prompt").fetchSemanticsNode().config.getOrNull(SemanticsProperties.StateDescription))
        assertEquals(wrongText, onNodeWithContentDescription("1. hézag").fetchSemanticsNode().config.getOrNull(SemanticsProperties.StateDescription))
        assertEquals(emptyText, onNodeWithContentDescription("2. hézag").fetchSemanticsNode().config.getOrNull(SemanticsProperties.StateDescription))
        assertEquals(correctText, onNodeWithText("szöveg").fetchSemanticsNode().config.getOrNull(SemanticsProperties.StateDescription))
    }

    @Test
    fun disabledChoiceChipRejectsClicksAndGapFieldHas48DpTouchTargetAndImeAction() = runDesktopComposeUiTest {
        Locale.setDefault(Locale.forLanguageTag("hu"))
        var chipClicks = 0
        var imeCalls = 0
        setContent {
            AppTheme {
                Column {
                    AppChoiceChip("Letiltott", selected = false, onClick = { chipClicks++ }, enabled = false)
                    AppGapField("x", {}, description = "1. hézag", imeAction = ImeAction.Done, onImeAction = { imeCalls++ })
                }
            }
        }

        onNodeWithText("Letiltott").assertIsNotEnabled().performClick()
        assertEquals(0, chipClicks)

        onNodeWithContentDescription("1. hézag")
            .assertHeightIsAtLeast(48.dp)
            .performImeAction()
        assertEquals(1, imeCalls)
    }

    @Test
    fun resultRowUpdatesStateDescriptionWhenExpanded() = runDesktopComposeUiTest {
        Locale.setDefault(Locale.forLanguageTag("hu"))
        val wrong = runBlocking { getString(Res.string.test_state_wrong) }
        val collapsed = runBlocking { getString(Res.string.test_result_collapsed) }
        val expanded = runBlocking { getString(Res.string.test_result_expanded) }
        setContent {
            AppTheme {
                AppResultRow(
                    correct = false,
                    title = "Kérdés szövege",
                    lines = listOf(FeedbackLine("Jó válasz:", "metafora")),
                )
            }
        }

        onNodeWithText("Kérdés szövege").let { node ->
            assertEquals("$wrong, $collapsed", node.fetchSemanticsNode().config.getOrNull(SemanticsProperties.StateDescription))
            node.performClick()
            assertEquals("$wrong, $expanded", node.fetchSemanticsNode().config.getOrNull(SemanticsProperties.StateDescription))
        }
    }

    @Test
    fun feedbackSheetKeepsNextButtonVisibleWhenLinesOverflow() = runDesktopComposeUiTest(412, 260) {
        var clicked = 0
        setContent {
            AppTheme {
                Box(Modifier.heightIn(max = 260.dp)) {
                    AppFeedbackSheet(
                        correct = false,
                        title = "Nem egészen.",
                        lines = (1..12).map { FeedbackLine("Tipp $it:", "Hosszú magyarázat sor $it") },
                        buttonText = "Tovább",
                        onNext = { clicked++ },
                    )
                }
            }
        }

        onNodeWithText("Tovább").assertIsDisplayed().performClick()
        assertEquals(1, clicked)
    }
}
