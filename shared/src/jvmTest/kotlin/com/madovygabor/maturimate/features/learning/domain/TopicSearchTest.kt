package com.madovygabor.maturimate.features.learning.domain

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.madovygabor.maturimate.core.database.foreignKeysOn
import com.madovygabor.maturimate.core.domain.error.OperationResult
import com.madovygabor.maturimate.database.content.ContentDatabase
import com.madovygabor.maturimate.database.content.Learning_unit
import com.madovygabor.maturimate.database.content.Subject
import com.madovygabor.maturimate.database.content.Tag
import com.madovygabor.maturimate.database.content.Task
import com.madovygabor.maturimate.database.content.Task_format
import com.madovygabor.maturimate.database.content.Task_tag
import com.madovygabor.maturimate.database.content.Topic
import com.madovygabor.maturimate.features.learning.data.ContentRepositoryImpl
import com.madovygabor.maturimate.testutil.testDbDispatcher
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class TopicSearchTest {

    private val db = ContentDatabase(
        JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, foreignKeysOn()).also { ContentDatabase.Schema.create(it) }
    ).apply {
        subjectQueries.insert(Subject(1, "HU_MJL", "Magyar", "Maďarčina", "HU", null))
        topicQueries.insert(Topic(10, 1, null, "Irodalom", null, 1, true, null))
        topicQueries.insert(Topic(11, null, 10, "Petőfi Sándor", "19. századi líra", 1, true, "Romantika"))
        topicQueries.insert(Topic(12, null, 10, "Arany János", "Balladák és epika", 2, true, "Romantika"))
        topicQueries.insert(Topic(13, null, 10, "Čapek Karel", "Dráma", 3, true, "20. század"))
        topicQueries.insert(Topic(14, null, 10, "Madách Imre", "Drámai költemény", 4, true, "Romantika"))
        topicQueries.insert(Topic(15, null, 10, "Rejtett téma", null, 5, false, null))
        learningUnitQueries.insert(Learning_unit(101, 11, "SUMMARY", "Élete", null, 3, 5, 10, 1, true, 0, null))
        learningUnitQueries.insert(Learning_unit(102, 12, "SUMMARY", "Balladák", null, 3, 5, 10, 1, true, 0, null))
        learningUnitQueries.insert(Learning_unit(103, 13, "SUMMARY", "R.U.R.", null, 3, 5, 10, 1, true, 0, null))
        learningUnitQueries.insert(Learning_unit(104, 14, "SUMMARY", "Tragédia", null, 3, 5, 10, 1, true, 0, null))
        taskFormatQueries.insert(Task_format(1, "MC_SINGLE", "Multiple choice", "CHOICE", null))
        taskQueries.insert(Task(201, 11, 1, "Ki írta?", null, 1, null, true, false, 0))
        taskQueries.insert(Task(202, 12, 1, "Mi ez?", null, 1, null, true, false, 0))
        taskQueries.insert(Task(203, 14, 1, "Hol?", null, 1, null, true, false, 0))
        tagQueries.insert(Tag(1, "metafora", "CONCEPT", 0))
        tagQueries.insert(Tag(2, "romantika", "PERIOD", 0))
        tagQueries.insertTaskTag(Task_tag(201, 1, 0))
        tagQueries.insertTaskTag(Task_tag(202, 2, 0))
        tagQueries.insertTaskTag(Task_tag(203, 2, 0))
    }

    private val search = TopicSearch(
        ContentRepositoryImpl({ db }, testDbDispatcher())
    )

    @Test
    fun findsTopicsIgnoringHungarianAndSlovakAccents() = runBlocking {
        val hu = (search.search("petofi") as OperationResult.Success).data
        assertEquals(listOf("Petőfi Sándor"), hu.map { it.title })
        assertEquals(listOf(10L, 11L), hu.single().topicIds)

        val sk = (search.search("capek") as OperationResult.Success).data
        assertEquals(listOf("Čapek Karel"), sk.map { it.title })
    }

    @Test
    fun matchesTagsViaTaskTagAndCapsResultsAtThree() = runBlocking {
        val tagHits = (search.search("metafora") as OperationResult.Success).data
        assertEquals(1, tagHits.size)
        assertEquals("Petőfi Sándor", tagHits.single().title)
        assertEquals("metafora", tagHits.single().matchedTag)

        val capped = (search.search("a") as OperationResult.Success).data
        assertTrue(capped.isEmpty(), "queries shorter than 2 characters return empty")

        val multi = (search.search("ro") as OperationResult.Success).data
        assertTrue(multi.size <= TopicSearch.MAX_RESULTS)
    }

    @Test
    fun populatesMatchedDescriptionWhenDescriptionMatches() = runBlocking {
        val hits = (search.search("balladak") as OperationResult.Success).data
        assertEquals(1, hits.size)
        assertEquals("Arany János", hits.single().title)
        assertEquals("Balladák és epika", hits.single().matchedDescription)
    }

    @Test
    fun findNormalizedMatchRangeHandlesHuSkAccentsNfdAndWhitespace() {
        val hu = "Petőfi Sándor"
        assertEquals("Petőfi", hu.substring(findNormalizedMatchRange(hu, "petofi")!!))

        val sk = "Čapek Karel"
        assertEquals("Čapek", sk.substring(findNormalizedMatchRange(sk, "capek")!!))

        val nfd = "Peto\u030Bfi"
        assertEquals("Peto\u030Bfi", nfd.substring(findNormalizedMatchRange(nfd, "petofi")!!))

        val mid = "Hasonlat és metafora"
        assertEquals("meta", mid.substring(findNormalizedMatchRange(mid, "meta")!!))

        val spaced = "  Petőfi   Sándor  "
        assertEquals("Petőfi   Sándor", spaced.substring(findNormalizedMatchRange(spaced, "petofi sandor")!!))

        assertEquals(null, findNormalizedMatchRange(hu, ""))
        assertEquals(null, findNormalizedMatchRange(hu, "   "))
        assertEquals(null, findNormalizedMatchRange(hu, "arany"))
    }
}
