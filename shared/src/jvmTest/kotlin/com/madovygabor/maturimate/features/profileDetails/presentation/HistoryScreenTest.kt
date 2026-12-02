package com.madovygabor.maturimate.features.profileDetails.presentation

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runDesktopComposeUiTest
import androidx.compose.ui.unit.dp
import com.madovygabor.maturimate.core.presentation.theme.AppTheme
import com.madovygabor.maturimate.features.profileDetails.domain.History
import kotlinx.datetime.LocalDate
import java.util.Locale
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.ExperimentalTime

@OptIn(ExperimentalTestApi::class, ExperimentalTime::class)
class HistoryScreenTest {

    private val defaultLocale: Locale = Locale.getDefault()

    @AfterTest
    fun restoreLocale() = Locale.setDefault(defaultLocale)

    @Test
    fun filterChipsStaySingleLineHorizontallyOnPhone() = runDesktopComposeUiTest(width = 412, height = 915) {
        Locale.setDefault(Locale.forLanguageTag("hu"))
        var selectedFilter: HistoryFilter? = null
        val state = HistoryUiState.Ready(
            history = History(sections = emptyList(), today = LocalDate(2026, 12, 2)),
            filter = HistoryFilter.ALL,
        )
        setContent {
            AppTheme {
                HistoryContent(
                    state = state,
                    onBack = {},
                    onFilter = { selectedFilter = it },
                    onRetry = {},
                )
            }
        }

        val labels = listOf("Mind", "Leckék", "Tesztek", "Gyakorlás")
        labels.forEach { label ->
            val node = onNodeWithText(label)
            node.assertIsDisplayed()
            val bounds = node.getUnclippedBoundsInRoot()
            val width = bounds.right - bounds.left
            val height = bounds.bottom - bounds.top
            assertTrue(
                width > height,
                "Chip '$label' should be wider than tall, was $width x $height",
            )
            assertTrue(
                height <= 64.dp,
                "Chip '$label' should stay on a single line, height was $height",
            )
        }

        onNodeWithText("Leckék").performClick()
        assertEquals(HistoryFilter.LESSONS, selectedFilter)
    }
}
