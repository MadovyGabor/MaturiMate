package com.madovygabor.maturimate.features.learning.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.madovygabor.maturimate.core.database.ContentDatabaseSource
import com.madovygabor.maturimate.core.database.foreignKeysOn
import com.madovygabor.maturimate.core.domain.error.OperationResult
import com.madovygabor.maturimate.database.content.ContentDatabase
import com.madovygabor.maturimate.database.content.Learning_unit
import com.madovygabor.maturimate.database.content.Page_block
import com.madovygabor.maturimate.database.content.Subject
import com.madovygabor.maturimate.database.content.Task
import com.madovygabor.maturimate.database.content.Task_accepted_answer
import com.madovygabor.maturimate.database.content.Task_format
import com.madovygabor.maturimate.database.content.Task_key
import com.madovygabor.maturimate.database.content.Task_option
import com.madovygabor.maturimate.database.content.Topic
import com.madovygabor.maturimate.database.content.Unit_page
import com.madovygabor.maturimate.database.content.Unit_task
import com.madovygabor.maturimate.features.learning.domain.LearningError
import com.madovygabor.maturimate.features.learning.domain.model.AcceptedAnswer
import com.madovygabor.maturimate.features.learning.domain.model.KeySlot
import com.madovygabor.maturimate.features.learning.domain.model.BlockType
import com.madovygabor.maturimate.features.learning.domain.model.LearningUnit
import com.madovygabor.maturimate.features.learning.domain.model.PracticeKind
import com.madovygabor.maturimate.features.learning.domain.model.TaskFormat
import com.madovygabor.maturimate.features.learning.domain.model.Track
import com.madovygabor.maturimate.testutil.data
import com.madovygabor.maturimate.testutil.testDbDispatcher
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class ContentRepositoryImplTest {

    private val database = ContentDatabase(
        JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, foreignKeysOn()).also { ContentDatabase.Schema.create(it) }
    ).apply {
        subjectQueries.insert(Subject(1, "HU_MJL", "Magyar", "Maďarčina", "HU", null))
        topicQueries.insert(Topic(10, 1, null, "Stilisztika", null, 1, true, null))
        topicQueries.insert(Topic(11, null, 10, "Szóképek", null, 1, true, null))
        topicQueries.insert(Topic(12, null, 10, "Rejtett", null, 2, false, null))
        taskFormatQueries.insert(Task_format(1, "MATCHING", "Matching", "CHOICE", null))
        taskFormatQueries.insert(Task_format(2, "GAP_FILL", "Gap fill", "TEXT", null))
        taskFormatQueries.insert(Task_format(3, "TRUE_FALSE", "True or false", "CHOICE", null))
        // true comes first in the file, though "H" sorts before "I"
        taskQueries.insert(Task(102, 11, 3, "Igaz?", null, 1, null, true, false, 0))
        taskQueries.insertOption(Task_option(10201, 102, "ANSWER", "I", "igaz", null, true))
        taskQueries.insertOption(Task_option(10202, 102, "ANSWER", "H", "hamis", null, false))
        taskQueries.insertKey(Task_key(102, 1, null, 10201))
        taskQueries.insert(Task(100, 11, 1, "Párosítsd!", null, 2, null, true, false, 0))
        taskQueries.insertOption(Task_option(10001, 100, "PROMPT", "1", "Olyan, mint a tűz.", null, null))
        taskQueries.insertOption(Task_option(10002, 100, "ANSWER", "A", "hasonlat", "A hasonlat összehasonlít.", null))
        taskQueries.insertKey(Task_key(100, 1, 10001, 10002))
        taskQueries.insert(Task(101, 11, 2, "A metafora [[1]].", null, 1, null, false, false, 0))
        taskQueries.insertAcceptedAnswer(Task_accepted_answer(10101, 101, 1, "azonosít", false))
        learningUnitQueries.insert(Learning_unit(50, 11, "SUMMARY", "Mi a szókép?", null, 3, 5, 10, 1, true, 0, null))
        learningUnitQueries.insertPage(Unit_page(50, 1, "Mi a szókép?"))
        learningUnitQueries.insertPage(Unit_page(50, 2, null))
        learningUnitQueries.insertBlock(Page_block(50, 2, 1, "TIP", "Keresd a *mint* szót."))
        learningUnitQueries.insertBlock(Page_block(50, 1, 2, "EXAMPLE", "Te vagy a napom."))
        learningUnitQueries.insertBlock(Page_block(50, 1, 1, "PARAGRAPH", "A **szókép**..."))
        learningUnitQueries.insert(Learning_unit(51, 11, "PRACTICE", "Gyakorlás", "MINI", 4, 1, 10, 2, true, 0, "Szóképek"))
        learningUnitQueries.insertUnitTask(Unit_task(51, 101, 1, false))
        learningUnitQueries.insertUnitTask(Unit_task(51, 100, 2, true))
    }

    private val dbDispatcher = testDbDispatcher()
    private val repository = ContentRepositoryImpl({ database }, dbDispatcher)

    @Test
    fun subjectsAreMapped() = runBlocking {
        val subject = repository.subjects().data().single()
        assertEquals("HU_MJL", subject.code)
        assertEquals(Track.HU, subject.track)
    }

    @Test
    fun onlyPublishedTopicsAreReturned() = runBlocking {
        assertEquals(listOf(10L), repository.rootTopics(1).data().map { it.id })
        assertEquals(listOf(11L), repository.childTopics(10).data().map { it.id })
        assertEquals(listOf(10L, 11L, 12L), repository.subtreeTopicIds(10).data())
    }

    @Test
    fun aHiddenTopicOrUnitIsNotFoundByItsId() = runBlocking {
        database.learningUnitQueries.insert(Learning_unit(52, 11, "SUMMARY", "Rejtett lecke", null, 3, 5, 10, 3, false, 0, null))

        assertEquals(OperationResult.Error(LearningError.NOT_FOUND), repository.topic(12))
        assertEquals(OperationResult.Error(LearningError.NOT_FOUND), repository.unit(52))
        assertEquals("Szóképek", repository.topic(11).data().title)
        assertEquals("Mi a szókép?", repository.unit(50).data().title)
    }

    @Test
    fun unitsAreMappedByType() = runBlocking {
        val (listed, practice) = repository.units(11).data()
        assertIs<LearningUnit.Summary>(listed)
        // a listing comes without the text of the lesson; the lesson itself has its pages
        assertEquals(emptyList(), listed.pages)
        val summary = repository.unit(listed.id).data()
        assertIs<LearningUnit.Summary>(summary)
        assertEquals(listOf("Mi a szókép?", null), summary.pages.map { it.title })
        // blocks come back in block order, whatever the order they were written in
        assertEquals(listOf(BlockType.PARAGRAPH, BlockType.EXAMPLE), summary.pages[0].blocks.map { it.type })
        assertEquals("A **szókép**...", summary.pages[0].blocks[0].text)
        assertEquals(BlockType.TIP, summary.pages[1].blocks.single().type)
        assertIs<LearningUnit.Practice>(practice)
        assertEquals(PracticeKind.MINI, practice.kind)
        assertEquals(1, practice.roundSize)
    }

    @Test
    fun theGroupOfAStepIsMapped() = runBlocking {
        val (lesson, practice) = repository.units(11).data()
        assertEquals(null, lesson.group)
        assertEquals("Szóképek", practice.group)
        assertEquals("Szóképek", repository.unit(51).data().group)
    }

    @Test
    fun trueFalseOptionsKeepTheirMeaningWhateverTheLabel() = runBlocking {
        assertEquals(mapOf("I" to true, "H" to false), repository.task(102).data().options.associate { it.label to it.isTrue })
        // every other format has no is_true
        assertEquals(listOf<Boolean?>(null, null), repository.task(100).data().options.map { it.isTrue })
    }

    @Test
    fun wrongOptionExplanationIsMapped() = runBlocking {
        val options = repository.task(100).data().options
        assertEquals("A hasonlat összehasonlít.", options.first { it.label == "A" }.why)
        assertEquals(null, options.first { it.label == "1" }.why)
    }

    @Test
    fun unitTasksListCoreTasksFirst() = runBlocking {
        val tasks = repository.unitTasks(51).data()
        assertEquals(listOf(100L, 101L), tasks.map { it.taskId })
        assertEquals(listOf(true, false), tasks.map { it.isCore })
        assertEquals(false, tasks.last().isActive)
    }

    @Test
    fun keysAreMappedToOptionLabels() = runBlocking {
        val task = repository.task(100).data()
        assertEquals(TaskFormat.MATCHING, task.format)
        assertEquals(listOf(KeySlot(slot = 1, optionLabel = "A", promptLabel = "1")), task.key)
    }

    @Test
    fun optionsComeInTheOrderOfTheContentFile() = runBlocking {
        assertEquals(listOf("I", "H"), repository.task(102).data().options.map { it.label })
    }

    @Test
    fun typedTaskHasAcceptedAnswers() = runBlocking {
        val task = repository.task(101).data()
        assertEquals(listOf(AcceptedAnswer(1, "azonosít", caseSensitive = false)), task.acceptedAnswers)
        assertEquals(false, task.isActive)
    }

    @Test
    fun missingRowIsNotFound() = runBlocking {
        assertEquals(OperationResult.Error(LearningError.NOT_FOUND), repository.task(999))
        assertEquals(OperationResult.Error(LearningError.NOT_FOUND), repository.unit(999))
    }

    @Test
    fun noInstalledContentIsReported() = runBlocking {
        val empty = ContentRepositoryImpl(ContentDatabaseSource { null }, dbDispatcher)
        assertEquals(OperationResult.Error(LearningError.NO_CONTENT), empty.subjects())
        assertEquals(OperationResult.Error(LearningError.NO_CONTENT), empty.courseSnapshot())
        assertEquals(OperationResult.Error(LearningError.NO_CONTENT), empty.tasks(emptyList()))
    }

    @Test
    fun courseSnapshotReturnsPublishedTopicsAndUnitsWithoutPagesInOneCall() = runBlocking {
        val snapshot = repository.courseSnapshot().data()
        assertEquals(listOf(1L), snapshot.subjects.map { it.id })
        assertEquals(listOf(10L, 11L), snapshot.topics.map { it.id })
        assertEquals(listOf(50L, 51L), snapshot.units.map { it.id })
        val summary = assertIs<LearningUnit.Summary>(snapshot.units.first())
        assertEquals(emptyList(), summary.pages)
    }

    @Test
    fun bulkTasksPreserveRequestedOrderOptionOrderAndBatchOverFiveHundredIds() = runBlocking {
        assertEquals(emptyList(), repository.tasks(emptyList()).data())

        val selected = repository.tasks(listOf(102L, 100L, 999L)).data()
        assertEquals(listOf(102L, 100L), selected.map { it.id })
        assertEquals(listOf("I", "H"), selected[0].options.map { it.label })

        // Verify chunking above 500 IDs works well below SQLite's bind parameter limit.
        val bulkDb = ContentDatabase(
            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, foreignKeysOn()).also { ContentDatabase.Schema.create(it) }
        ).apply {
            subjectQueries.insert(Subject(1, "HU_MJL", "Magyar", "Maďarčina", "HU", null))
            topicQueries.insert(Topic(10, 1, null, "Stilisztika", null, 1, true, null))
            taskFormatQueries.insert(Task_format(1, "TRUE_FALSE", "TF", "CHOICE", null))
            (1L..520L).forEach { id ->
                taskQueries.insert(Task(id, 10, 1, "Q$id", null, 1, null, true, false, 0))
            }
        }
        val bulkRepo = ContentRepositoryImpl({ bulkDb }, dbDispatcher)
        val ids = (520L downTo 1L).toList()
        val loaded = bulkRepo.tasks(ids).data()
        assertEquals(ids, loaded.map { it.id })
    }
}
