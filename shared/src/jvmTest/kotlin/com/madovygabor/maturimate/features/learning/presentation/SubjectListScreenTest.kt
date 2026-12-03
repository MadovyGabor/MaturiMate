package com.madovygabor.maturimate.features.learning.presentation

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runDesktopComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.madovygabor.maturimate.core.presentation.theme.AppTheme
import com.madovygabor.maturimate.core.presentation.theme.LocalMotion
import com.madovygabor.maturimate.core.presentation.theme.Motion
import com.madovygabor.maturimate.features.learning.domain.model.StepCount
import com.madovygabor.maturimate.features.learning.domain.model.SubjectProgress
import com.madovygabor.maturimate.features.userProfile.domain.CatalogSubject
import kotlinx.coroutines.runBlocking
import maturimate.shared.generated.resources.Res
import maturimate.shared.generated.resources.learning_load_error
import maturimate.shared.generated.resources.learning_ring_description
import maturimate.shared.generated.resources.learning_search_placeholder
import maturimate.shared.generated.resources.learning_subject_steps
import maturimate.shared.generated.resources.learning_subjects_empty
import maturimate.shared.generated.resources.learning_subjects_title
import maturimate.shared.generated.resources.subjects_coming_soon
import org.jetbrains.compose.resources.getString
import java.util.Locale
import kotlin.math.abs
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class SubjectListScreenTest {

    private val defaultLocale: Locale = Locale.getDefault()

    @AfterTest
    fun restoreLocale() = Locale.setDefault(defaultLocale)

    @Test
    fun subjectWithoutContentIsComingSoonAndCannotBeOpened() = runDesktopComposeUiTest(width = 412, height = 915) {
        Locale.setDefault(Locale.forLanguageTag("hu"))
        val cards = listOf(
            SubjectCard(CatalogSubject.HUNGARIAN, SubjectProgress(1, "HU_MJL", parts = 2, steps = StepCount(1, 4))),
            SubjectCard(CatalogSubject.MATHEMATICS, null),
        )
        var opened: CatalogSubject? = null
        setContent {
            AppTheme { SubjectListContent(SubjectListUiState.Ready(cards), onSubjectClick = { opened = it }, onRetry = {}) }
        }

        runBlocking { onNodeWithText(getString(Res.string.subjects_coming_soon)).assertIsEnabled() }
        onNodeWithText("Magyar nyelv és irodalom").performClick()
        assertEquals(CatalogSubject.HUNGARIAN, opened)
        // a click on the subject without content opens nothing
        onNodeWithText("Matematika").performClick()
        assertEquals(CatalogSubject.HUNGARIAN, opened)
    }

    @Test
    fun failedReadOffersARetry() = runDesktopComposeUiTest {
        var retried = false
        setContent {
            AppTheme { SubjectListContent(SubjectListUiState.Failed, onSubjectClick = {}, onRetry = { retried = true }) }
        }

        runBlocking { onNodeWithText(getString(Res.string.learning_load_error)).assertIsEnabled() }
        onNode(hasText("Újra") or hasText("Skúsiť znova")).performClick()
        assertEquals(true, retried)
    }

    @Test
    fun headingAndProgressSemanticsIncludeStepUnitsInHungarianAndSlovak() = runDesktopComposeUiTest(width = 412, height = 915) {
        for (tag in listOf("hu", "sk")) {
            Locale.setDefault(Locale.forLanguageTag(tag))
            val cards = listOf(
                SubjectCard(CatalogSubject.HUNGARIAN, SubjectProgress(1, "HU_MJL", parts = 2, steps = StepCount(1, 4))),
            )
            setContent {
                AppTheme { SubjectListContent(SubjectListUiState.Ready(cards), onSubjectClick = {}, onRetry = {}) }
            }

            val title = runBlocking { getString(Res.string.learning_subjects_title) }
            val stepLabel = runBlocking { getString(Res.string.learning_subject_steps, 1, 4) }
            val stepDesc = runBlocking { getString(Res.string.learning_ring_description, 1, 4) }

            onNodeWithText(title).assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
            onNodeWithText(stepLabel, useUnmergedTree = true).assertIsDisplayed()
            onNodeWithContentDescription(stepDesc).assertExists()
        }
    }

    @Test
    fun loadingToReadyKeepsHeaderAlignedAndShowsEmptyState() = runDesktopComposeUiTest(width = 1280, height = 800) {
        Locale.setDefault(Locale.forLanguageTag("hu"))
        var uiState by mutableStateOf<SubjectListUiState>(SubjectListUiState.Loading)
        setContent {
            AppTheme {
                CompositionLocalProvider(LocalMotion provides Motion(reduced = true)) {
                    SubjectListContent(uiState, onSubjectClick = {}, onRetry = {})
                }
            }
        }

        val title = runBlocking { getString(Res.string.learning_subjects_title) }
        val emptyText = runBlocking { getString(Res.string.learning_subjects_empty) }
        val loadingLeft = onNodeWithText(title).getUnclippedBoundsInRoot().left

        uiState = SubjectListUiState.Ready(emptyList())
        waitForIdle()
        onNodeWithText(emptyText).assertIsDisplayed()
        val emptyLeft = onNodeWithText(title).getUnclippedBoundsInRoot().left
        assertTrue(abs(loadingLeft.value - emptyLeft.value) < 1f, "Expected header left to stay aligned ($loadingLeft vs $emptyLeft)")
    }

    @Test
    fun portraitTabletSeparatesComingSoonCardsIntoTheirOwnSection() = runDesktopComposeUiTest(width = 700, height = 900) {
        Locale.setDefault(Locale.forLanguageTag("hu"))
        val cards = listOf(
            SubjectCard(CatalogSubject.HUNGARIAN, SubjectProgress(1, "HU_MJL", parts = 2, steps = StepCount(1, 4))),
            SubjectCard(CatalogSubject.ENGLISH_B2, null),
            SubjectCard(CatalogSubject.MATHEMATICS, null),
        )
        setContent {
            AppTheme { SubjectListContent(SubjectListUiState.Ready(cards), onSubjectClick = {}, onRetry = {}) }
        }

        val soonHeader = runBlocking { getString(Res.string.subjects_coming_soon).uppercase() }
        onNodeWithText(soonHeader).assertIsDisplayed()
        val engBounds = onNodeWithText("Angol nyelv (B2)", useUnmergedTree = true).getUnclippedBoundsInRoot()
        val mathBounds = onNodeWithText("Matematika", useUnmergedTree = true).getUnclippedBoundsInRoot()
        assertEquals(engBounds.top, mathBounds.top, "Expected coming-soon cards in the same row to share top y")
    }

    @Test
    fun sidebarListsCompactCardsReportsThemAndOpensTheClickedSubject() = runDesktopComposeUiTest(width = 360, height = 800) {
        Locale.setDefault(Locale.forLanguageTag("hu"))
        val cards = listOf(
            SubjectCard(CatalogSubject.HUNGARIAN, SubjectProgress(1, "HU_MJL", parts = 2, steps = StepCount(1, 18), firstPartId = 10)),
            SubjectCard(CatalogSubject.MATHEMATICS, SubjectProgress(4, "MAT", parts = 1, steps = StepCount(0, 4), firstPartId = 20)),
            SubjectCard(CatalogSubject.ENGLISH_B2, null),
        )
        var clicked: CatalogSubject? = null
        var reported: List<SubjectCard> = emptyList()
        setContent {
            AppTheme {
                SubjectListContent(
                    state = SubjectListUiState.Ready(cards),
                    onSubjectClick = { clicked = it },
                    onRetry = {},
                    sidebar = true,
                    selectedSubjectId = CatalogSubject.HUNGARIAN.id,
                    onCardsLoaded = { reported = it },
                )
            }
        }

        val soonHeader = runBlocking { getString(Res.string.subjects_coming_soon).uppercase() }
        onNodeWithText(soonHeader).assertIsDisplayed()
        onNodeWithText("Angol nyelv (B2)").assertIsDisplayed()
        // the sidebar is one column: the two subjects with content sit one below the other
        val hu = onNodeWithText("Magyar nyelv és irodalom", useUnmergedTree = true).getUnclippedBoundsInRoot()
        val math = onNodeWithText("Matematika", useUnmergedTree = true).getUnclippedBoundsInRoot()
        assertTrue(math.top > hu.bottom, "Expected sidebar cards stacked ($hu, $math)")
        assertEquals(cards, reported)
        onNode(hasText("Magyar nyelv és irodalom").and(SemanticsMatcher.expectValue(SemanticsProperties.Selected, true)))
            .assertExists()

        onNodeWithText("Matematika").performClick()
        assertEquals(CatalogSubject.MATHEMATICS, clicked)
    }

    @Test
    fun phoneStaysSinglePaneAndCallsOnSubjectClick() = runDesktopComposeUiTest(width = 360, height = 800) {
        Locale.setDefault(Locale.forLanguageTag("hu"))
        val cards = listOf(
            SubjectCard(CatalogSubject.HUNGARIAN, SubjectProgress(1, "HU_MJL", parts = 1, steps = StepCount(1, 4))),
        )
        var clicked: CatalogSubject? = null
        setContent {
            AppTheme {
                SubjectListContent(
                    state = SubjectListUiState.Ready(cards),
                    onSubjectClick = { clicked = it },
                    onRetry = {},
                )
            }
        }

        val searchPlaceholder = runBlocking { getString(Res.string.learning_search_placeholder) }
        onNodeWithText(searchPlaceholder).assertDoesNotExist()
        onNodeWithText("Magyar nyelv és irodalom").performClick()
        assertEquals(CatalogSubject.HUNGARIAN, clicked)
    }

    @Test
    fun longSlovakTitlesRenderWithoutClippingAtDoubleFontScale() = runDesktopComposeUiTest(width = 360, height = 800) {
        Locale.setDefault(Locale.forLanguageTag("sk"))
        val cards = listOf(
            SubjectCard(CatalogSubject.SLOVAK_HU, SubjectProgress(5, "HU_SJSL", parts = 2, steps = StepCount(2, 14))),
            SubjectCard(CatalogSubject.ENGLISH_B2, null),
        )
        var reportedFractions: Map<Long, Float> = emptyMap()
        setContent {
            AppTheme {
                CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, 2f)) {
                    SubjectListContent(
                        state = SubjectListUiState.Ready(cards),
                        onSubjectClick = {},
                        onRetry = {},
                        previousFractions = mapOf(CatalogSubject.SLOVAK_HU.id to 0f),
                        onFractionsShown = { reportedFractions = it },
                    )
                }
            }
        }

        val titleBounds = onNodeWithText("Slovenský jazyk a slovenská literatúra").getUnclippedBoundsInRoot()
        assertTrue(titleBounds.bottom - titleBounds.top > 0.dp)
        onNodeWithText("Kroky: 2 / 14", useUnmergedTree = true).assertIsDisplayed()
        onNodeWithText("Anglický jazyk (B2)").assertIsDisplayed()
        assertEquals(mapOf(CatalogSubject.SLOVAK_HU.id to 2f / 14f), reportedFractions)
    }
}
