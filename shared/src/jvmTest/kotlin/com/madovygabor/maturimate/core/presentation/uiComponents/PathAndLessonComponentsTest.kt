package com.madovygabor.maturimate.core.presentation.uiComponents

import androidx.compose.foundation.layout.Column
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runDesktopComposeUiTest
import com.madovygabor.maturimate.core.presentation.theme.AppTheme
import kotlinx.coroutines.runBlocking
import maturimate.shared.generated.resources.Res
import maturimate.shared.generated.resources.learning_step_locked
import org.jetbrains.compose.resources.getString
import java.util.Locale
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

@OptIn(ExperimentalTestApi::class)
class PathAndLessonComponentsTest {

    private val defaultLocale: Locale = Locale.getDefault()

    @AfterTest
    fun restoreLocale() = Locale.setDefault(defaultLocale)

    @Test
    fun lockedPathStepExposesLockedStateDescriptionAndCurrentDoesNot() = runDesktopComposeUiTest {
        Locale.setDefault(Locale.forLanguageTag("hu"))
        val expectedLocked = runBlocking { getString(Res.string.learning_step_locked) }
        setContent {
            AppTheme {
                Column {
                    AppPathStep(
                        style = PathStepStyle.LESSON,
                        state = PathStepState.CURRENT,
                        title = "Nyitott lépés",
                        typeLabel = "Lecke",
                        meta = "3 perc",
                        stateLabel = "Következő",
                        isFirst = true,
                        isLast = false,
                        onClick = {},
                    )
                    AppPathStep(
                        style = PathStepStyle.MINI,
                        state = PathStepState.TODO,
                        title = "Zárolt lépés",
                        typeLabel = "Mini teszt",
                        meta = "5 feladat",
                        stateLabel = null,
                        isFirst = false,
                        isLast = true,
                        onClick = {},
                    )
                }
            }
        }

        val currentState = onNodeWithText("Nyitott lépés").fetchSemanticsNode().config.getOrNull(SemanticsProperties.StateDescription)
        val lockedState = onNodeWithText("Zárolt lépés").fetchSemanticsNode().config.getOrNull(SemanticsProperties.StateDescription)
        // the state is not drawn as a tag, a screen reader still hears it
        assertEquals("Következő", currentState)
        assertEquals(expectedLocked, lockedState)
    }

    @Test
    fun progressRingClearsInnerCountSemanticsAndKeepsDescriptionOnly() = runDesktopComposeUiTest {
        setContent {
            AppTheme {
                AppProgressRing(done = 1, total = 3, description = "1 / 3 lépés kész")
            }
        }
        onNodeWithContentDescription("1 / 3 lépés kész").assertExists()
        onNodeWithText("1/3").assertDoesNotExist()
    }

    @Test
    fun lessonBoxRendersAllVariantsAndProgressCardHandlesClicks() = runDesktopComposeUiTest {
        var clicks = 0
        setContent {
            AppTheme {
                Column {
                    LessonBoxType.entries.forEach { kind ->
                        AppLessonBox(kind, kind.name, "Szöveg **kiemelve**")
                    }
                    AppProgressCard(title = "Nyitható kártya", onClick = { clicks++ })
                    AppProgressCard(title = "Zárt kártya", tag = "Hamarosan", onClick = null)
                }
            }
        }
        onNodeWithText("Nyitható kártya").performClick()
        assertEquals(1, clicks)
    }
}
