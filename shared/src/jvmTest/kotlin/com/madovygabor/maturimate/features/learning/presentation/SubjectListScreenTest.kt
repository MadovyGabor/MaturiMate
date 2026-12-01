package com.madovygabor.maturimate.features.learning.presentation

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runDesktopComposeUiTest
import com.madovygabor.maturimate.core.presentation.theme.AppTheme
import com.madovygabor.maturimate.features.learning.domain.model.StepCount
import com.madovygabor.maturimate.features.learning.domain.model.SubjectProgress
import com.madovygabor.maturimate.features.userProfile.domain.CatalogSubject
import kotlinx.coroutines.runBlocking
import maturimate.shared.generated.resources.Res
import maturimate.shared.generated.resources.learning_load_error
import maturimate.shared.generated.resources.subjects_coming_soon
import org.jetbrains.compose.resources.getString
import java.util.Locale
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class SubjectListScreenTest {

    private val defaultLocale: Locale = Locale.getDefault()

    @AfterTest
    fun restoreLocale() = Locale.setDefault(defaultLocale)

    @Test
    fun subjectWithoutContentIsComingSoonAndCannotBeOpened() = runDesktopComposeUiTest {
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
}
