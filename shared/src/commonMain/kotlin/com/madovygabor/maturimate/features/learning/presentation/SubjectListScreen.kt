package com.madovygabor.maturimate.features.learning.presentation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import com.madovygabor.maturimate.core.presentation.theme.AppTheme
import com.madovygabor.maturimate.core.presentation.theme.entrance
import com.madovygabor.maturimate.core.presentation.theme.layout
import com.madovygabor.maturimate.core.presentation.theme.motion
import com.madovygabor.maturimate.core.presentation.theme.spacing
import com.madovygabor.maturimate.core.presentation.uiComponents.AppDelayedSpinner
import com.madovygabor.maturimate.core.presentation.uiComponents.AppLoadError
import com.madovygabor.maturimate.core.presentation.uiComponents.AppProgressCard
import com.madovygabor.maturimate.core.presentation.uiComponents.CardProgress
import com.madovygabor.maturimate.core.presentation.uiComponents.PlatformVerticalScrollbar
import com.madovygabor.maturimate.features.learning.domain.model.StepCount
import com.madovygabor.maturimate.features.learning.domain.model.SubjectProgress
import com.madovygabor.maturimate.features.userProfile.domain.CatalogSubject
import com.madovygabor.maturimate.features.userProfile.presentation.label
import maturimate.shared.generated.resources.Res
import maturimate.shared.generated.resources.learning_ring_description
import maturimate.shared.generated.resources.learning_subject_parts
import maturimate.shared.generated.resources.learning_subject_steps
import maturimate.shared.generated.resources.learning_subjects_empty
import maturimate.shared.generated.resources.learning_subjects_intro
import maturimate.shared.generated.resources.learning_subjects_title
import maturimate.shared.generated.resources.subjects_coming_soon
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/**
 * The subjects tab: the user's subjects with their progress. With [sidebar] it is the left pane of the wide
 * subjects tab: compact cards, the open subject ([selectedSubjectId]) marked.
 */
@Composable
fun SubjectListScreen(
    onSubjectClick: (CatalogSubject) -> Unit,
    sidebar: Boolean = false,
    selectedSubjectId: Long? = null,
    onCardsLoaded: (List<SubjectCard>) -> Unit = {},
    previousFractions: Map<Long, Float> = emptyMap(),
    onFractionsShown: (Map<Long, Float>) -> Unit = {},
    viewModel: SubjectListViewModel = koinViewModel(),
) {
    // read again whenever the screen comes back, so progress made deeper in shows here
    LaunchedEffect(Unit) { viewModel.refresh() }
    val state by viewModel.state.collectAsState()
    SubjectListContent(
        state = state,
        onSubjectClick = onSubjectClick,
        onRetry = viewModel::refresh,
        sidebar = sidebar,
        selectedSubjectId = selectedSubjectId,
        onCardsLoaded = onCardsLoaded,
        previousFractions = previousFractions,
        onFractionsShown = onFractionsShown,
    )
}

@Composable
fun SubjectListContent(
    state: SubjectListUiState,
    onSubjectClick: (CatalogSubject) -> Unit,
    onRetry: () -> Unit,
    sidebar: Boolean = false,
    selectedSubjectId: Long? = null,
    onCardsLoaded: (List<SubjectCard>) -> Unit = {},
    previousFractions: Map<Long, Float> = emptyMap(),
    onFractionsShown: (Map<Long, Float>) -> Unit = {},
) {
    if (state is SubjectListUiState.Ready) {
        LaunchedEffect(state.cards) {
            onCardsLoaded(state.cards)
            onFractionsShown(
                state.cards.mapNotNull { card ->
                    card.progress?.let { card.subject.id to it.steps.fraction }
                }.toMap()
            )
        }
    }

    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        SubjectList(
            state = state,
            wide = !sidebar && maxWidth >= MaterialTheme.layout.breakpointMedium,
            sidebar = sidebar,
            selectedSubjectId = selectedSubjectId,
            onSubjectClick = onSubjectClick,
            onRetry = onRetry,
            previousFractions = previousFractions,
        )
    }
}

