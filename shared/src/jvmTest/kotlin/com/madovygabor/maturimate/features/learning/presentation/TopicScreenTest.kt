package com.madovygabor.maturimate.features.learning.presentation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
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
import maturimate.shared.generated.resources.common_back
import maturimate.shared.generated.resources.learning_load_error
import maturimate.shared.generated.resources.learning_parts_hint
import maturimate.shared.generated.resources.learning_path_empty
import maturimate.shared.generated.resources.learning_search_open
import maturimate.shared.generated.resources.learning_topics_hint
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
                PathStep(test(2, "Villámteszt", PracticeKind.MINI), StepKind.MINI_TEST, StepState.CURRENT),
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
                "Villámteszt",
                "Témazáró",
                "3 perc",
            )
        }
        expectedTexts.forEach { text ->
            val node = onNodeWithText(text)
            node.assertIsDisplayed()
            val bounds = node.getUnclippedBoundsInRoot()
            assertTrue(bounds.bottom - bounds.top > 0.dp, "Expected '$text' to have non-zero height, was ${bounds.bottom - bounds.top}")
        }
        onNodeWithText("Villámteszt").performClick()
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

        // the wide card has the name and the description; the ring tells how far the student has got, no meta line
        onNodeWithText("Hasonlat és metafora").assertIsDisplayed()
        onNodeWithText("2 lecke · 1 teszt").assertDoesNotExist()
        onNodeWithContentDescription("1 / 3 lépés kész").assertIsDisplayed()
        onNodeWithText("Szóképek").performClick()
        assertEquals(11L, opened)
    }

    @Test
    fun phoneBranchCardHasTheMetaLineAndNoDescription() = runDesktopComposeUiTest(width = 400, height = 800) {
        Locale.setDefault(Locale.forLanguageTag("hu"))
        val branch = TopicLevel.Branch(
            title = "Nyelvtan",
            parentTitle = null,
            topics = listOf(TopicSummary(Topic(11, null, 10, "Szóképek", "Hasonlat és metafora", 1), lessons = 2, steps = StepCount(1, 3))),
        )
        setContent {
            AppTheme {
                TopicContent(TopicUiState.Ready(branch), "Magyar", onBack = {}, onTopicClick = {}, onStepClick = {}, onRetry = {})
            }
        }
        onNodeWithText("2 lecke · 1 teszt").assertIsDisplayed()
        onNodeWithText("Hasonlat és metafora").assertDoesNotExist()
    }

    @Test
    fun topicGridHasThreeColumnsInAVeryWidePaneAndTwoInAMediumOne() {
        fun firstRowTops(width: Int): Int {
            var distinctLefts = 0
            runDesktopComposeUiTest(width = width, height = 800) {
                Locale.setDefault(Locale.forLanguageTag("hu"))
                val topics = (1..3).map { TopicSummary(Topic(10L + it, null, 10, "Téma $it", "Leírás $it", it), lessons = 1, steps = StepCount(0, 2)) }
                setContent {
                    AppTheme {
                        TopicContent(TopicUiState.Ready(TopicLevel.Branch("Nyelvtan", null, topics)), "Magyar", onBack = {}, onTopicClick = {}, onStepClick = {}, onRetry = {})
                    }
                }
                val boxes = (1..3).map { onNodeWithText("Téma $it").getUnclippedBoundsInRoot() }
                // cards of the first grid row share one top
                distinctLefts = boxes.count { it.top == boxes[0].top }
            }
            return distinctLefts
        }
        assertEquals(3, firstRowTops(1300))
        assertEquals(2, firstRowTops(900))
    }

    @Test
    fun partCardSaysTheStepsOnceAndCountsTopicsInTheMeta() = runDesktopComposeUiTest(width = 400, height = 800) {
        Locale.setDefault(Locale.forLanguageTag("hu"))
        val branch = TopicLevel.Branch(
            title = null,
            parentTitle = null,
            topics = listOf(TopicSummary(Topic(10, 1, null, "Nyelvtan", "Hangtan és mondattan", 1), childTopics = 18, lessons = 2, steps = StepCount(1, 392))),
        )
        setContent {
            AppTheme {
                SubjectPartsContent(TopicUiState.Ready(branch), "Magyar", onBack = {}, onPartClick = {}, onRetry = {})
            }
        }
        onNodeWithText("18 téma").assertIsDisplayed()
        onNodeWithText("Hangtan és mondattan").assertIsDisplayed()
        // the steps are said once, in the progress, with the unit
        onNodeWithContentDescription("1 / 392 lépés kész").assertIsDisplayed()
        onNodeWithText("18 téma · 392 lépés").assertDoesNotExist()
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
                SubjectPartsContent(
                    state = TopicUiState.Ready(parts),
                    subjectName = "Magyar",
                    onBack = {},
                    onPartClick = {},
                    onRetry = {},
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
                SubjectPartsContent(
                    state = TopicUiState.Ready(emptyParts),
                    subjectName = "Magyar",
                    onBack = { backed++ },
                    onPartClick = {},
                    onRetry = {},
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
    fun embeddedPathHasNoBackRow() = runDesktopComposeUiTest(width = 1280, height = 800) {
        Locale.setDefault(Locale.forLanguageTag("hu"))
        val path = TopicLevel.Path(
            title = "Szóképek",
            parentTitle = "Nyelvtan",
            steps = listOf(PathStep(lesson(1, "Mi a szókép?"), StepKind.LESSON, StepState.CURRENT)),
        )
        var embedded by mutableStateOf(true)
        setContent {
            AppTheme {
                TopicContent(
                    state = TopicUiState.Ready(path),
                    subjectName = "Magyar",
                    onBack = {},
                    onTopicClick = {},
                    onStepClick = {},
                    onRetry = {},
                    embedded = embedded,
                )
            }
        }
        val back = runBlocking { getString(Res.string.common_back) }
        onNodeWithText("Szóképek").assertIsDisplayed()
        onNodeWithContentDescription(back).assertDoesNotExist()
        embedded = false
        waitForIdle()
        onNodeWithContentDescription(back).assertExists()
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

    private fun branch() = TopicLevel.Branch(
        title = "Nyelvtan",
        parentTitle = null,
        topics = listOf(
            TopicSummary(Topic(11, null, 10, "Szóképek", null, 1), lessons = 1, steps = StepCount(0, 2)),
            TopicSummary(Topic(12, null, 10, "Mondattan", null, 2), lessons = 1, steps = StepCount(0, 2)),
        ),
    )

    @Test
    fun embeddedBranchShowsOnlyTheTopicsUnderThePartSwitcher() = runDesktopComposeUiTest(width = 1280, height = 800) {
        Locale.setDefault(Locale.forLanguageTag("hu"))
        var opened: TopicSummary? = null
        setContent {
            AppTheme {
                TopicContent(
                    state = TopicUiState.Ready(branch()),
                    subjectName = "Magyar",
                    onBack = {},
                    onTopicClick = { opened = it },
                    onStepClick = {},
                    onRetry = {},
                    embedded = true,
                )
            }
        }

        val searchOpen = runBlocking { getString(Res.string.learning_search_open) }
        // the switcher above already names the part and holds the search
        onNodeWithText("Nyelvtan").assertDoesNotExist()
        onNodeWithText("Magyar").assertDoesNotExist()
        onNodeWithContentDescription(searchOpen).assertDoesNotExist()
        // the hint is shown once, between the switcher and the grid
        val hint = runBlocking { getString(Res.string.learning_topics_hint) }
        onNodeWithText(hint).assertIsDisplayed()
        onNodeWithText("Szóképek").performClick()
        assertEquals(11L, opened?.topic?.id)
    }

    @Test
    fun embeddedLoadingAndFailedStatesHaveNoBackRow() = runDesktopComposeUiTest(width = 1280, height = 800) {
        Locale.setDefault(Locale.forLanguageTag("hu"))
        var state by mutableStateOf<TopicUiState>(TopicUiState.Failed)
        setContent {
            AppTheme {
                TopicContent(
                    state = state,
                    subjectName = "Magyar",
                    onBack = {},
                    onTopicClick = {},
                    onStepClick = {},
                    onRetry = {},
                    embedded = true,
                )
            }
        }
        val back = runBlocking { getString(Res.string.common_back) }
        val error = runBlocking { getString(Res.string.learning_load_error) }
        onNodeWithText(error).assertIsDisplayed()
        onNodeWithContentDescription(back).assertDoesNotExist()
        state = TopicUiState.Loading
        waitForIdle()
        onNodeWithContentDescription(back).assertDoesNotExist()
    }

    @Test
    fun partsWithoutBackRowStillShowThePartCards() = runDesktopComposeUiTest(width = 1280, height = 800) {
        Locale.setDefault(Locale.forLanguageTag("hu"))
        var opened: TopicSummary? = null
        setContent {
            AppTheme {
                SubjectPartsContent(
                    state = TopicUiState.Ready(
                        TopicLevel.Branch(
                            title = null,
                            parentTitle = null,
                            topics = listOf(
                                TopicSummary(Topic(10, 1, null, "Nyelvtan", null, 1), lessons = 1, steps = StepCount(0, 2), childTopics = 1),
                                TopicSummary(Topic(20, 1, null, "Irodalom", null, 2), lessons = 1, steps = StepCount(0, 2), childTopics = 1),
                            ),
                        )
                    ),
                    subjectName = "Magyar",
                    onBack = {},
                    onPartClick = { opened = it },
                    onRetry = {},
                    showBackRow = false,
                )
            }
        }
        val back = runBlocking { getString(Res.string.common_back) }
        onNodeWithContentDescription(back).assertDoesNotExist()
        val nyelvtan = onNodeWithText("Nyelvtan").getUnclippedBoundsInRoot()
        val irodalom = onNodeWithText("Irodalom").getUnclippedBoundsInRoot()
        assertEquals(nyelvtan.top, irodalom.top, "Expected the two parts side by side")
        onNodeWithText("Irodalom").performClick()
        assertEquals(20L, opened?.topic?.id)
    }

    @Test
    fun widePathStaysOneColumnWithItsTextHeader() = runDesktopComposeUiTest(width = 1280, height = 800) {
        Locale.setDefault(Locale.forLanguageTag("hu"))
        val path = TopicLevel.Path(
            title = "Szóképek",
            parentTitle = "Nyelvtan",
            steps = listOf(
                PathStep(lesson(1, "Mi a szókép?"), StepKind.LESSON, StepState.DONE),
                PathStep(test(2, "Villámteszt", PracticeKind.MINI), StepKind.MINI_TEST, StepState.CURRENT),
            ),
        )
        setContent {
            AppTheme {
                TopicContent(
                    state = TopicUiState.Ready(path),
                    subjectName = "Magyar",
                    onBack = {},
                    onTopicClick = {},
                    onStepClick = {},
                    onRetry = {},
                )
            }
        }
        val title = onNodeWithText("Szóképek").getUnclippedBoundsInRoot()
        val firstStep = onNodeWithText("Mi a szókép?", useUnmergedTree = true).getUnclippedBoundsInRoot()
        // no side panel: the steps come below the header, not beside it
        assertTrue(firstStep.top > title.bottom, "Expected the steps below the title ($title, $firstStep)")
        onNodeWithText("Nyelvtan").assertIsDisplayed()
    }
}
