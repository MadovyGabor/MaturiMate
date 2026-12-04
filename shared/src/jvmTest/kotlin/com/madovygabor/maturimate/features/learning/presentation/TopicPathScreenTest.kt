package com.madovygabor.maturimate.features.learning.presentation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runDesktopComposeUiTest
import androidx.compose.ui.unit.dp
import com.madovygabor.maturimate.core.presentation.theme.AppTheme
import com.madovygabor.maturimate.features.learning.domain.model.LearningUnit
import com.madovygabor.maturimate.features.learning.domain.model.PathStep
import com.madovygabor.maturimate.features.learning.domain.model.PracticeKind
import com.madovygabor.maturimate.features.learning.domain.model.StepKind
import com.madovygabor.maturimate.features.learning.domain.model.StepState
import com.madovygabor.maturimate.features.learning.domain.model.TopicLevel
import java.util.Locale
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class TopicPathScreenTest {

    private val defaultLocale: Locale = Locale.getDefault()

    @AfterTest
    fun restoreLocale() = Locale.setDefault(defaultLocale)

    private val jumpLabel = "Ugrás a következő lépésre"

    private fun lesson(id: Long, title: String, state: StepState, group: String? = null) =
        PathStep(LearningUnit.Summary(id, 1L, title, emptyList(), 4, 10, id.toInt(), group), StepKind.LESSON, state)

    private fun mini(id: Long, title: String, state: StepState, group: String? = null) =
        PathStep(LearningUnit.Practice(id, 1L, title, 5, PracticeKind.MINI, 5, 10, id.toInt(), group), StepKind.MINI_TEST, state)

    private fun block(id: Long, title: String, state: StepState, group: String? = null) =
        PathStep(LearningUnit.Practice(id, 1L, title, 8, PracticeKind.TOPIC, 10, 20, id.toInt(), group), StepKind.TOPIC_TEST, state)

    private fun final(id: Long, title: String, state: StepState) =
        PathStep(LearningUnit.Practice(id, 1L, title, 10, PracticeKind.FINAL, 15, 30, id.toInt()), StepKind.FINAL_TEST, state)

    @Test
    fun headerShowsOnlyTheDescriptionUnderTheTitleAndNoProgress() = runDesktopComposeUiTest(width = 400, height = 800) {
        Locale.setDefault(Locale.forLanguageTag("hu"))
        var level by androidx.compose.runtime.mutableStateOf(longPath(current = 2).copy(description = "A beszéd és a nyelv kapcsolata"))
        setContent { AppTheme { TopicPathScreen(level, "Magyar", onBack = {}, onStepClick = {}) } }
        onNodeWithText("A beszéd és a nyelv kapcsolata").assertIsDisplayed()
        // no progress line under the title
        onNodeWithText("1 / 30 lépés kész").assertDoesNotExist()

        level = level.copy(description = null)
        waitForIdle()
        onNodeWithText("A beszéd és a nyelv kapcsolata").assertDoesNotExist()
    }

    @Test
    fun stepsHaveNoStateTagsButSayTheirStateToAScreenReader() = runDesktopComposeUiTest(width = 400, height = 800) {
        Locale.setDefault(Locale.forLanguageTag("hu"))
        val level = TopicLevel.Path(
            "Út", null,
            listOf(
                lesson(1, "Első", StepState.DONE),
                mini(2, "Második", StepState.CURRENT),
                lesson(3, "Harmadik", StepState.TODO),
            ),
        )
        setContent { AppTheme { TopicPathScreen(level, "Magyar", onBack = {}, onStepClick = {}) } }
        onNodeWithText("Kész").assertDoesNotExist()
        onNodeWithText("Következő").assertDoesNotExist()
        // the title is shown as the content has it
        onNodeWithText("Második").assertIsDisplayed()
        val state = onNodeWithText("Második").fetchSemanticsNode().config.getOrNull(androidx.compose.ui.semantics.SemanticsProperties.StateDescription)
        assertEquals("Következő", state)
        val done = onNodeWithText("Első").fetchSemanticsNode().config.getOrNull(androidx.compose.ui.semantics.SemanticsProperties.StateDescription)
        assertEquals("Kész", done)
    }

    private fun hu() = Locale.setDefault(Locale.forLanguageTag("hu"))

    @Test
    fun groupHeadersComeFromTheUnitGroupAndAChangingGroupMakesANewOne() = runDesktopComposeUiTest(width = 400, height = 1400) {
        hu()
        val level = TopicLevel.Path(
            title = "Az ókor irodalma",
            parentTitle = null,
            steps = listOf(
                lesson(1, "Az ókor kultúrái", StepState.DONE, "Ókori kultúrák"),
                mini(2, "Kultúrák", StepState.DONE, "Ókori kultúrák"),
                block(3, "Ókori kultúrák", StepState.CURRENT, "Ókori kultúrák"),
                lesson(4, "Az istenek", StepState.TODO, "Görög mitológia"),
                mini(5, "Istenek", StepState.TODO, "Görög mitológia"),
            ),
        )
        setContent { AppTheme { TopicPathScreen(level, "Magyar", onBack = {}, onStepClick = {}) } }

        // one header on top of the first group and one on the line between the groups
        // (the block test is titled with the group's name, so that name stands twice)
        assertEquals(2, onAllNodesWithText("Ókori kultúrák").fetchSemanticsNodes().size)
        assertEquals(1, onAllNodesWithText("Görög mitológia").fetchSemanticsNodes().size)
        onNodeWithText("Az ókor kultúrái").assertIsDisplayed()
        // the kind of the step is a chip, the amount stands next to it without a dot
        assertEquals(2, onAllNodesWithText("Lecke").fetchSemanticsNodes().size)
        assertEquals(2, onAllNodesWithText("Mini teszt").fetchSemanticsNodes().size)
        assertEquals(1, onAllNodesWithText("Blokk-teszt").fetchSemanticsNodes().size)
        assertTrue(onAllNodesWithText("4 perc").fetchSemanticsNodes().isNotEmpty())
        assertTrue(onAllNodesWithText("5 feladat").fetchSemanticsNodes().isNotEmpty())
        onNodeWithText("Lecke · 4 perc").assertDoesNotExist()
    }

    @Test
    fun theFinalTestWithoutAGroupGetsThePlainDividerAndNoHeader() = runDesktopComposeUiTest(width = 400, height = 1400) {
        hu()
        val level = TopicLevel.Path(
            title = "Az ókor irodalma",
            parentTitle = null,
            steps = listOf(
                lesson(1, "Kultúrák", StepState.DONE, "Ókori kultúrák"),
                block(2, "Ókori kultúrák", StepState.DONE, "Ókori kultúrák"),
                final(3, "Az ókor irodalma", StepState.CURRENT),
            ),
        )
        setContent { AppTheme { TopicPathScreen(level, "Magyar", onBack = {}, onStepClick = {}) } }

        // the group name stands on the first header and on the block test; the final test's title is the topic's
        assertEquals(2, onAllNodesWithText("Ókori kultúrák").fetchSemanticsNodes().size)
        // the topic's name: the screen title and the final test card
        assertEquals(2, onAllNodesWithText("Az ókor irodalma").fetchSemanticsNodes().size)
        assertEquals(1, onAllNodesWithText("Záró teszt").fetchSemanticsNodes().size)
        onNodeWithText("Záró teszt").assertIsDisplayed()
    }

    @Test
    fun noHeaderShowsWithoutGroupsAndTheTitleIsShownAsItIs() = runDesktopComposeUiTest(width = 400, height = 1400) {
        hu()
        val level = TopicLevel.Path(
            title = "Út",
            parentTitle = null,
            steps = listOf(
                lesson(1, "Mini teszt: Első", StepState.DONE),
                block(2, "Blokk", StepState.CURRENT),
                lesson(3, "Harmadik", StepState.TODO),
            ),
        )
        setContent { AppTheme { TopicPathScreen(level, "Magyar", onBack = {}, onStepClick = {}) } }

        // no parsing: the title is not changed, and nothing but the three cards and their chips is there
        onNodeWithText("Mini teszt: Első").assertIsDisplayed()
        onNodeWithText("Blokk").assertIsDisplayed()
        assertEquals(1, onAllNodesWithText("Blokk-teszt").fetchSemanticsNodes().size)
    }

    private fun longPath(current: Int, total: Int = 30) = TopicLevel.Path(
        title = "Hosszú út",
        parentTitle = null,
        steps = (1..total).map { i ->
            lesson(i.toLong(), "Lépés $i", if (i < current) StepState.DONE else if (i == current) StepState.CURRENT else StepState.TODO)
        },
    )

    @Test
    fun jumpButtonShowsOnlyWhenTheCurrentStepIsOutOfSightAndScrollsItToTheMiddle() = runDesktopComposeUiTest(width = 400, height = 600) {
        Locale.setDefault(Locale.forLanguageTag("hu"))
        setContent { AppTheme { TopicPathScreen(longPath(current = 25), "Magyar", onBack = {}, onStepClick = {}) } }

        // the list does not scroll by itself: the current step is below the window and the button says so
        onNodeWithText("Lépés 25").assertDoesNotExist()
        onNodeWithText(jumpLabel).assertIsDisplayed()

        onNodeWithText(jumpLabel).performClick()
        waitUntil(timeoutMillis = 5_000) { onAllNodesWithText("Lépés 25").fetchSemanticsNodes().isNotEmpty() }
        waitUntil(timeoutMillis = 5_000) { onAllNodesWithText(jumpLabel).fetchSemanticsNodes().isEmpty() }
        val bounds = onNodeWithText("Lépés 25").getUnclippedBoundsInRoot()
        // the step sits in the middle of the list, not at its top or its bottom edge
        assertTrue(bounds.top > 150.dp && bounds.bottom < 450.dp, "current step at $bounds")
    }

    @Test
    fun noJumpButtonWhenTheCurrentStepIsVisibleOrThereIsNone() = runDesktopComposeUiTest(width = 400, height = 600) {
        Locale.setDefault(Locale.forLanguageTag("hu"))
        var level by androidx.compose.runtime.mutableStateOf(longPath(current = 2))
        setContent { AppTheme { TopicPathScreen(level, "Magyar", onBack = {}, onStepClick = {}) } }
        onNodeWithText("Lépés 2").assertIsDisplayed()
        onNodeWithText(jumpLabel).assertDoesNotExist()

        // all steps done: no current step, no button
        level = longPath(current = 31)
        waitForIdle()
        onNodeWithText(jumpLabel).assertDoesNotExist()
    }
}
