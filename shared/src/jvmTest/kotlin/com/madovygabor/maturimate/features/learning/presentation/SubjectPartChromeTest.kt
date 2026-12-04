package com.madovygabor.maturimate.features.learning.presentation

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runDesktopComposeUiTest
import com.madovygabor.maturimate.core.presentation.theme.AppTheme
import com.madovygabor.maturimate.features.learning.domain.TopicSearchHit
import com.madovygabor.maturimate.features.learning.domain.model.StepCount
import com.madovygabor.maturimate.features.learning.domain.model.Topic
import com.madovygabor.maturimate.features.learning.domain.model.TopicSummary
import com.madovygabor.maturimate.features.userProfile.domain.CatalogSubject
import kotlinx.coroutines.runBlocking
import maturimate.shared.generated.resources.Res
import maturimate.shared.generated.resources.learning_search_open
import org.jetbrains.compose.resources.getString
import java.util.Locale
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class SubjectPartChromeTest {

    private val defaultLocale: Locale = Locale.getDefault()

    @AfterTest
    fun restoreLocale() = Locale.setDefault(defaultLocale)

    private val nyelvtan = TopicSummary(
        Topic(10, CatalogSubject.HUNGARIAN.id, null, "Nyelvtan", "Szófajok és mondattan", 1),
        lessons = 4,
        steps = StepCount(1, 8),
        childTopics = 2,
    )
    private val irodalom = TopicSummary(
        Topic(20, CatalogSubject.HUNGARIAN.id, null, "Irodalom", "Szerzők és művek", 2),
        lessons = 6,
        steps = StepCount(0, 10),
        childTopics = 3,
    )

    private fun tab(title: String) = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab).and(hasText(title))

    @Test
    fun switcherMarksTheShownPartAndReportsAnotherOne() = runDesktopComposeUiTest(width = 920, height = 800) {
        Locale.setDefault(Locale.forLanguageTag("hu"))
        var chosen: Long? = null
        setContent {
            AppTheme {
                SubjectPartChrome(
                    subject = CatalogSubject.HUNGARIAN,
                    parts = listOf(nyelvtan, irodalom),
                    selectedPartId = 10,
                    onSelectPart = { chosen = it },
                    searchQuery = "",
                    searchHits = emptyList(),
                    onSearchQueryChange = {},
                    onSearchHitClick = {},
                )
            }
        }

        // the tabs are the header: the subject is named by the list on the left, not here
        onNodeWithText("Magyar nyelv és irodalom").assertDoesNotExist()
        onNode(tab("Nyelvtan").and(SemanticsMatcher.expectValue(SemanticsProperties.Selected, true))).assertIsDisplayed()
        onNode(tab("Irodalom").and(SemanticsMatcher.expectValue(SemanticsProperties.Selected, false))).assertIsDisplayed()
        onNode(tab("Irodalom")).performClick()
        assertEquals(20L, chosen)
    }

    @Test
    fun tabsShowTheNameAndProgressAsTextWithoutDescription() = runDesktopComposeUiTest(width = 920, height = 800) {
        Locale.setDefault(Locale.forLanguageTag("hu"))
        setContent {
            AppTheme {
                SubjectPartChrome(
                    subject = CatalogSubject.HUNGARIAN,
                    parts = listOf(nyelvtan, irodalom),
                    selectedPartId = 10,
                    onSelectPart = {},
                    searchQuery = "",
                    searchHits = emptyList(),
                    onSearchQueryChange = {},
                    onSearchHitClick = {},
                )
            }
        }
        // the progress is read as a sentence, and shown as "done/total" text
        onNodeWithContentDescription("1 / 8 lépés kész").assertIsDisplayed()
        onNodeWithContentDescription("0 / 10 lépés kész").assertIsDisplayed()
        // the compact tabs leave out the description of the part
        onNodeWithText("Szófajok és mondattan").assertDoesNotExist()
    }

    @Test
    fun aSinglePartHasNoSwitcher() = runDesktopComposeUiTest(width = 920, height = 800) {
        Locale.setDefault(Locale.forLanguageTag("hu"))
        setContent {
            AppTheme {
                SubjectPartChrome(
                    subject = CatalogSubject.HUNGARIAN,
                    parts = listOf(nyelvtan),
                    selectedPartId = 10,
                    onSelectPart = {},
                    searchQuery = "",
                    searchHits = emptyList(),
                    onSearchQueryChange = {},
                    onSearchHitClick = {},
                )
            }
        }
        onNode(tab("Nyelvtan")).assertDoesNotExist()
    }

    @Test
    fun searchTriggerOpensTheSubjectSearchAndAHitIsReported() = runDesktopComposeUiTest(width = 920, height = 800) {
        Locale.setDefault(Locale.forLanguageTag("hu"))
        val hit = TopicSearchHit(CatalogSubject.HUNGARIAN.id, listOf(10, 11), "Szóképek", "Nyelvtan", null)
        val queries = mutableListOf<String>()
        var opened: TopicSearchHit? = null
        setContent {
            AppTheme {
                SubjectPartChrome(
                    subject = CatalogSubject.HUNGARIAN,
                    parts = listOf(nyelvtan, irodalom),
                    selectedPartId = 10,
                    onSelectPart = {},
                    searchQuery = "szó",
                    searchHits = listOf(hit),
                    onSearchQueryChange = { queries += it },
                    onSearchHitClick = { opened = it },
                )
            }
        }

        val searchOpen = runBlocking { getString(Res.string.learning_search_open) }
        onNodeWithContentDescription(searchOpen).performClick()
        onNodeWithText("Szóképek", substring = true).performClick()
        assertEquals(hit, opened)
        // the query is cleared when a hit is opened
        assertEquals("", queries.last())
    }

    @Test
    fun manyPartsKeepTheSearchButtonVisible() = runDesktopComposeUiTest(width = 520, height = 400) {
        Locale.setDefault(Locale.forLanguageTag("hu"))
        val many = (1..6).map { i ->
            TopicSummary(
                Topic(100L + i, CatalogSubject.HUNGARIAN.id, null, "Nagyon hosszú résznév $i", null, i),
                lessons = 1,
                steps = StepCount(0, 100),
                childTopics = 1,
            )
        }
        setContent {
            AppTheme {
                SubjectPartChrome(
                    subject = CatalogSubject.HUNGARIAN,
                    parts = many,
                    selectedPartId = 101,
                    onSelectPart = {},
                    searchQuery = "",
                    searchHits = emptyList(),
                    onSearchQueryChange = {},
                    onSearchHitClick = {},
                )
            }
        }
        val searchOpen = runBlocking { getString(Res.string.learning_search_open) }
        onNodeWithContentDescription(searchOpen).assertIsDisplayed()
    }
}
