package com.madovygabor.maturimate.features.learning.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.madovygabor.maturimate.core.domain.error.OperationResult
import com.madovygabor.maturimate.features.learning.domain.LearningCourse
import com.madovygabor.maturimate.features.learning.domain.TopicSearch
import com.madovygabor.maturimate.features.learning.domain.TopicSearchHit
import com.madovygabor.maturimate.features.learning.domain.model.TopicSummary
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch

/**
 * The big parts of the subject shown in the part switcher of the wide subjects tab. [loaded] is false until the
 * parts of [subjectId] were read once; until then [parts] is empty. The wide subject root reads it to choose what to draw.
 */
data class SubjectPartsChromeState(
    val subjectId: Long? = null,
    val parts: List<TopicSummary> = emptyList(),
    val loaded: Boolean = false,
    /** True when the first read of the parts failed; a later failure keeps the parts and leaves this false. */
    val failed: Boolean = false,
)

/**
 * The part switcher and the subject search above the topics on wide screens. One instance serves the whole subjects
 * tab: [show] switches it to another subject. The topics themselves belong to the topic screen (`TopicViewModel`).
 */
class SubjectPartsChromeViewModel(
    private val course: LearningCourse,
    contentEpoch: StateFlow<Long> = MutableStateFlow(0L),
    private val topicSearch: TopicSearch? = null,
) : ViewModel() {

    private val _state = MutableStateFlow(SubjectPartsChromeState())
    val state: StateFlow<SubjectPartsChromeState> = _state.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _searchHits = MutableStateFlow<List<TopicSearchHit>>(emptyList())
    val searchHits: StateFlow<List<TopicSearchHit>> = _searchHits.asStateFlow()

    private var loadJob: Job? = null
    private var searchJob: Job? = null

    init {
        viewModelScope.launch {
            contentEpoch.drop(1).collect { refresh() }
        }
    }

    /** Shows the parts of [subjectId]; a new subject starts with an empty search. */
    fun show(subjectId: Long) {
        if (_state.value.subjectId == subjectId) return
        _state.value = SubjectPartsChromeState(subjectId = subjectId)
        _searchQuery.value = ""
        _searchHits.value = emptyList()
        searchJob?.cancel()
        refresh()
    }

    /** Reads the parts again, so progress made deeper in shows in the switcher. */
    fun refresh() {
        val subjectId = _state.value.subjectId ?: return
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            val result = course.parts(subjectId)
            if (_state.value.subjectId != subjectId) return@launch
            _state.value = when (result) {
                is OperationResult.Success -> SubjectPartsChromeState(subjectId, result.data.topics, loaded = true)
                // keep what is shown when a later read fails; only a failed first read is a failure
                is OperationResult.Error -> _state.value.let { it.copy(loaded = true, failed = !it.loaded || it.failed) }
            }
        }
    }

    fun onSearchQueryChange(query: String) {
        _searchQuery.value = query
        searchJob?.cancel()
        val subjectId = _state.value.subjectId
        if (topicSearch == null || subjectId == null || query.trim().length < TopicSearch.MIN_QUERY_LENGTH) {
            _searchHits.value = emptyList()
            return
        }
        searchJob = viewModelScope.launch {
            val result = topicSearch.search(query, subjectIds = setOf(subjectId))
            if (result is OperationResult.Success) _searchHits.value = result.data
        }
    }
}
