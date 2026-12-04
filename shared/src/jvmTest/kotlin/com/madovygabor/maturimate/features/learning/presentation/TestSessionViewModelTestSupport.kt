package com.madovygabor.maturimate.features.learning.presentation

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.madovygabor.maturimate.core.database.LocalUserProvider
import com.madovygabor.maturimate.core.database.foreignKeysOn
import com.madovygabor.maturimate.database.content.ContentDatabase
import com.madovygabor.maturimate.database.content.Learning_unit
import com.madovygabor.maturimate.database.content.Subject
import com.madovygabor.maturimate.database.content.Task
import com.madovygabor.maturimate.database.content.Task_accepted_answer
import com.madovygabor.maturimate.database.content.Task_format
import com.madovygabor.maturimate.database.content.Task_key
import com.madovygabor.maturimate.database.content.Task_option
import com.madovygabor.maturimate.database.content.Topic
import com.madovygabor.maturimate.database.content.Unit_task
import com.madovygabor.maturimate.database.user.UserDatabase
import com.madovygabor.maturimate.features.learning.data.ContentRepositoryImpl
import com.madovygabor.maturimate.features.learning.data.ProgressRepositoryImpl
import com.madovygabor.maturimate.features.learning.domain.TestRecorder
import com.madovygabor.maturimate.features.learning.domain.model.TaskFormat
import com.madovygabor.maturimate.testutil.awaitFirst
import com.madovygabor.maturimate.testutil.testDbDispatcher
import kotlin.random.Random
import kotlin.time.ExperimentalTime

/**
 * Test 50 (a round of 3) has the required tasks 100 (multiple choice) and 101 (true or false) and the others 103 (short
 * answer), 104 and 106 (multiple choice), and 105, which is switched off. Test 51 (a round of 4) has the required
 * ordering 110, gaps from a list 111, typed gaps 112 and matching 102. Test 52 is a lesson, test 53 has no task.
 */
@OptIn(ExperimentalTime::class)
abstract class TestSessionViewModelTestBase {

