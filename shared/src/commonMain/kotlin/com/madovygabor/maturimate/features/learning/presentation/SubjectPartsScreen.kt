package com.madovygabor.maturimate.features.learning.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.madovygabor.maturimate.core.presentation.theme.AppTheme
import com.madovygabor.maturimate.core.presentation.theme.layout
import com.madovygabor.maturimate.core.presentation.theme.spacing
import com.madovygabor.maturimate.core.presentation.uiComponents.AppProgressCard
import com.madovygabor.maturimate.core.presentation.uiComponents.CardProgress
import com.madovygabor.maturimate.core.presentation.uiComponents.PlatformVerticalScrollbar
import com.madovygabor.maturimate.features.learning.domain.model.StepCount
import com.madovygabor.maturimate.features.learning.domain.model.Topic
import com.madovygabor.maturimate.features.learning.domain.model.TopicLevel
import com.madovygabor.maturimate.features.learning.domain.model.TopicSummary
import com.madovygabor.maturimate.features.userProfile.domain.CatalogSubject
import com.madovygabor.maturimate.features.userProfile.presentation.label
import maturimate.shared.generated.resources.Res
import maturimate.shared.generated.resources.learning_part_topics
import maturimate.shared.generated.resources.learning_parts_hint
import maturimate.shared.generated.resources.learning_parts_title
import maturimate.shared.generated.resources.learning_ring_description
import maturimate.shared.generated.resources.learning_subject_steps
import maturimate.shared.generated.resources.learning_topic_meta
import maturimate.shared.generated.resources.learning_topics_empty
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/**
 * The top-level parts of a subject ("Mit szeretnél tanulni?").
 */
@Composable
fun SubjectPartsScreen(
    subjectId: Long,
    subject: CatalogSubject?,
    onBack: () -> Unit,
    onPartClick: (TopicSummary) -> Unit,
    /** False in the wide two-pane tab: the subjects are already on the left, so there is no row back to them. */
    showBackRow: Boolean = true,
    viewModel: TopicViewModel = koinViewModel(key = TopicTarget.SubjectParts(subjectId).toString()) {
        parametersOf(TopicTarget.SubjectParts(subjectId))
    },
) {
    // read again whenever the screen comes back, so progress made deeper in shows here
    LaunchedEffect(Unit) { viewModel.refresh() }
    val state by viewModel.state.collectAsState()
    SubjectPartsContent(
        state = state,
        subjectName = subject?.let { stringResource(it.label) },
        onBack = {
            viewModel.dismissNotice()
            onBack()
        },
        onPartClick = {
            viewModel.dismissNotice()
            onPartClick(it)
        },
        onRetry = viewModel::refresh,
        showBackRow = showBackRow,
    )
}

@Composable
fun SubjectPartsContent(
    state: TopicUiState,
    subjectName: String?,
    onBack: () -> Unit,
    onPartClick: (TopicSummary) -> Unit,
    onRetry: () -> Unit,
    showBackRow: Boolean = true,
) {
    val spacing = MaterialTheme.spacing
    val layout = MaterialTheme.layout
    when (state) {
        TopicUiState.Loading -> TopicLoadingState(subjectName = subjectName, onBack = onBack, showBackRow = showBackRow)
        TopicUiState.Failed -> TopicFailedState(subjectName = subjectName, onBack = onBack, onRetry = onRetry, showBackRow = showBackRow)
        is TopicUiState.Ready -> when (val level = state.level) {
            is TopicLevel.Path -> TopicFailedState(subjectName = subjectName, onBack = onBack, onRetry = onRetry, showBackRow = showBackRow)
            is TopicLevel.Branch -> BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                val columns = if (maxWidth >= layout.breakpointMedium) 2 else 1
                val listState = rememberLazyListState()
                LazyColumn(
                    state = listState,
                    modifier = Modifier.widthIn(max = layout.contentMaxWidth * 2).fillMaxWidth(),
                    contentPadding = PaddingValues(spacing.space4),
                    verticalArrangement = Arrangement.spacedBy(spacing.space3),
                ) {
                    item(key = "header") {
                        Column(verticalArrangement = Arrangement.spacedBy(spacing.space1)) {
                            if (showBackRow) TopicBackRow(label = subjectName, onBack = onBack)
                            Text(stringResource(Res.string.learning_parts_title), style = MaterialTheme.typography.headlineMedium)
                            Text(
                                stringResource(Res.string.learning_parts_hint),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    if (level.topics.isEmpty()) {
                        item(key = "empty") {
                            Text(
                                stringResource(Res.string.learning_topics_empty),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    } else if (columns == 1) {
                        items(level.topics, key = { it.topic.id }) { summary ->
                            SubjectPartCard(summary, onClick = { onPartClick(summary) })
                        }
                    } else {
                        val rows = level.topics.chunked(2)
                        items(rows, key = { it.first().topic.id }) { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                                horizontalArrangement = Arrangement.spacedBy(spacing.space3),
                            ) {
                                pair.forEach { summary ->
                                    SubjectPartCard(
                                        summary = summary,
                                        modifier = Modifier.weight(1f).fillMaxHeight(),
                                        onClick = { onPartClick(summary) },
                                    )
                                }
                                if (pair.size == 1) Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
                PlatformVerticalScrollbar(listState, Modifier.align(Alignment.CenterEnd).fillMaxHeight())
            }
        }
    }
}

@Composable
private fun SubjectPartCard(
    summary: TopicSummary,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    // the unit is said once, in the progress ("1 / 392 lépés"); the line under the description only counts topics
    val fractionLabel = stringResource(Res.string.learning_subject_steps, summary.steps.done, summary.steps.total)
    AppProgressCard(
        title = summary.topic.title,
        modifier = modifier,
        subtitle = summary.topic.description,
        meta = when {
            summary.childTopics > 0 -> stringResource(Res.string.learning_part_topics, summary.childTopics)
            else -> stringResource(Res.string.learning_topic_meta, summary.lessons, summary.tests)
        },
        progress = CardProgress(
            summary.steps.fraction,
            fractionLabel,
            description = stringResource(Res.string.learning_ring_description, summary.steps.done, summary.steps.total),
        ),
        ring = null,
        onClick = onClick,
        compact = false,
        // text and chevron on top, the bar row across the full width below; the height follows the content
        stacked = true,
    )
}

@Composable
private fun SubjectPartsPreviewContent() {
    val state = TopicUiState.Ready(
        level = TopicLevel.Branch(
            title = null,
            parentTitle = null,
            topics = listOf(
                TopicSummary(
                    topic = Topic(1L, 1L, null, "Nyelvtan", "Hangtan, szófajok, mondattan", 1),
                    childTopics = 6,
                    lessons = 12,
                    steps = StepCount(done = 8, total = 24),
                ),
                TopicSummary(
                    topic = Topic(2L, 1L, null, "Irodalom", "Korszakok, szerzők, művek", 2),
                    childTopics = 8,
                    lessons = 16,
                    steps = StepCount(done = 3, total = 32),
                ),
            ),
        ),
    )
    Surface(color = MaterialTheme.colorScheme.background) {
        SubjectPartsContent(
            state = state,
            subjectName = "Magyar nyelv és irodalom",
            onBack = {},
            onPartClick = {},
            onRetry = {},
        )
    }
}

@Composable
@Preview
private fun SubjectPartsLightPreview() {
    AppTheme(darkTheme = false) { SubjectPartsPreviewContent() }
}

@Composable
@Preview
private fun SubjectPartsDarkPreview() {
    AppTheme(darkTheme = true) { SubjectPartsPreviewContent() }
}