@Composable
private fun SubjectList(
    state: SubjectListUiState,
    wide: Boolean,
    sidebar: Boolean,
    selectedSubjectId: Long?,
    onSubjectClick: (CatalogSubject) -> Unit,
    onRetry: () -> Unit,
    previousFractions: Map<Long, Float>,
) {
    val spacing = MaterialTheme.spacing
    val layout = MaterialTheme.layout
    val motion = MaterialTheme.motion
    val listState = rememberLazyListState()
    val fadeIn = motion.spec<Float>(motion.durationMedium)
    val fadeOut = motion.spec<Float>(motion.durationShort)
    val placeSpec = motion.spec<androidx.compose.ui.unit.IntOffset>(motion.durationMedium)
    val background = if (sidebar) Modifier.background(MaterialTheme.colorScheme.surfaceContainerLow) else Modifier

    Box(Modifier.fillMaxSize().then(background), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            state = listState,
            modifier = if (sidebar) Modifier.fillMaxSize() else Modifier.widthIn(max = layout.contentMaxWidth * 2).fillMaxWidth(),
            contentPadding = PaddingValues(spacing.space4),
            verticalArrangement = Arrangement.spacedBy(spacing.space3),
        ) {
            item(key = "header") {
                SubjectsHeader(Modifier.fillMaxWidth().padding(bottom = if (wide) spacing.space3 else spacing.space1))
            }
            when (state) {
                SubjectListUiState.Loading -> item(key = "loading") {
                    AppDelayedSpinner(
                        Modifier
                            .fillMaxWidth()
                            .padding(vertical = spacing.space6)
                            .animateItem(fadeInSpec = fadeIn, placementSpec = placeSpec, fadeOutSpec = fadeOut)
                    )
                }
                SubjectListUiState.Failed -> item(key = "failed") {
                    Box(
                        Modifier.fillMaxWidth().animateItem(fadeInSpec = fadeIn, placementSpec = placeSpec, fadeOutSpec = fadeOut),
                        contentAlignment = Alignment.TopCenter,
                    ) {
                        AppLoadError(onRetry, modifier = Modifier.widthIn(max = layout.contentMaxWidth))
                    }
                }
                is SubjectListUiState.Ready -> {
                    if (state.cards.isEmpty()) {
                        item(key = "empty") {
                            EmptySubjectsCard(
                                modifier = Modifier
                                    .widthIn(max = layout.contentMaxWidth)
                                    .fillMaxWidth()
                                    .entrance(order = 0)
                                    .animateItem(fadeInSpec = fadeIn, placementSpec = placeSpec, fadeOutSpec = fadeOut),
                            )
                        }
                    } else {
                        val active = state.cards.filter { it.progress != null }
                        val comingSoon = state.cards.filter { it.progress == null }
                        singlePaneSectionCards(
                            cards = active,
                            wide = wide,
                            sidebar = sidebar,
                            selectedSubjectId = selectedSubjectId,
                            previousFractions = previousFractions,
                            onSubjectClick = onSubjectClick,
                        )
                        if (comingSoon.isNotEmpty()) {
                            if (active.isNotEmpty()) {
                                item(key = "coming_soon_header") {
                                    ComingSoonSectionHeader(
                                        modifier = Modifier.animateItem(fadeInSpec = fadeIn, placementSpec = placeSpec, fadeOutSpec = fadeOut),
                                    )
                                }
                            }
                            singlePaneSectionCards(
                                cards = comingSoon,
                                wide = wide,
                                sidebar = sidebar,
                                selectedSubjectId = null,
                                previousFractions = previousFractions,
                                onSubjectClick = onSubjectClick,
                            )
                        }
                    }
                }
            }
        }
        PlatformVerticalScrollbar(listState, Modifier.align(Alignment.CenterEnd).fillMaxHeight())
    }
}

