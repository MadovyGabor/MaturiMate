package com.madovygabor.maturimate.core.presentation.utils.snackbar

import com.madovygabor.maturimate.core.presentation.utils.UiText
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class SnackbarControllerTest {

    // Sending used to wait until the snackbar on screen went away (about 4 seconds), and the
    // ViewModels kept their buttons busy meanwhile.
    @Test
    fun sendingDoesNotWaitForTheScreen() = runBlocking {
        val controller = SnackbarController()

        // nobody collects yet, as while a snackbar is shown: both sends return at once
        withTimeout(1_000) {
            controller.showSnackbar(UiText.DynamicString("first"))
            controller.showSnackbar(UiText.DynamicString("second"))
        }

        val shown = withTimeout(1_000) { controller.events.take(2).toList() }
        assertEquals(listOf("first", "second"), shown.map { (it.message as UiText.DynamicString).value })
    }

    @Test
    fun duplicateEventsAreDroppedWhilePendingOrActive() = runBlocking {
        val controller = SnackbarController()

        repeat(5) { controller.showSnackbar(UiText.DynamicString("same")) }
        controller.showSnackbar(UiText.DynamicString("other"))

        val shown = withTimeout(1_000) { controller.events.take(2).toList() }
        assertEquals(listOf("same", "other"), shown.map { (it.message as UiText.DynamicString).value })
    }

    @Test
    fun theSameMessageCanBeShownAgainAfterDismissal() = runBlocking {
        val controller = SnackbarController()
        controller.showSnackbar(UiText.DynamicString("same"))
        val first = withTimeout(1_000) { controller.signals.filterIsInstance<SnackbarSignal.Show>().first().event }

        // While active on screen (before onDismissed), a duplicate is dropped.
        controller.showSnackbar(UiText.DynamicString("same"))
        controller.onDismissed(first)

        // Once dismissed, the same message is accepted again.
        controller.showSnackbar(UiText.DynamicString("same"))
        val second = withTimeout(1_000) { controller.signals.filterIsInstance<SnackbarSignal.Show>().first().event }
        assertEquals("same", (second.message as UiText.DynamicString).value)
    }

    @Test
    fun dismissClearsPendingAndAllowsResending() = runBlocking {
        val controller = SnackbarController()
        controller.showSnackbar(UiText.DynamicString("first"))
        controller.dismiss()
        controller.showSnackbar(UiText.DynamicString("first"))

        val signals = withTimeout(1_000) { controller.signals.take(2).toList() }
        assertIs<SnackbarSignal.Dismiss>(signals[0])
        val show = assertIs<SnackbarSignal.Show>(signals[1])
        assertEquals("first", (show.event.message as UiText.DynamicString).value)
    }

    @Test
    fun staleOnDismissedDoesNotClearANewerEventWithTheSameKey() = runBlocking {
        val controller = SnackbarController()
        controller.showSnackbar(UiText.DynamicString("A"))
        val first = withTimeout(1_000) { controller.signals.filterIsInstance<SnackbarSignal.Show>().first().event }

        controller.dismiss()
        controller.showSnackbar(UiText.DynamicString("A"))
        val second = withTimeout(1_000) { controller.signals.filterIsInstance<SnackbarSignal.Show>().first().event }

        // Late finally from the replaced first snackbar must not evict the second one.
        controller.onDismissed(first)
        controller.showSnackbar(UiText.DynamicString("A"))
        controller.showSnackbar(UiText.DynamicString("B"))

        val next = withTimeout(1_000) { controller.signals.filterIsInstance<SnackbarSignal.Show>().first().event }
        assertEquals("B", (next.message as UiText.DynamicString).value)
        controller.onDismissed(second)
    }
}
