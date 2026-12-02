package com.madovygabor.maturimate.features.learning.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.madovygabor.maturimate.core.presentation.theme.layout
import com.madovygabor.maturimate.core.presentation.theme.spacing
import com.madovygabor.maturimate.core.presentation.uiComponents.AppDelayedSpinner
import com.madovygabor.maturimate.core.presentation.uiComponents.AppLoadError
import com.madovygabor.maturimate.core.presentation.uiComponents.AppProgressCard
import com.madovygabor.maturimate.core.presentation.uiComponents.CardProgress
import com.madovygabor.maturimate.features.learning.domain.TopicSearchHit
import com.madovygabor.maturimate.features.userProfile.domain.CatalogSubject
import com.madovygabor.maturimate.features.userProfile.presentation.label
import maturimate.shared.generated.resources.Res
import maturimate.shared.generated.resources.learning_steps_fraction
import maturimate.shared.generated.resources.learning_subject_parts
import maturimate.shared.generated.resources.learning_subjects_empty
import maturimate.shared.generated.resources.learning_subjects_intro
import maturimate.shared.generated.resources.learning_subjects_title
import maturimate.shared.generated.resources.subjects_coming_soon
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/** The subjects tab: the user's subjects with their progress. */
@Composable
fun SubjectListScreen(
    onSubjectClick: (CatalogSubject) -> Unit,
    onSearchHitClick: (TopicSearchHit) -> Unit = {},
    viewModel: SubjectListViewModel = koinViewModel(),
) {
    // read again whenever the screen comes back, so progress made deeper in shows here
    LaunchedEffect(Unit) { viewModel.refresh() }
    val state by viewModel.state.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val searchHits by viewModel.searchHits.collectAsState()
    SubjectListContent(
        state = state,
        onSubjectClick = onSubjectClick,
        onRetry = viewModel::refresh,
        searchQuery = searchQuery,
        searchHits = searchHits,
        onSearchQueryChange = viewModel::onSearchQueryChange,
        onSearchHitClick = onSearchHitClick,
    )
}

@Composable
fun SubjectListContent(
    state: SubjectListUiState,
    onSubjectClick: (CatalogSubject) -> Unit,
    onRetry: () -> Unit,
    searchQuery: String = "",
    searchHits: List<TopicSearchHit> = emptyList(),
    onSearchQueryChange: (String) -> Unit = {},
    onSearchHitClick: (TopicSearchHit) -> Unit = {},
) {
    val spacing = MaterialTheme.spacing
    val layout = MaterialTheme.layout
    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        val columns = if (maxWidth >= layout.breakpointMedium) 2 else 1
        val gridMaxWidth = if (state is SubjectListUiState.Ready && state.cards.size <= 2 && maxWidth >= layout.breakpointMedium) {
            layout.breakpointExpanded
        } else {
            layout.contentMaxWidth * 2
        }
        LazyVerticalGrid(
            columns = GridCells.Fixed(columns),
            modifier = Modifier.widthIn(max = gridMaxWidth),
            contentPadding = PaddingValues(spacing.space4),
            verticalArrangement = Arrangement.spacedBy(spacing.space3),
            horizontalArrangement = Arrangement.spacedBy(spacing.space3),
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column(
                    modifier = Modifier.padding(bottom = spacing.space1),
                    verticalArrangement = Arrangement.spacedBy(spacing.space1),
                ) {
                    Text(stringResource(Res.string.learning_subjects_title), style = MaterialTheme.typography.headlineMedium)
                    Text(
                        stringResource(Res.string.learning_subjects_intro),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            when (state) {
                SubjectListUiState.Loading -> item(span = { GridItemSpan(maxLineSpan) }) {
                    AppDelayedSpinner(Modifier.fillMaxWidth().padding(vertical = spacing.space6))
                }
                SubjectListUiState.Failed -> item(span = { GridItemSpan(maxLineSpan) }) { AppLoadError(onRetry) }
                is SubjectListUiState.Ready -> {
                    if (state.cards.any { it.progress != null }) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            TopicSearchSection(
                                query = searchQuery,
                                hits = searchHits,
                                onQueryChange = onSearchQueryChange,
                                onHitClick = onSearchHitClick,
                            )
                        }
                    }
                    if (state.cards.isEmpty()) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            Text(stringResource(Res.string.learning_subjects_empty), style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                    items(state.cards, key = { it.subject.id }) { card ->
                        SubjectCardItem(card, onClick = { onSubjectClick(card.subject) })
                    }
                }
            }
        }
    }
}

/** One subject; without installed content it is greyed with a "Hamarosan" tag and cannot be opened. */
@Composable
private fun SubjectCardItem(card: SubjectCard, onClick: () -> Unit) {
    val progress = card.progress
    AppProgressCard(
        title = stringResource(card.subject.label),
        meta = progress?.let { stringResource(Res.string.learning_subject_parts, it.parts) },
        progress = progress?.let { CardProgress(it.steps.fraction, stringResource(Res.string.learning_steps_fraction, it.steps.done, it.steps.total)) },
        tag = if (progress == null) stringResource(Res.string.subjects_coming_soon) else null,
        onClick = if (progress != null) onClick else null,
    )
}
