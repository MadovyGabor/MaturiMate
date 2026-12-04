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
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class TopicPathScreenTest {

    private val defaultLocale: Locale = Locale.getDefault()

    @AfterTest
    fun restoreLocale() = Locale.setDefault(defaultLocale)

    private val jumpLabel = "Ugrás a következő lépésre"

    private fun lesson(id: Long, title: String, state: StepState) =
        PathStep(LearningUnit.Summary(id, 1L, title, emptyList(), 4, 10, id.toInt()), StepKind.LESSON, state)

    private fun mini(id: Long, title: String, state: StepState) =
        PathStep(LearningUnit.Practice(id, 1L, title, 5, PracticeKind.MINI, 5, 10, id.toInt()), StepKind.MINI_TEST, state)

    private fun block(id: Long, title: String, state: StepState) =
        PathStep(LearningUnit.Practice(id, 1L, title, 8, PracticeKind.TOPIC, 10, 20, id.toInt()), StepKind.TOPIC_TEST, state)

    @Test
    fun splitStepTitleTakesTheGroupOutOfTheTitle() {
        assertEquals(StepTitle("Ókori kultúrák", "Mini teszt: a görög"), splitStepTitle("Ókori kultúrák · Mini teszt: a görög", "Az ókor irodalma"))
        // the topic's own name is no group, but is still left out of the title
        assertEquals(StepTitle(null, "Záró teszt"), splitStepTitle("Az ókor irodalma · Záró teszt", "Az ókor irodalma"))
        assertEquals(StepTitle(null, "Csak cím"), splitStepTitle("Csak cím", "Az ókor irodalma"))
        assertNull(splitStepTitle(" · x", "T").group)
    }

    @Test
    fun stepCardTitleLeavesOutTheTypePrefixAndNamesBlockAndFinalTests() {
        assertEquals("A kommunikáció folyamata", stepCardTitle(StepKind.MINI_TEST, "Mini teszt: a kommunikáció folyamata", "A kommunikáció", "T"))
        assertEquals("Prvý krok", stepCardTitle(StepKind.MINI_TEST, "Mini test: prvý krok", null, "T"))
        assertEquals("A kommunikáció", stepCardTitle(StepKind.TOPIC_TEST, "Blokk-teszt", "A kommunikáció", "T"))
        assertEquals("Az ókor irodalma", stepCardTitle(StepKind.FINAL_TEST, "Záró teszt", null, "Az ókor irodalma"))
        assertEquals("Skupina", stepCardTitle(StepKind.TOPIC_TEST, "Blokkový test", "Skupina", "T"))
        // a lesson keeps its title, and a title that only starts like a type is left alone
        assertEquals("Mini teszt: nem lecke", stepCardTitle(StepKind.LESSON, "Mini teszt: nem lecke", null, "T"))
        assertEquals("Mini tesztek világa", stepCardTitle(StepKind.MINI_TEST, "Mini tesztek világa", null, "T"))
    }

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
                mini(2, "Mini teszt: második", StepState.CURRENT),
                lesson(3, "Harmadik", StepState.TODO),
            ),
        )
        setContent { AppTheme { TopicPathScreen(level, "Magyar", onBack = {}, onStepClick = {}) } }
        onNodeWithText("Kész").assertDoesNotExist()
        onNodeWithText("Következő").assertDoesNotExist()
        // the type prefix is not repeated in the title, and its first letter is a capital
        onNodeWithText("Második").assertIsDisplayed()
        val state = onNodeWithText("Második").fetchSemanticsNode().config.getOrNull(androidx.compose.ui.semantics.SemanticsProperties.StateDescription)
        assertEquals("Következő", state)
        val done = onNodeWithText("Első").fetchSemanticsNode().config.getOrNull(androidx.compose.ui.semantics.SemanticsProperties.StateDescription)
        assertEquals("Kész", done)
    }

    @Test
    fun groupNamesStandOnTheLinesAndThePrefixIsNotRepeated() = runDesktopComposeUiTest(width = 400, height = 1200) {
        Locale.setDefault(Locale.forLanguageTag("hu"))
        val level = TopicLevel.Path(
            title = "Az ókor irodalma",
            parentTitle = null,
            steps = listOf(
                lesson(1, "Ókori kultúrák · Az ókor kultúrái", StepState.DONE),
                mini(2, "Ókori kultúrák · Mini teszt: kultúrák", StepState.DONE),
                block(3, "Ókori kultúrák · Blokk-teszt", StepState.CURRENT),
                lesson(4, "Görög mitológia · Az istenek", StepState.TODO),
                mini(5, "Görög mitológia · Mini teszt: istenek", StepState.TODO),
            ),
        )
        setContent { AppTheme { TopicPathScreen(level, "Magyar", onBack = {}, onStepClick = {}) } }

        // one header on top of the first group and one on the line between the groups
        // (the block test of a group is titled with the group's name, so the name stands twice)
        assertEquals(2, onAllNodesWithText("Ókori kultúrák").fetchSemanticsNodes().size)
        assertEquals(1, onAllNodesWithText("Görög mitológia").fetchSemanticsNodes().size)
        onNodeWithText("Az ókor kultúrái").assertIsDisplayed()
        onNodeWithText("Ókori kultúrák · Az ókor kultúrái").assertDoesNotExist()
        onNodeWithText("Görög mitológia · Az istenek").assertDoesNotExist()
        // the kind of the step is a chip, the amount stands next to it without a dot
        assertEquals(2, onAllNodesWithText("Lecke").fetchSemanticsNodes().size)
        assertEquals(2, onAllNodesWithText("Mini teszt").fetchSemanticsNodes().size)
        assertEquals(1, onAllNodesWithText("Blokk-teszt").fetchSemanticsNodes().size)
        assertTrue(onAllNodesWithText("4 perc").fetchSemanticsNodes().isNotEmpty())
        assertTrue(onAllNodesWithText("5 feladat").fetchSemanticsNodes().isNotEmpty())
        onNodeWithText("Lecke · 4 perc").assertDoesNotExist()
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