private fun LazyListScope.singlePaneSectionCards(
    cards: List<SubjectCard>,
    wide: Boolean,
    sidebar: Boolean,
    selectedSubjectId: Long?,
    previousFractions: Map<Long, Float>,
    onSubjectClick: (CatalogSubject) -> Unit,
) {
    if (!wide || cards.size <= 1) {
        items(cards, key = { it.subject.id }) { card ->
            val motion = MaterialTheme.motion
            SubjectCardItem(
                card = card,
                previousFraction = previousFractions[card.subject.id],
                onClick = { onSubjectClick(card.subject) },
                compact = sidebar,
                selected = sidebar && card.subject.id == selectedSubjectId,
                modifier = Modifier
                    .then(if (sidebar) Modifier.fillMaxWidth() else Modifier.widthIn(max = MaterialTheme.layout.contentMaxWidth))
                    .animateItem(
                        fadeInSpec = motion.spec(motion.durationMedium),
                        placementSpec = motion.spec(motion.durationMedium),
                        fadeOutSpec = motion.spec(motion.durationShort),
                    ),
            )
        }
    } else {
        val rows = cards.chunked(2)
        items(rows, key = { it.first().subject.id }) { pair ->
            val motion = MaterialTheme.motion
            val spacing = MaterialTheme.spacing
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max)
                    .animateItem(
                        fadeInSpec = motion.spec(motion.durationMedium),
                        placementSpec = motion.spec(motion.durationMedium),
                        fadeOutSpec = motion.spec(motion.durationShort),
                    ),
                horizontalArrangement = Arrangement.spacedBy(spacing.space3),
            ) {
                pair.forEach { card ->
                    SubjectCardItem(
                        card = card,
                        previousFraction = previousFractions[card.subject.id],
                        onClick = { onSubjectClick(card.subject) },
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    )
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun SubjectsHeader(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.space1),
    ) {
        Text(
            stringResource(Res.string.learning_subjects_title),
            modifier = Modifier.semantics { heading() },
            style = MaterialTheme.typography.headlineMedium,
        )
        Text(
            stringResource(Res.string.learning_subjects_intro),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun ComingSoonSectionHeader(modifier: Modifier = Modifier) {
    val spacing = MaterialTheme.spacing
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = modifier.fillMaxWidth().padding(top = spacing.space3, bottom = spacing.space1),
        verticalArrangement = Arrangement.spacedBy(spacing.space2),
    ) {
        Text(
            stringResource(Res.string.subjects_coming_soon).uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = colors.onSurfaceVariant,
        )
        HorizontalDivider(color = colors.outlineVariant)
    }
}

@Composable
private fun EmptySubjectsCard(modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(MaterialTheme.layout.borderThin, colors.outline),
        color = colors.background,
    ) {
        Text(
            stringResource(Res.string.learning_subjects_empty),
            modifier = Modifier.padding(MaterialTheme.spacing.space4),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onSurfaceVariant,
        )
    }
}

/** One subject; without installed content it sits flat with a "Hamarosan" tag and cannot be opened. */
@Composable
private fun SubjectCardItem(
    card: SubjectCard,
    previousFraction: Float?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    selected: Boolean = false,
) {
    val progress = card.progress
    AppProgressCard(
        title = stringResource(card.subject.label),
        modifier = modifier,
        meta = progress?.let { stringResource(Res.string.learning_subject_parts, it.parts) },
        progress = progress?.let {
            CardProgress(
                fraction = it.steps.fraction,
                label = stringResource(Res.string.learning_subject_steps, it.steps.done, it.steps.total),
                initialFraction = previousFraction ?: it.steps.fraction,
                description = stringResource(Res.string.learning_ring_description, it.steps.done, it.steps.total),
            )
        },
        tag = if (progress == null) stringResource(Res.string.subjects_coming_soon) else null,
        onClick = if (progress != null) onClick else null,
        compact = compact,
        selected = selected,
        // in the side pane the subject is the parent of the topics: a larger name, and cards without progress
        // ("Hamarosan") are all one size
        titleStyle = if (compact) MaterialTheme.typography.titleLarge else null,
        minHeight = if (compact && progress == null) MaterialTheme.layout.choiceCardMinHeight + MaterialTheme.spacing.space6 else null,
    )
}

@Composable
private fun SubjectListPreviewContent() {
    val state = SubjectListUiState.Ready(
        cards = listOf(
            SubjectCard(
                subject = CatalogSubject.HUNGARIAN,
                progress = SubjectProgress(
                    subjectId = 1L,
                    code = "HU_MJL",
                    parts = 2,
                    steps = StepCount(done = 5, total = 18),
                ),
            ),
            SubjectCard(subject = CatalogSubject.SLOVAK_HU, progress = null),
            SubjectCard(subject = CatalogSubject.ENGLISH_B2, progress = null),
        ),
    )
    Surface(color = MaterialTheme.colorScheme.background) {
        SubjectListContent(
            state = state,
            onSubjectClick = {},
            onRetry = {},
        )
    }
}

@Composable
@Preview
private fun SubjectListLightPreview() {
    AppTheme(darkTheme = false) { SubjectListPreviewContent() }
}

@Composable
@Preview
private fun SubjectListDarkPreview() {
    AppTheme(darkTheme = true) { SubjectListPreviewContent() }
}
