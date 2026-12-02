package com.madovygabor.maturimate.features.learning.presentation

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runDesktopComposeUiTest
import androidx.compose.ui.unit.dp
import com.madovygabor.maturimate.core.presentation.theme.AppTheme
import com.madovygabor.maturimate.features.learning.domain.TopicSearchHit
import com.madovygabor.maturimate.features.learning.domain.model.LearningUnit
import com.madovygabor.maturimate.features.learning.domain.model.PathStep
import com.madovygabor.maturimate.features.learning.domain.model.PracticeKind
import com.madovygabor.maturimate.features.learning.domain.model.StepCount
import com.madovygabor.maturimate.features.learning.domain.model.StepKind
import com.madovygabor.maturimate.features.learning.domain.model.StepState
import com.madovygabor.maturimate.features.learning.domain.model.Topic
import com.madovygabor.maturimate.features.learning.domain.model.TopicLevel
import com.madovygabor.maturimate.features.learning.domain.model.TopicSummary
import kotlinx.coroutines.runBlocking
import maturimate.shared.generated.resources.Res
import maturimate.shared.generated.resources.learning_parts_hint
import maturimate.shared.generated.resources.learning_path_empty
import maturimate.shared.generated.resources.learning_search_open
import maturimate.shared.generated.resources.learning_step_done
import maturimate.shared.generated.resources.learning_step_next
import maturimate.shared.generated.resources.learning_topics_empty
import org.jetbrains.compose.resources.getString
import java.util.Locale
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class TopicScreenTest {

    private val defaultLocale: Locale = Locale.getDefault()

    @AfterTest
    fun restoreLocale() = Locale.setDefault(defaultLocale)

    private fun lesson(id: Long, title: String) =
        LearningUnit.Summary(id, 11, title, emptyList(), estimatedMinutes = 3, xpReward = 10, sortOrder = id.toInt())

    private fun test(id: Long, title: String, kind: PracticeKind) =
        LearningUnit.Practice(id, 11, title, 2, kind, roundSize = 3, xpReward = 10, sortOrder = id.toInt())

    @Test
    fun pathShowsTheStepsWithTheirState() = runDesktopComposeUiTest(width = 412, height = 915) {
        Locale.setDefault(Locale.forLanguageTag("hu"))
        val path = TopicLevel.Path(
            title = "Szóképek",
            parentTitle = "Nyelvtan",
            steps = listOf(
                PathStep(lesson(1, "Mi a szókép?"), StepKind.LESSON, StepState.DONE),
                PathStep(test(2, "Mini teszt", PracticeKind.MINI), StepKind.MINI_TEST, StepState.CURRENT),
                PathStep(test(3, "Témazáró", PracticeKind.TOPIC), StepKind.TOPIC_TEST, StepState.TODO),
            ),
        )
        var clicked = 0
        setContent {
            AppTheme {
                TopicContent(
                    state = TopicUiState.Ready(path),
                    subjectName = "Magyar",
                    onBack = {},
                    onTopicClick = {},
                    onStepClick = { clicked++ },
                    onRetry = {},
                )
            }
        }

        onNodeWithText("Szóképek").assertIsEnabled()
        onNodeWithText("Nyelvtan").assertIsEnabled()
        // every step title, state tag, and meta must be displayed with non-zero height
        val expectedTexts = runBlocking {
            listOf(
                "Mi a szókép?",
                "Mini teszt",
                "Témazáró",
                getString(Res.string.learning_step_done),
                getString(Res.string.learning_step_next),
                "Lecke · 3 perc",
            )
        }
        expectedTexts.forEach { text ->
            val node = onNodeWithText(text)
            node.assertIsDisplayed()
            val bounds = node.getUnclippedBoundsInRoot()
            assertTrue(bounds.bottom - bounds.top > 0.dp, "Expected '$text' to have non-zero height, was ${bounds.bottom - bounds.top}")
        }
        onNodeWithText("Mini teszt").performClick()
        assertEquals(1, clicked)
    }

    @Test
    fun branchListsTheTopics() = runDesktopComposeUiTest {
        Locale.setDefault(Locale.forLanguageTag("hu"))
        val branch = TopicLevel.Branch(
            title = "Nyelvtan",
            parentTitle = null,
            topics = listOf(TopicSummary(Topic(11, null, 10, "Szóképek", "Hasonlat és metafora", 1), lessons = 2, steps = StepCount(1, 3))),
        )
        var opened: Long? = null
        setContent {
            AppTheme {
                TopicContent(TopicUiState.Ready(branch), "Magyar", onBack = {}, onTopicClick = { opened = it.topic.id }, onStepClick = {}, onRetry = {})
            }
        }

        // the card tells what the topic is about, what is in it and how far the student has got
        onNodeWithText("Hasonlat és metafora").assertIsDisplayed()
        onNodeWithText("2 lecke · 1 teszt").assertIsDisplayed()
        onNodeWithContentDescription("1 / 3 lépés kész").assertIsDisplayed()
        onNodeWithText("Szóképek").performClick()
        assertEquals(11L, opened)
    }

    @Test
    fun branchRendersSectionHeadersAndSpotlightSearchDialog() = runDesktopComposeUiTest {
        Locale.setDefault(Locale.forLanguageTag("hu"))
        val branch = TopicLevel.Branch(
            title = "Irodalom",
            parentTitle = null,
            topics = listOf(
                TopicSummary(Topic(11, null, 10, "Petőfi Sándor", "Líra", 1, section = "Romantika"), lessons = 2, steps = StepCount(1, 3)),
            ),
        )
        var pickedHit: TopicSearchHit? = null
        setContent {
            AppTheme {
                TopicContent(
                    state = TopicUiState.Ready(branch),
                    subjectName = "Magyar",
                    onBack = {},
                    onTopicClick = {},
                    onStepClick = {},
                    onRetry = {},
                    searchQuery = "meta",
                    searchHits = listOf(TopicSearchHit(1L, listOf(10L, 11L), "Petőfi Sándor", "Irodalom", "metafora")),
                    onSearchHitClick = { pickedHit = it },
                )
            }
        }

        onNodeWithText("ROMANTIKA").assertIsDisplayed()
        onNodeWithText("metafora").assertDoesNotExist()
        runBlocking { onNodeWithContentDescription(getString(Res.string.learning_search_open)).performClick() }
        onNodeWithText("metafora").assertIsDisplayed()
        onNodeWithText("metafora").performClick()
        assertEquals(11L, pickedHit?.topicIds?.last())
    }

    @Test
    fun subjectPartsDoesNotShowSearchFabEvenWithTopics() = runDesktopComposeUiTest {
        Locale.setDefault(Locale.forLanguageTag("hu"))
        val parts = TopicLevel.Branch(
            title = null,
            parentTitle = null,
            topics = listOf(
                TopicSummary(Topic(10, 1L, null, "Irodalom", null, 1), childTopics = 2, lessons = 2, steps = StepCount(0, 4)),
            ),
        )
        setContent {
            AppTheme {
                TopicContent(
                    state = TopicUiState.Ready(parts),
                    subjectName = "Magyar",
                    onBack = {},
                    onTopicClick = {},
                    onStepClick = {},
                    onRetry = {},
                    isSubjectParts = true,
                )
            }
        }

        onNodeWithText("Irodalom").assertIsDisplayed()
        runBlocking { onNodeWithContentDescription(getString(Res.string.learning_search_open)).assertDoesNotExist() }
    }

    @Test
    fun backRowLabelIsClickableAndSubjectPartsUsesDedicatedHint() = runDesktopComposeUiTest {
        Locale.setDefault(Locale.forLanguageTag("hu"))
        var backed = 0
        val emptyParts = TopicLevel.Branch(title = null, parentTitle = null, topics = emptyList())
        setContent {
            AppTheme {
                TopicContent(
                    state = TopicUiState.Ready(emptyParts),
                    subjectName = "Magyar",
                    onBack = { backed++ },
                    onTopicClick = {},
                    onStepClick = {},
                    onRetry = {},
                    isSubjectParts = true,
                )
            }
        }

        runBlocking {
            onNodeWithText(getString(Res.string.learning_parts_hint)).assertIsDisplayed()
            onNodeWithText(getString(Res.string.learning_topics_empty)).assertIsDisplayed()
        }
        onNodeWithText("Magyar").performClick()
        assertEquals(1, backed)
    }

    @Test
    fun emptyPathShowsDedicatedEmptyMessage() = runDesktopComposeUiTest {
        Locale.setDefault(Locale.forLanguageTag("hu"))
        val emptyPath = TopicLevel.Path(title = "Üres", parentTitle = "Nyelvtan", steps = emptyList())
        setContent {
            AppTheme {
                TopicContent(
                    state = TopicUiState.Ready(emptyPath),
                    subjectName = "Magyar",
                    onBack = {},
                    onTopicClick = {},
                    onStepClick = {},
                    onRetry = {},
                )
            }
        }

        runBlocking { onNodeWithText(getString(Res.string.learning_path_empty)).assertIsDisplayed() }
    }
}