    private val database = ContentDatabase(
        JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, foreignKeysOn()).also { ContentDatabase.Schema.create(it) }
    ).apply {
        subjectQueries.insert(Subject(1, "HU_MJL", "Magyar", "Maďarčina", "HU", null))
        topicQueries.insert(Topic(10, 1, null, "Nyelvtan", null, 1, true, null))
        taskFormatQueries.insert(Task_format(1, "MC_SINGLE", "MC", "CHOICE", null))
        taskFormatQueries.insert(Task_format(2, "TRUE_FALSE", "TF", "CHOICE", null))
        taskFormatQueries.insert(Task_format(3, "MATCHING", "M", "CHOICE", null))
        taskFormatQueries.insert(Task_format(4, "ORDERING", "O", "CHOICE", null))
        taskFormatQueries.insert(Task_format(5, "GAP_CHOICE", "GC", "CHOICE", null))
        taskFormatQueries.insert(Task_format(6, "GAP_FILL", "GF", "TEXT", null))
        taskFormatQueries.insert(Task_format(7, "SHORT_ANSWER", "SA", "TEXT", null))

        // 100: multiple choice, B is right and A has an explanation
        taskQueries.insert(Task(100, 10, 1, "Melyik?", "Mert B.", 1, null, true, false, 0))
        taskQueries.insertOption(Task_option(10001, 100, "ANSWER", "A", "hasonlat", "A hasonlat összehasonlít.", null))
        taskQueries.insertOption(Task_option(10002, 100, "ANSWER", "B", "metafora", null, null))
        taskQueries.insertKey(Task_key(100, 1, null, 10002))
        // 101: true or false
        taskQueries.insert(Task(101, 10, 2, "Igaz?", null, 1, null, true, false, 0))
        taskQueries.insertOption(Task_option(10101, 101, "ANSWER", "I", "igaz", null, null))
        taskQueries.insertOption(Task_option(10102, 101, "ANSWER", "H", "hamis", null, null))
        taskQueries.insertKey(Task_key(101, 1, null, 10101))
        // 102: matching, 1 goes with A and 2 with B
        taskQueries.insert(Task(102, 10, 3, "Párosítsd!", null, 2, null, true, false, 0))
        taskQueries.insertOption(Task_option(10201, 102, "PROMPT", "1", "Olyan, mint a tűz.", null, null))
        taskQueries.insertOption(Task_option(10202, 102, "ANSWER", "A", "hasonlat", null, null))
        taskQueries.insertOption(Task_option(10203, 102, "PROMPT", "2", "Te vagy a napom.", null, null))
        taskQueries.insertOption(Task_option(10204, 102, "ANSWER", "B", "metafora", null, null))
        taskQueries.insertKey(Task_key(102, 1, 10201, 10202))
        taskQueries.insertKey(Task_key(102, 2, 10203, 10204))
        // 103: short answer
        taskQueries.insert(Task(103, 10, 7, "Hogy hívjuk?", null, 1, 1, true, false, 0))
        taskQueries.insertAcceptedAnswer(Task_accepted_answer(10301, 103, 1, "megszemélyesítés", false))
        // 104 and 106 (multiple choice), 105 (switched off)
        for (id in 104L..106L) {
            taskQueries.insert(Task(id, 10, 1, "Még?", null, 1, null, id != 105L, false, 0))
            taskQueries.insertOption(Task_option(id * 100 + 1, id, "ANSWER", "A", "a", null, null))
            taskQueries.insertOption(Task_option(id * 100 + 2, id, "ANSWER", "B", "b", null, null))
            taskQueries.insertKey(Task_key(id, 1, null, id * 100 + 1))
        }
        // 110: ordering, the right order is B, D, A, C
        taskQueries.insert(Task(110, 10, 4, "Sorrend?", null, 1, null, true, false, 0))
        listOf("A", "B", "C", "D").forEachIndexed { i, label -> taskQueries.insertOption(Task_option(11001L + i, 110, "ANSWER", label, label.lowercase(), null, null)) }
        taskQueries.insertKey(Task_key(110, 1, null, 11002))
        taskQueries.insertKey(Task_key(110, 2, null, 11004))
        taskQueries.insertKey(Task_key(110, 3, null, 11001))
        taskQueries.insertKey(Task_key(110, 4, null, 11003))
        // 111: gaps from a list, A in the first gap and B in the second
        taskQueries.insert(Task(111, 10, 5, "Az [[1]] és az [[2]].", null, 2, null, true, false, 0))
        listOf("anafora", "ellentét", "fokozás").forEachIndexed { i, word -> taskQueries.insertOption(Task_option(11101L + i, 111, "ANSWER", "ABC"[i].toString(), word, null, null)) }
        taskQueries.insertKey(Task_key(111, 1, null, 11101))
        taskQueries.insertKey(Task_key(111, 2, null, 11102))
        // 112: typed gaps
        taskQueries.insert(Task(112, 10, 6, "A [[1]] és a [[2]].", null, 2, null, true, false, 0))
        taskQueries.insertAcceptedAnswer(Task_accepted_answer(11201, 112, 1, "azonosít", false))
        taskQueries.insertAcceptedAnswer(Task_accepted_answer(11202, 112, 2, "összehasonlít", false))

        learningUnitQueries.insert(Learning_unit(50, 10, "PRACTICE", "Mini teszt", "MINI", 2, 3, 10, 1, true, 0, null))
        listOf(100L to true, 101L to true, 103L to false, 104L to false, 105L to false, 106L to false)
            .forEachIndexed { index, (id, required) -> learningUnitQueries.insertUnitTask(Unit_task(50, id, index + 1L, required)) }
        learningUnitQueries.insert(Learning_unit(51, 10, "PRACTICE", "Más formátumok", "MINI", 2, 4, 10, 2, true, 0, null))
        listOf(110L, 111L, 112L, 102L).forEachIndexed { index, id -> learningUnitQueries.insertUnitTask(Unit_task(51, id, index + 1L, true)) }
        learningUnitQueries.insert(Learning_unit(52, 10, "SUMMARY", "Lecke", null, 3, 5, 10, 3, true, 0, null))
        learningUnitQueries.insert(Learning_unit(53, 10, "PRACTICE", "Üres", "MINI", 2, 3, 10, 4, true, 0, null))
    }

    private val dbDispatcher = testDbDispatcher()
    private val content = ContentRepositoryImpl({ database }, dbDispatcher)
    private val userDatabase = UserDatabase(
        JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, foreignKeysOn()).also { UserDatabase.Schema.create(it) }
    )
    protected val progress = ProgressRepositoryImpl(userDatabase, LocalUserProvider(userDatabase), dbDispatcher)
    private val recorder = TestRecorder(progress)

    protected fun session(unitId: Long, seed: Int = 1) = TestSessionViewModel(unitId, content, recorder, Random(seed))

    protected suspend fun TestSessionViewModel.ready() = state.awaitFirst { it !is TestUiState.Loading }

    protected val TestSessionViewModel.current get() = state.value as TestUiState.Ready

    /** Answers the task on the screen rightly. */
    protected fun TestSessionViewModel.solve() {
        val task = current.task
        when (task.format) {
            TaskFormat.MATCHING -> task.key.sortedBy { it.slot }.forEach { activate(it.slot); pick(it.optionLabel) }
            TaskFormat.ORDERING, TaskFormat.GAP_CHOICE -> task.key.sortedBy { it.slot }.forEach { pick(it.optionLabel) }
            TaskFormat.GAP_FILL, TaskFormat.SHORT_ANSWER -> task.acceptedAnswers.groupBy { it.slot }.forEach { (slot, list) -> typeIn(slot, list.first().text) }
            else -> select(task.key.first().optionLabel)
        }
    }

    /** Answers a multiple-choice or true-or-false task wrongly, a short answer too. */
    protected fun TestSessionViewModel.solveWrongly() {
        val task = current.task
        if (task.format == TaskFormat.SHORT_ANSWER) type("zzz")
        else select(task.options.first { opt -> task.key.none { it.optionLabel == opt.label } }.label)
    }

    protected fun TestSessionViewModel.checkAndNext() { check(); next() }

    /** Solves tasks until the one on the screen has the [format]. */
    protected fun TestSessionViewModel.advanceTo(format: TaskFormat) {
        while (current.task.format != format) { solve(); checkAndNext() }
    }
}
