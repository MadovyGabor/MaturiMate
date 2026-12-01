package com.madovygabor.maturimate.features.learning.domain

import kotlin.time.Clock
import kotlin.time.ExperimentalTime
import kotlin.time.Instant

/**
 * Measures the study time of one lesson or test between the student's moves (a page turned, a task answered).
 * A gap longer than [idleCap] counts as [idleCap] only: a phone put down in the middle of a lesson does not
 * fill the daily goal.
 */
@OptIn(ExperimentalTime::class)
class StudyClock(
    private val idleCap: Int = IDLE_CAP_SECONDS,
    private val now: () -> Instant = { Clock.System.now() },
) {
    private var last = now()
    private var paused = false
    private var carriedSeconds = 0

    /** The seconds since the last move (at most [idleCap]); the next gap is counted from now. */
    fun lap(): Int {
        val time = now()
        val elapsed = if (paused) {
            0
        } else {
            val whole = (time - last).inWholeSeconds.coerceIn(0, idleCap.toLong()).toInt()
            last = time
            whole
        }
        val total = (carriedSeconds + elapsed).coerceIn(0, idleCap)
        carriedSeconds = 0
        return total
    }

    /** Stops accumulating time while the screen is in the background, keeping active time accrued so far. */
    fun pause() {
        if (paused) return
        val time = now()
        val elapsed = (time - last).inWholeSeconds.coerceIn(0, idleCap.toLong()).toInt()
        carriedSeconds = (carriedSeconds + elapsed).coerceIn(0, idleCap)
        last = time
        paused = true
    }

    /** Resumes time tracking from now after [pause]. */
    fun resume() {
        if (!paused) return
        last = now()
        paused = false
    }

    /** Drops any buffered time and starts a fresh active interval from now. */
    fun reset() {
        last = now()
        carriedSeconds = 0
        paused = false
    }

    companion object {
        const val IDLE_CAP_SECONDS = 120
    }
}
