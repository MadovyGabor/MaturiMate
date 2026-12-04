package com.madovygabor.maturimate.core.presentation.utils

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.runDesktopComposeUiTest
import com.madovygabor.maturimate.core.presentation.locale.LocalAppLocale
import com.madovygabor.maturimate.features.learning.domain.model.Subject
import com.madovygabor.maturimate.features.learning.domain.model.Track
import com.madovygabor.maturimate.features.userProfile.presentation.nameIn
import com.madovygabor.maturimate.features.userProfile.presentation.subjectName
import kotlinx.datetime.LocalDate
import java.util.Locale
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** The short date, the percentage and the subject name follow the app language. */
@OptIn(ExperimentalTestApi::class)
class LocalizedTextTest {

    private val defaultLocale: Locale = Locale.getDefault()

    @AfterTest
    fun restoreLocale() = Locale.setDefault(defaultLocale)

    private fun texts(language: String, content: @Composable () -> List<String>): List<String> {
        var seen = emptyList<String>()
        runDesktopComposeUiTest {
            setContent { CompositionLocalProvider(LocalAppLocale provides language) { seen = content() } }
            waitUntil(timeoutMillis = 5_000) { seen.isNotEmpty() && seen.all { it.isNotEmpty() } }
        }
        return seen
    }

    private val date = LocalDate(2027, 3, 15)
    private val unknown = Subject(99, "X", nameHu = "Magyar név", nameSk = "Slovenský názov", track = Track.BOTH, description = null)

    @Test
    fun theShortDateIsMonthFirstInHungarianAndDayFirstInSlovak() {
        assertEquals(listOf("3. 15."), texts("hu") { listOf(shortDate(date)) })
        assertEquals(listOf("15. 3."), texts("sk") { listOf(shortDate(date)) })
    }

    @Test
    fun thePercentageHasASpaceBeforeTheSignOnlyInSlovak() {
        assertEquals(listOf("45%"), texts("hu") { listOf(percentText(45)) })
        assertEquals(listOf("45 %"), texts("sk") { listOf(percentText(45)) })
    }

    @Test
    fun aSubjectWithoutACatalogEntryIsNamedInTheAppLanguage() {
        assertEquals(listOf("Magyar név"), texts("hu") { listOf(subjectName(unknown)) })
        assertEquals(listOf("Slovenský názov"), texts("sk") { listOf(subjectName(unknown)) })
        assertEquals("Slovenský názov", unknown.nameIn("de"))
    }

    @Test
    fun aCatalogSubjectUsesItsStringResource() {
        val maths = unknown.copy(id = 4)
        for (language in listOf("hu", "sk")) {
            val name = texts(language) { listOf(subjectName(maths)) }.single()
            assertEquals(false, name in listOf(maths.nameHu, maths.nameSk), "$language: $name")
        }
    }
}
