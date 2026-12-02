package com.madovygabor.maturimate.features.learning.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.madovygabor.maturimate.core.domain.error.OperationResult
import com.madovygabor.maturimate.core.presentation.utils.UiText
import com.madovygabor.maturimate.core.presentation.utils.snackbar.SnackbarController
import com.madovygabor.maturimate.features.learning.domain.LearningCourse
import com.madovygabor.maturimate.features.learning.domain.LearningError
import com.madovygabor.maturimate.features.learning.domain.TopicSearch
import com.madovygabor.maturimate.features.learning.domain.TopicSearchHit
import com.madovygabor.maturimate.features.learning.domain.model.TopicLevel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import maturimate.shared.generated.resources.Res
import maturimate.shared.generated.resources.test_locked

/** What a level of the topic tree is read for: the parts of a subject, or one topic. */
sealed interface TopicTarget {
    data class SubjectParts(val subjectId: Long) : TopicTarget
    data class Topic(val topicId: Long) : TopicTarget
}

sealed interface TopicUiState {
    data object Loading : TopicUiState
    data class Ready(val level: TopicLevel) : TopicUiState
    data object Failed : TopicUiState
}

/** The parts of a subject, the topics below a topic, or the path of a topic. */
class TopicViewModel(
    private val course: LearningCourse,
    private val target: TopicTarget,
    private val snackbarController: SnackbarController,
    contentEpoch: StateFlow<Long> = MutableStateFlow(0L),
    private val topicSearch: TopicSearch? = null,
) : ViewModel() {

    private val _state = MutableStateFlow<TopicUiState>(TopicUiState.Loading)
    val state: StateFlow<TopicUiState> = _state.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _searchHits = MutableStateFlow<List<TopicSearchHit>>(emptyList())
    val searchHits: StateFlow<List<TopicSearchHit>> = _searchHits.asStateFlow()

    private var refreshJob: Job? = null
    private var searchJob: Job? = null

    init {
        viewModelScope.launch {
            contentEpoch.drop(1).collect { refresh() }
        }
    }

    /** A step ahead is locked until the ones before it are done; a tap on it says so. */
    fun onLockedStepClicked() {
        viewModelScope.launch { snackbarController.showSnackbar(UiText.StringRes(Res.string.test_locked)) }
    }

    /** Hides any locked-step snackbar when leaving the screen or opening an unlocked step. */
    fun dismissNotice() {
        snackbarController.dismiss()
    }

    /** Reads again, so progress made on another screen shows when the user comes back. */
    fun refresh() {
        refreshJob?.cancel()
        refreshJob = viewModelScope.launch {
            val result = when (target) {
                is TopicTarget.SubjectParts -> course.parts(target.subjectId)
                is TopicTarget.Topic -> course.topic(target.topicId)
            }
            _state.value = when (result) {
                is OperationResult.Success -> TopicUiState.Ready(result.data)
                // NOT_FOUND transitions even from Ready so removed topics after a content swap are not kept stale
                is OperationResult.Error ->
                    if (result.error == LearningError.NOT_FOUND || _state.value !is TopicUiState.Ready) TopicUiState.Failed
                    else _state.value
            }
            if (_searchQuery.value.trim().length >= TopicSearch.MIN_QUERY_LENGTH) {
                runSearch(_searchQuery.value)
            }
        }
    }

    fun onSearchQueryChange(query: String) {
        _searchQuery.value = query
        runSearch(query)
    }

    private fun runSearch(query: String) {
        searchJob?.cancel()
        if (topicSearch == null || query.trim().length < TopicSearch.MIN_QUERY_LENGTH) {
            _searchHits.value = emptyList()
            return
        }
        val subjectIds = (target as? TopicTarget.SubjectParts)?.let { setOf(it.subjectId) }
        val branchTopicId = (target as? TopicTarget.Topic)?.topicId
        searchJob = viewModelScope.launch {
            val result = topicSearch.search(query, subjectIds = subjectIds, branchTopicId = branchTopicId)
            if (result is OperationResult.Success) _searchHits.value = result.data
        }
    }
}
