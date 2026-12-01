package com.madovygabor.maturimate.features.learning.presentation

import com.madovygabor.maturimate.core.presentation.utils.UiText
import com.madovygabor.maturimate.core.presentation.utils.snackbar.SnackbarController
import com.madovygabor.maturimate.features.learning.domain.model.TopicLevel
import com.madovygabor.maturimate.testutil.awaitFirst
import com.madovygabor.maturimate.testutil.runOnMain
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class TopicViewModelTest : LearningViewModelTestBase() {

    private suspend fun TopicViewModel.loaded(): TopicUiState {
        refresh()
        return state.awaitFirst { it !is TopicUiState.Loading }
    }

    @Test
    fun partsOfASubjectAreListed() = runOnMain {
        val state = TopicViewModel(course(), TopicTarget.SubjectParts(1), SnackbarController()).loaded()

        assertIs<TopicUiState.Ready>(state)
        val level = assertIs<TopicLevel.Branch>(state.level)
        assertEquals(listOf(10L), level.topics.map { it.topic.id })
    }

    @Test
    fun aLeafTopicShowsItsPath() = runOnMain {
        val state = TopicViewModel(course(completed = setOf(50)), TopicTarget.Topic(11), SnackbarController()).loaded()

        assertIs<TopicUiState.Ready>(state)
        val path = assertIs<TopicLevel.Path>(state.level)
        assertEquals("Szóképek", path.title)
        assertEquals(2, path.steps.size)
    }

    @Test
    fun aLockedStepSaysItIsLocked() = runOnMain {
        val snackbar = SnackbarController()
        val viewModel = TopicViewModel(course(), TopicTarget.Topic(11), snackbar)

        viewModel.onLockedStepClicked()

        assertIs<UiText.StringRes>(snackbar.events.awaitFirst().message)
    }

    @Test
    fun anUnknownTopicFails() = runOnMain {
        assertIs<TopicUiState.Failed>(TopicViewModel(course(), TopicTarget.Topic(999), SnackbarController()).loaded())
    }
}
