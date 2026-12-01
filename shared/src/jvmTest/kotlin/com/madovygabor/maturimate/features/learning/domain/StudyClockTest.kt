package com.madovygabor.maturimate.features.learning.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.ExperimentalTime
import kotlin.time.Instant

@OptIn(ExperimentalTime::class)
class StudyClockTest {

    private var millis = 0L
    private val clock = StudyClock(idleCap = 120) { Instant.fromEpochMilliseconds(millis) }

    @Test
    fun lapIsTheSecondsSinceTheLastMove() {
        millis = 45_000
        assertEquals(45, clock.lap())
        millis = 50_500
        assertEquals(5, clock.lap())
    }

    @Test
    fun aLongGapCountsAsTheCapOnly() {
        millis = 3_600_000
        assertEquals(120, clock.lap())
        millis += 10_000
        assertEquals(10, clock.lap())
    }

    @Test
    fun pauseExcludesBackgroundTimeUntilResume() {
        millis = 30_000
        clock.pause()
        millis += 3_600_000
        clock.resume()
        millis += 15_000
        assertEquals(45, clock.lap())
    }

    @Test
    fun repeatedPauseDoesNotDuplicateCarriedTime() {
        millis = 20_000
        clock.pause()
        millis += 10_000
        clock.pause()
        clock.resume()
        millis += 5_000
        assertEquals(25, clock.lap())
    }

    @Test
    fun lapWhilePausedReturnsCarriedSecondsAndClearsBuffer() {
        millis = 20_000
        clock.pause()
        millis += 60_000
        assertEquals(20, clock.lap())
        assertEquals(0, clock.lap())
    }

    @Test
    fun resetDropsBufferedTimeAndStartsFreshInterval() {
        millis = 30_000
        clock.pause()
        millis += 50_000
        clock.reset()
        millis += 12_000
        assertEquals(12, clock.lap())
    }
}
