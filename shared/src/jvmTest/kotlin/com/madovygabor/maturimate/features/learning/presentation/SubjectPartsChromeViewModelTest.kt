package com.madovygabor.maturimate.features.learning.presentation

import com.madovygabor.maturimate.features.learning.domain.TopicSearch
import com.madovygabor.maturimate.testutil.awaitCondition
import com.madovygabor.maturimate.testutil.awaitFirst
import com.madovygabor.maturimate.testutil.flushMain
import com.madovygabor.maturimate.testutil.runOnMain
import kotlinx.coroutines.flow.MutableStateFlow
import kotlin.test.Test
import com.madovygabor.maturimate.core.domain.error.OperationResult
import com.madovygabor.maturimate.features.learning.domain.LearningCourse
import com.madovygabor.maturimate.features.learning.domain.LearningError
import com.madovygabor.maturimate.features.learning.domain.ProgressRepository
import com.madovygabor.maturimate.features.learning.domain.model.UnitProgress
import com.madovygabor.maturimate.testutil.unsupported
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SubjectPartsChromeViewModelTest : LearningViewModelTestBase() {

    @Test
    fun showLoadsThePartsOfTheSubject() = runOnMain {
        val viewModel = SubjectPartsChromeViewModel(course(completed = setOf(50)))
        viewModel.show(1L)
        val state = viewModel.state.awaitFirst { it.loaded }

        assertEquals(1L, state.subjectId)
        assertEquals(listOf(10L), state.parts.map { it.topic.id })
        assertEquals(1, state.parts.single().childTopics)
        assertEquals(1, state.parts.single().steps.done)
    }

    @Test
    fun searchIsScopedToTheShownSubjectAndResetsWithAnotherSubject() = runOnMain {
        val viewModel = SubjectPartsChromeViewModel(course(), topicSearch = TopicSearch(content))
        viewModel.show(1L)
        viewModel.state.awaitFirst { it.loaded }

        viewModel.onSearchQueryChange("szó")
        awaitCondition { viewModel.searchHits.value.isNotEmpty() }
        assertEquals(listOf(10L, 11L), viewModel.searchHits.value.single().topicIds)

        // a subject without content: an empty search, no parts
        viewModel.show(99L)
        assertEquals("", viewModel.searchQuery.value)
        assertTrue(viewModel.searchHits.value.isEmpty())
        val other = viewModel.state.awaitFirst { it.loaded }
        assertEquals(99L, other.subjectId)
        assertTrue(other.parts.isEmpty())

        viewModel.onSearchQueryChange("szó")
        flushMain()
        assertTrue(viewModel.searchHits.value.isEmpty())
    }

    @Test
    fun aShortQueryClearsTheHits() = runOnMain {
        val viewModel = SubjectPartsChromeViewModel(course(), topicSearch = TopicSearch(content))
        viewModel.show(1L)
        viewModel.onSearchQueryChange("szó")
        awaitCondition { viewModel.searchHits.value.isNotEmpty() }
        viewModel.onSearchQueryChange("s")
        assertTrue(viewModel.searchHits.value.isEmpty())
    }

    @Test
    fun contentEpochReadsThePartsAgain() = runOnMain {
        val epoch = MutableStateFlow(0L)
        var completed = emptySet<Long>()
        val viewModel = SubjectPartsChromeViewModel(course { completed }, epoch)
        viewModel.show(1L)
        assertEquals(0, viewModel.state.awaitFirst { it.loaded }.parts.single().steps.done)

        completed = setOf(50L)
        epoch.value = 1L
        awaitCondition { viewModel.state.value.parts.singleOrNull()?.steps?.done == 1 }
        // showing the same subject again keeps what is loaded
        viewModel.show(1L)
        assertEquals(1, viewModel.state.value.parts.single().steps.done)
    }

    @Test
    fun aFailedFirstReadIsMarkedFailed() = runOnMain {
        val viewModel = SubjectPartsChromeViewModel(course(fails = true))
        viewModel.show(1L)
        val state = viewModel.state.awaitFirst { it.loaded }
        assertTrue(state.failed)
        assertTrue(state.parts.isEmpty())
    }

    @Test
    fun aFailedLaterReadKeepsThePartsAndIsNotFailed() = runOnMain {
        var failing = false
        val course = LearningCourse(
            content,
            object : ProgressRepository by unsupported<ProgressRepository>() {
                override suspend fun unitProgress(): OperationResult<List<UnitProgress>, LearningError> =
                    if (failing) OperationResult.Error(LearningError.DATABASE_ERROR) else OperationResult.Success(emptyList())
            },
        )
        val viewModel = SubjectPartsChromeViewModel(course)
        viewModel.show(1L)
        assertEquals(1, viewModel.state.awaitFirst { it.loaded }.parts.size)

        failing = true
        viewModel.refresh()
        flushMain()
        awaitCondition { viewModel.state.value.loaded }
        assertEquals(1, viewModel.state.value.parts.size)
        assertFalse(viewModel.state.value.failed)
    }
}
