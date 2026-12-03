package com.madovygabor.maturimate.features.learning.presentation

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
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
import maturimate.shared.generated.resources.learning_search_placeholder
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

        onNodeWithText("Magyar nyelv és irodalom").assertIsDisplayed()
        onNode(tab("Nyelvtan").and(SemanticsMatcher.expectValue(SemanticsProperties.Selected, true))).assertIsDisplayed()
        onNode(tab("Irodalom").and(SemanticsMatcher.expectValue(SemanticsProperties.Selected, false))).assertIsDisplayed()
        onNode(tab("Irodalom")).performClick()
        assertEquals(20L, chosen)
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

        val placeholder = runBlocking { getString(Res.string.learning_search_placeholder) }
        onNodeWithText(placeholder).performClick()
        onNodeWithText("Szóképek", substring = true).performClick()
        assertEquals(hit, opened)
        // the query is cleared when a hit is opened
        assertEquals("", queries.last())
    }
}
