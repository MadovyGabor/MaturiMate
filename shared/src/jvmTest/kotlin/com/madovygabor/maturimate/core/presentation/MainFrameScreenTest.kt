package com.madovygabor.maturimate.core.presentation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.unit.dp
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runDesktopComposeUiTest
import androidx.navigation3.runtime.NavKey
import com.madovygabor.maturimate.core.presentation.navigation.Route
import com.madovygabor.maturimate.core.presentation.theme.AppTheme
import java.util.Locale
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class MainFrameScreenTest {

    private val defaultLocale: Locale = Locale.getDefault()

    @AfterTest
    fun restoreLocale() = Locale.setDefault(defaultLocale)

    @Test
    fun theFourTabsInHungarianWithoutTheOldHistoryTab() = runDesktopComposeUiTest(412, 915) {
        Locale.setDefault(Locale.forLanguageTag("hu"))
        var selected: NavKey? = null
        setContent { AppTheme { MainFrame(selectedKey = Route.Main.Home, onSelectedKey = { selected = it }) {} } }

        listOf("Kezdőlap", "Tantárgyak", "Gyakorlás", "Profil").forEach { onNodeWithText(it).assertExists() }
        onAllNodesWithText("Előzmények").assertCountEquals(0)
        onNodeWithText("Gyakorlás").performClick()
        assertEquals(Route.Main.Practice, selected)
    }

    @Test
    fun theTabsInSlovakOnTheRailOfAWideWindow() = runDesktopComposeUiTest(1280, 800) {
        Locale.setDefault(Locale.forLanguageTag("sk"))
        setContent { AppTheme { MainFrame(selectedKey = Route.Main.Home, onSelectedKey = {}) {} } }

        listOf("Domov", "Predmety", "Cvičenie", "Profil").forEach { onNodeWithText(it).assertExists() }
    }

    @Test
    fun theContentKeepsItsSavedStateWhenTheWindowCrossesTheBreakpoint() = runDesktopComposeUiTest(1280, 800) {
        var width by mutableStateOf(412.dp)
        setContent {
            AppTheme {
                Box(Modifier.width(width).fillMaxHeight()) {
                    MainFrame(selectedKey = Route.Main.Home, onSelectedKey = {}) {
                        var taps by rememberSaveable { mutableStateOf(0) }
                        Text("taps $taps", Modifier.clickable { taps++ })
                    }
                }
            }
        }
        onNodeWithText("taps 0").performClick()
        onNodeWithText("taps 1").performClick()

        // narrow (bottom bar) to wide (rail) and back: the content is the same, not a new one
        width = 1000.dp
        waitForIdle()
        onNodeWithText("taps 2").assertExists()
        width = 412.dp
        waitForIdle()
        onNodeWithText("taps 2").assertExists()
    }
}
