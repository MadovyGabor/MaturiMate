package com.madovygabor.maturimate.features.learning.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.madovygabor.maturimate.core.domain.error.OperationResult
import com.madovygabor.maturimate.features.learning.domain.LearningCourse
import com.madovygabor.maturimate.features.learning.domain.TopicSearch
import com.madovygabor.maturimate.features.learning.domain.TopicSearchHit
import com.madovygabor.maturimate.features.learning.domain.model.SubjectProgress
import com.madovygabor.maturimate.features.userProfile.domain.CatalogSubject
import com.madovygabor.maturimate.features.userProfile.domain.UserProfileRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch

/** A subject of the user. [progress] is null while the installed content has no such subject ("Hamarosan"). */
data class SubjectCard(val subject: CatalogSubject, val progress: SubjectProgress?)

sealed interface SubjectListUiState {
    data object Loading : SubjectListUiState
    data class Ready(val cards: List<SubjectCard>) : SubjectListUiState
    data object Failed : SubjectListUiState
}

/** The subjects tab: the user's subjects, each with the progress in the installed content. */
class SubjectListViewModel(
    private val profileRepository: UserProfileRepository,
    private val course: LearningCourse,
    contentEpoch: StateFlow<Long> = MutableStateFlow(0L),
    private val topicSearch: TopicSearch? = null,
) : ViewModel() {

    private val _state = MutableStateFlow<SubjectListUiState>(SubjectListUiState.Loading)
    val state: StateFlow<SubjectListUiState> = _state.asStateFlow()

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

    /** Reads again, so progress made on another screen shows when the user comes back. */
    fun refresh() {
        refreshJob?.cancel()
        refreshJob = viewModelScope.launch {
            val profile = try {
                profileRepository.currentProfile()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                if (_state.value !is SubjectListUiState.Ready) _state.value = SubjectListUiState.Failed
                return@launch
            }
            val subjects = profile?.subjects.orEmpty()
                .mapNotNull { CatalogSubject.byId(it.subjectId) }
                .sortedBy { it.ordinal }
                .distinct()
            _state.value = when (val installed = course.subjects()) {
                is OperationResult.Success -> SubjectListUiState.Ready(
                    subjects.map { subject -> SubjectCard(subject, installed.data.firstOrNull { it.subjectId == subject.id }) }
                )
                // keep what is shown when a later read fails
                is OperationResult.Error ->
                    if (_state.value is SubjectListUiState.Ready) _state.value else SubjectListUiState.Failed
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
        val subjectIds = (_state.value as? SubjectListUiState.Ready)?.cards
            ?.mapNotNull { it.progress?.subjectId }
            ?.toSet()
        searchJob = viewModelScope.launch {
            val result = topicSearch.search(query, subjectIds = subjectIds)
            if (result is OperationResult.Success) _searchHits.value = result.data
        }
    }
}
