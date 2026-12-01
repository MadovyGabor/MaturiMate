package com.madovygabor.maturimate.core.presentation.utils.snackbar

import com.madovygabor.maturimate.core.presentation.utils.UiText
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update

/**
 * Signal delivered from [SnackbarController] to [MainScaffoldWrapper] in strict enqueue order.
 */
internal sealed interface SnackbarSignal {
    data class Show(val event: SnackbarEvent) : SnackbarSignal
    data object Dismiss : SnackbarSignal
}

/**
 * A central controller to trigger Snackbar events from anywhere in the app,
 * including ViewModels. Deduplicates identical active/pending messages and supports
 * replacing or explicitly dismissing a visible snackbar.
 */
class SnackbarController {

    private data class SnackbarKey(
        val message: UiText,
        val kind: SnackbarKind,
        val actionName: String?,
    )

    private fun SnackbarEvent.key() = SnackbarKey(message, kind, action?.name)

    // A buffered channel: each signal is delivered once in order, and sending never waits for
    // the snackbar on screen to go away.
    private val _signals = Channel<SnackbarSignal>(Channel.BUFFERED)
    internal val signals: Flow<SnackbarSignal> = _signals.receiveAsFlow()

    // Non-UI observers (ViewModel tests collecting `events` without MainScaffoldWrapper) consume
    // an event as delivered, so mark it dismissed when handed out on this compatibility flow.
    val events: Flow<SnackbarEvent> = signals
        .filterIsInstance<SnackbarSignal.Show>()
        .map { signal ->
            onDismissed(signal.event)
            signal.event
        }

    private val liveEvents = MutableStateFlow<Map<SnackbarKey, SnackbarEvent>>(emptyMap())

    /**
     * Emits a new snackbar event if an identical one is not already pending or visible.
     * @param message The localized [UiText] to display.
     * @param action Optional [SnackbarAction] for interaction.
     * @param kind [SnackbarKind.SUCCESS] for something that worked, [SnackbarKind.ERROR] for a failure; the default is plain.
     */
    suspend fun showSnackbar(
        message: UiText,
        action: SnackbarAction? = null,
        kind: SnackbarKind = SnackbarKind.INFO,
    ) {
        val event = SnackbarEvent(message, action, kind)
        val key = event.key()
        var accepted = false
        liveEvents.update { current ->
            if (key in current) {
                accepted = false
                current
            } else {
                accepted = true
                current + (key to event)
            }
        }
        if (accepted) _signals.send(SnackbarSignal.Show(event))
    }

    /** Clears [event] from the live deduplication map once it stops showing. */
    fun onDismissed(event: SnackbarEvent) {
        val key = event.key()
        liveEvents.update { current -> if (current[key] === event) current - key else current }
    }

    /** Drops queued signals, resets active deduplication, and dismisses the visible snackbar. */
    fun dismiss() {
        while (_signals.tryReceive().isSuccess) {
            // drop pending signals before emitting Dismiss so stale queued items do not flash
        }
        liveEvents.value = emptyMap()
        _signals.trySend(SnackbarSignal.Dismiss)
    }
}