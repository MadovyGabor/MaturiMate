package com.madovygabor.maturimate.features.learning.presentation

import com.madovygabor.maturimate.features.learning.domain.TopicSearch
import com.madovygabor.maturimate.testutil.awaitCondition
import com.madovygabor.maturimate.testutil.awaitFirst
import com.madovygabor.maturimate.testutil.flushMain
import com.madovygabor.maturimate.testutil.runOnMain
import kotlinx.coroutines.flow.MutableStateFlow
import kotlin.test.Test
import kotlin.test.assertEquals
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
}
