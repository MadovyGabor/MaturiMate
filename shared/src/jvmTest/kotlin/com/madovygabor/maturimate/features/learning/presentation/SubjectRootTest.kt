package com.madovygabor.maturimate.features.learning.presentation

import com.madovygabor.maturimate.features.learning.domain.model.StepCount
import com.madovygabor.maturimate.features.learning.domain.model.Topic
import com.madovygabor.maturimate.features.learning.domain.model.TopicSummary
import androidx.compose.runtime.saveable.SaverScope
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class SubjectRootTest {

    private fun part(id: Long) = TopicSummary(Topic(id, 1L, null, "Part $id", null, id.toInt()), lessons = 1, steps = StepCount(0, 1))

    private fun loaded(vararg ids: Long, subjectId: Long = 1L) =
        SubjectPartsChromeState(subjectId, ids.map(::part), loaded = true)

    private val notLoaded = SubjectPartsChromeState(subjectId = 1L)

    @Test
    fun thePartOnTheStackWins() {
        assertEquals(12L, selectedPartId(1L, stackPart = 12L, remembered = 10L, chromeState = loaded(10, 12), firstPartId = 10L))
    }

    @Test
    fun theRememberedPartIsUsedWithoutAStackPart() {
        assertEquals(12L, selectedPartId(1L, null, 12L, loaded(10, 12), 10L))
    }

    @Test
    fun aVanishedPartFallsBackToTheFirstLoadedPart() {
        assertEquals(10L, selectedPartId(1L, 99L, 98L, loaded(10, 12), 12L))
        // a vanished stack part gives way to a valid remembered one
        assertEquals(12L, selectedPartId(1L, 99L, 12L, loaded(10, 12), 10L))
    }

    @Test
    fun beforeTheLoadTheKnownPartsAreTrustedInOrder() {
        assertEquals(12L, selectedPartId(1L, 12L, 10L, notLoaded, 11L))
        assertEquals(10L, selectedPartId(1L, null, 10L, notLoaded, 11L))
        assertEquals(11L, selectedPartId(1L, null, null, notLoaded, 11L))
        // the parts of another subject count as not loaded
        assertEquals(11L, selectedPartId(1L, null, null, loaded(10, subjectId = 2L), 11L))
    }

    @Test
    fun nothingKnownGivesNoPart() {
        assertNull(selectedPartId(1L, null, null, notLoaded, null))
        // loaded without parts: nothing to show
        assertNull(selectedPartId(1L, null, null, loaded(), 11L))
    }

    @Test
    fun theRememberedPartsSurviveTheSaver() {
        val saved = with(longMapSaver) { SaverScope { true }.save(mapOf(1L to 12L, 2L to 20L)) }
        assertEquals(mapOf(1L to 12L, 2L to 20L), longMapSaver.restore(saved!!))
        assertEquals(emptyMap(), longMapSaver.restore(with(longMapSaver) { SaverScope { true }.save(emptyMap()) }!!))
    }
}
