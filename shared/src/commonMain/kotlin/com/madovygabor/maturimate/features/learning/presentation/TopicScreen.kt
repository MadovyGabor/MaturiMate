package com.madovygabor.maturimate.features.learning.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import com.madovygabor.maturimate.core.presentation.theme.extendedColors
import com.madovygabor.maturimate.core.presentation.theme.focusRing
import com.madovygabor.maturimate.core.presentation.theme.layout
import com.madovygabor.maturimate.core.presentation.theme.motion
import com.madovygabor.maturimate.core.presentation.theme.spacing
import com.madovygabor.maturimate.core.presentation.uiComponents.AppButton
import com.madovygabor.maturimate.core.presentation.uiComponents.AppButtonVariant
import com.madovygabor.maturimate.core.presentation.uiComponents.AppDelayedSpinner
import com.madovygabor.maturimate.core.presentation.uiComponents.AppLoadError
import com.madovygabor.maturimate.core.presentation.uiComponents.AppPathStep
import kotlinx.coroutines.launch
import com.madovygabor.maturimate.core.presentation.uiComponents.AppProgressBar
import com.madovygabor.maturimate.core.presentation.uiComponents.AppProgressCard
import com.madovygabor.maturimate.core.presentation.uiComponents.CardProgress
import com.madovygabor.maturimate.core.presentation.uiComponents.PathStepState
import com.madovygabor.maturimate.core.presentation.uiComponents.PathStepStyle
import com.madovygabor.maturimate.core.presentation.uiComponents.PlatformVerticalScrollbar
import com.madovygabor.maturimate.core.presentation.uiComponents.RingProgress
import com.madovygabor.maturimate.features.learning.domain.TopicSearchHit
import com.madovygabor.maturimate.features.userProfile.presentation.label
import com.madovygabor.maturimate.features.learning.domain.model.LearningUnit
import com.madovygabor.maturimate.features.learning.domain.model.PathStep
import com.madovygabor.maturimate.features.learning.domain.model.StepKind
import com.madovygabor.maturimate.features.learning.domain.model.StepState
import com.madovygabor.maturimate.features.learning.domain.model.TopicLevel
import com.madovygabor.maturimate.features.learning.domain.model.TopicSummary
import com.madovygabor.maturimate.features.userProfile.domain.CatalogSubject
import maturimate.shared.generated.resources.path_sign_up_step_text
import maturimate.shared.generated.resources.path_sign_up_step_title
import maturimate.shared.generated.resources.Res
import maturimate.shared.generated.resources.common_back
import maturimate.shared.generated.resources.learning_jump_to_current
import maturimate.shared.generated.resources.learning_part_meta
import maturimate.shared.generated.resources.learning_parts_hint
import maturimate.shared.generated.resources.learning_parts_title
import maturimate.shared.generated.resources.learning_path_empty
import maturimate.shared.generated.resources.learning_ring_description
import maturimate.shared.generated.resources.learning_search_open
import maturimate.shared.generated.resources.learning_steps_fraction
import maturimate.shared.generated.resources.learning_topic_meta
import maturimate.shared.generated.resources.learning_topics_empty
import maturimate.shared.generated.resources.learning_step_done
import maturimate.shared.generated.resources.learning_step_lesson_meta
import maturimate.shared.generated.resources.learning_step_next
import maturimate.shared.generated.resources.learning_step_tasks_meta
import maturimate.shared.generated.resources.learning_steps_done
import maturimate.shared.generated.resources.learning_topics_hint
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/**
 * The parts of a subject, the topics below a topic, or the path of a topic. [subject] is the subject
 * the user opened; its name is the title of the top level and the label above a part.
 */
@Composable
fun TopicScreen(
    target: TopicTarget,
    subject: CatalogSubject?,
    onBack: () -> Unit,
    onTopicClick: (TopicSummary) -> Unit,
    onLessonClick: (Long) -> Unit,
    onTestClick: (Long) -> Unit,
    /** The sign-up step of a guest opens the account screen. */
    onSignUp: () -> Unit = {},
    onSearchHitClick: (TopicSearchHit) -> Unit = {},
    viewModel: TopicViewModel = koinViewModel(key = target.toString()) { parametersOf(target) },
) {
    // read again whenever the screen comes back, so progress made deeper in shows here
    LaunchedEffect(Unit) { viewModel.refresh() }
    val state by viewModel.state.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val searchHits by viewModel.searchHits.collectAsState()
    TopicContent(
        state = state,
        subjectName = subject?.let { stringResource(it.label) },
        onBack = {
            viewModel.dismissNotice()
            onBack()
        },
        onTopicClick = {
            viewModel.dismissNotice()
            onTopicClick(it)
        },
        onStepClick = { step ->
            when {
                step.state == StepState.TODO -> viewModel.onLockedStepClicked()
                step.state == StepState.SIGN_UP -> { viewModel.dismissNotice(); onSignUp() }
                step.kind == StepKind.LESSON -> { viewModel.dismissNotice(); onLessonClick(step.unit.id) }
                else -> { viewModel.dismissNotice(); onTestClick(step.unit.id) }
            }
        },
        onRetry = viewModel::refresh,
        isSubjectParts = target is TopicTarget.SubjectParts,
        searchQuery = searchQuery,
        searchHits = searchHits,
        onSearchQueryChange = viewModel::onSearchQueryChange,
        onSearchHitClick = {
            viewModel.dismissNotice()
            onSearchHitClick(it)
        },
    )
}

@Composable
fun TopicContent(
    state: TopicUiState,
    subjectName: String?,
    onBack: () -> Unit,
    onTopicClick: (TopicSummary) -> Unit,
    onStepClick: (PathStep) -> Unit,
    onRetry: () -> Unit,
    isSubjectParts: Boolean = false,
    searchQuery: String = "",
    searchHits: List<TopicSearchHit> = emptyList(),
    onSearchQueryChange: (String) -> Unit = {},
    onSearchHitClick: (TopicSearchHit) -> Unit = {},
) {
    val spacing = MaterialTheme.spacing
    val layout = MaterialTheme.layout
    when (state) {
        TopicUiState.Loading -> BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            Column(Modifier.widthIn(max = layout.contentMaxWidth).fillMaxWidth().padding(spacing.space4)) {
                BackRow(label = subjectName, onBack = onBack)
                AppDelayedSpinner(Modifier.fillMaxWidth().padding(vertical = spacing.space6))
            }
        }
        TopicUiState.Failed -> BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            Column(Modifier.widthIn(max = layout.contentMaxWidth).fillMaxWidth().padding(spacing.space4)) {
                BackRow(label = subjectName, onBack = onBack)
                AppLoadError(onRetry)
            }
        }
        is TopicUiState.Ready -> when (val level = state.level) {
            is TopicLevel.Branch -> BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                val columns = if (maxWidth >= layout.breakpointMedium) 2 else 1
                val branchListState = rememberLazyListState()
                val showSearch = level.title != null && level.topics.isNotEmpty()
                var searchOpen by rememberSaveable(level.title) { mutableStateOf(false) }
                LazyColumn(
                    state = branchListState,
                    modifier = Modifier.widthIn(max = layout.contentMaxWidth * 2).fillMaxWidth(),
                    contentPadding = PaddingValues(
                        start = spacing.space4,
                        top = spacing.space4,
                        end = spacing.space4,
                        bottom = if (showSearch) layout.touchTarget + spacing.space8 else spacing.space4,
                    ),
                    verticalArrangement = Arrangement.spacedBy(spacing.space3),
                ) {
                    item(key = "header") {
                        Column(verticalArrangement = Arrangement.spacedBy(spacing.space1)) {
                            BackRow(label = level.parentTitle ?: subjectName, onBack = onBack)
                            Text(level.title ?: stringResource(Res.string.learning_parts_title), style = MaterialTheme.typography.headlineMedium)
                            Text(
                                stringResource(if (isSubjectParts) Res.string.learning_parts_hint else Res.string.learning_topics_hint),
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
                    } else {
                        val hasSections = level.topics.any { it.topic.section != null }
                        if (!hasSections) {
                            branchTopicItems(
                                topics = level.topics,
                                columns = columns,
                                compact = columns == 1 && level.title != null,
                                useRing = level.title != null,
                                itemSpacing = spacing.space3,
                                onTopicClick = onTopicClick,
                            )
                        } else {
                            val grouped = linkedMapOf<String?, MutableList<TopicSummary>>()
                            level.topics.forEach { grouped.getOrPut(it.topic.section) { mutableListOf() }.add(it) }
                            grouped.forEach { (section, sectionTopics) ->
                                if (section != null) {
                                    item(key = "section_$section") {
                                        TopicSectionHeader(section)
                                    }
                                }
                                branchTopicItems(
                                    topics = sectionTopics,
                                    columns = columns,
                                    compact = columns == 1 && level.title != null,
                                    useRing = level.title != null,
                                    itemSpacing = spacing.space3,
                                    onTopicClick = onTopicClick,
                                )
                            }
                        }
                    }
                }
                PlatformVerticalScrollbar(branchListState, Modifier.align(Alignment.CenterEnd).fillMaxHeight())
                if (showSearch) {
                    FloatingActionButton(
                        onClick = { searchOpen = true },
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(spacing.space4)
                            .focusRing(MaterialTheme.shapes.large),
                        shape = MaterialTheme.shapes.large,
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ) {
                        Icon(Icons.Rounded.Search, contentDescription = stringResource(Res.string.learning_search_open))
                    }
                }
                if (showSearch && searchOpen) {
                    TopicSearchDialog(
                        query = searchQuery,
                        hits = searchHits,
                        onQueryChange = onSearchQueryChange,
                        onHitClick = { hit ->
                            searchOpen = false
                            onSearchQueryChange("")
                            onSearchHitClick(hit)
                        },
                        onDismiss = {
                            searchOpen = false
                            onSearchQueryChange("")
                        },
                    )
                }
            }
            is TopicLevel.Path -> BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                val wide = maxWidth >= layout.breakpointExpanded
                val listState = rememberLazyListState()
                val scope = rememberCoroutineScope()
                val motion = MaterialTheme.motion
                val currentIndex = level.steps.indexOfFirst { it.state == StepState.CURRENT || it.state == StepState.SIGN_UP }
                val scrollTarget = if (wide) currentIndex else currentIndex + 1
                var scrolledOnce by rememberSaveable(level.title) { mutableStateOf(false) }
                LaunchedEffect(currentIndex, wide) {
                    if (currentIndex > 0 && !scrolledOnce) {
                        scrolledOnce = true
                        if (motion.reduced) listState.scrollToItem(scrollTarget)
                        else listState.animateScrollToItem(scrollTarget)
                    }
                }
                val showJump by remember(currentIndex, wide) {
                    derivedStateOf {
                        currentIndex >= 0 &&
                            listState.layoutInfo.visibleItemsInfo.isNotEmpty() &&
                            listState.layoutInfo.visibleItemsInfo.none { it.index == scrollTarget }
                    }
                }
                val doneCount = level.steps.count { it.state == StepState.DONE }
                val jumpToCurrent: () -> Unit = {
                    scope.launch {
                        if (motion.reduced) listState.scrollToItem(scrollTarget)
                        else listState.animateScrollToItem(scrollTarget)
                    }
                }
                if (wide) {
                    Row(Modifier.fillMaxSize()) {
                        Column(
                            modifier = Modifier
                                .width(layout.sidePanelWidth)
                                .fillMaxHeight()
                                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                                .padding(spacing.space4),
                            verticalArrangement = Arrangement.spacedBy(spacing.space3),
                        ) {
                            BackRow(label = level.parentTitle ?: subjectName, onBack = onBack)
                            Text(level.title, style = MaterialTheme.typography.headlineMedium)
                            AppProgressBar(
                                fraction = if (level.steps.isEmpty()) 0f else doneCount.toFloat() / level.steps.size,
                                color = MaterialTheme.extendedColors.brandGold,
                            )
                            Text(
                                stringResource(Res.string.learning_steps_done, doneCount, level.steps.size),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            if (showJump) {
                                AppButton(
                                    text = stringResource(Res.string.learning_jump_to_current),
                                    onClick = jumpToCurrent,
                                    variant = AppButtonVariant.TONAL,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                        Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.TopCenter) {
                            LazyColumn(
                                state = listState,
                                modifier = Modifier.widthIn(max = layout.contentMaxWidth).fillMaxWidth(),
                                contentPadding = PaddingValues(spacing.space4),
                            ) {
                                if (level.steps.isEmpty()) {
                                    item {
                                        Text(
                                            stringResource(Res.string.learning_path_empty),
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                } else {
                                    itemsIndexed(level.steps, key = { _, step -> step.unit.id }) { index, step ->
                                        Column(Modifier.fillMaxWidth()) {
                                            Step(step, isFirst = index == 0, isLast = index == level.steps.lastIndex, onClick = { onStepClick(step) })
                                            if (step.kind == StepKind.TOPIC_TEST && index < level.steps.lastIndex) {
                                                PathBlockDivider(done = step.state == StepState.DONE)
                                            }
                                        }
                                    }
                                }
                            }
                            PlatformVerticalScrollbar(listState, Modifier.align(Alignment.CenterEnd).fillMaxHeight())
                        }
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.widthIn(max = layout.contentMaxWidth),
                        contentPadding = PaddingValues(spacing.space4),
                    ) {
                        item {
                            Column(
                                modifier = Modifier.padding(bottom = spacing.space4),
                                verticalArrangement = Arrangement.spacedBy(spacing.space1),
                            ) {
                                BackRow(label = level.parentTitle ?: subjectName, onBack = onBack)
                                Text(level.title, style = MaterialTheme.typography.headlineMedium)
                                Text(
                                    stringResource(Res.string.learning_steps_done, doneCount, level.steps.size),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        if (level.steps.isEmpty()) {
                            item {
                                Text(
                                    stringResource(Res.string.learning_path_empty),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        } else {
                            itemsIndexed(level.steps, key = { _, step -> step.unit.id }) { index, step ->
                                Column(Modifier.fillMaxWidth()) {
                                    Step(step, isFirst = index == 0, isLast = index == level.steps.lastIndex, onClick = { onStepClick(step) })
                                    if (step.kind == StepKind.TOPIC_TEST && index < level.steps.lastIndex) {
                                        PathBlockDivider(done = step.state == StepState.DONE)
                                    }
                                }
                            }
                        }
                    }
                    if (showJump) {
                        AppButton(
                            text = stringResource(Res.string.learning_jump_to_current),
                            onClick = jumpToCurrent,
                            variant = AppButtonVariant.TONAL,
                            modifier = Modifier.align(Alignment.BottomCenter).padding(spacing.space4),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun Step(step: PathStep, isFirst: Boolean, isLast: Boolean, onClick: () -> Unit) {
    val unit = step.unit
    val meta = when {
        // the step stays the one that comes, the card says what to do first
        step.state == StepState.SIGN_UP -> stringResource(Res.string.path_sign_up_step_text)
        else -> when (unit) {
            is LearningUnit.Summary -> stringResource(Res.string.learning_step_lesson_meta, unit.estimatedMinutes)
            is LearningUnit.Practice -> stringResource(Res.string.learning_step_tasks_meta, unit.roundSize)
        }
    }
    AppPathStep(
        style = when (step.kind) {
            StepKind.LESSON -> PathStepStyle.LESSON
            StepKind.MINI_TEST -> PathStepStyle.MINI
            StepKind.TOPIC_TEST -> PathStepStyle.TEST
            StepKind.FINAL_TEST -> PathStepStyle.FINAL
        },
        state = when (step.state) {
            StepState.DONE -> PathStepState.DONE
            StepState.CURRENT, StepState.SIGN_UP -> PathStepState.CURRENT
            StepState.TODO -> PathStepState.TODO
        },
        title = unit.title,
        meta = meta,
        stateLabel = when (step.state) {
            StepState.DONE -> stringResource(Res.string.learning_step_done)
            StepState.CURRENT -> stringResource(Res.string.learning_step_next)
            StepState.SIGN_UP -> stringResource(Res.string.path_sign_up_step_title)
            StepState.TODO -> null
        },
        isFirst = isFirst,
        isLast = isLast,
        onClick = onClick,
    )
}

/** Inline section header breaking up long flat topic lists (W2). */
@Composable
private fun TopicSectionHeader(title: String) {
    val spacing = MaterialTheme.spacing
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = spacing.space3, bottom = spacing.space1),
        verticalArrangement = Arrangement.spacedBy(spacing.space2),
    ) {
        Text(
            title.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = colors.onSurfaceVariant,
        )
        HorizontalDivider(color = colors.outlineVariant)
    }
}

/** Visual divider between blocks of a long learning path, keeping the vertical path line continuous. */
@Composable
private fun PathBlockDivider(done: Boolean) {
    val colors = MaterialTheme.colorScheme
    val layout = MaterialTheme.layout
    val spacing = MaterialTheme.spacing
    val lineColor = if (done) MaterialTheme.extendedColors.brandGold else colors.surfaceContainerHighest
    Row(
        modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier.width(layout.pathNode + spacing.space2).fillMaxHeight(),
            contentAlignment = Alignment.Center,
        ) {
            Box(Modifier.fillMaxHeight().width(layout.pathLine).background(lineColor))
        }
        HorizontalDivider(
            modifier = Modifier.weight(1f).padding(start = spacing.space3, top = spacing.space3, bottom = spacing.space3),
            color = colors.outlineVariant,
        )
    }
}

private fun LazyListScope.branchTopicItems(
    topics: List<TopicSummary>,
    columns: Int,
    compact: Boolean,
    useRing: Boolean,
    itemSpacing: Dp,
    onTopicClick: (TopicSummary) -> Unit,
) {
    if (columns == 1) {
        items(topics, key = { it.topic.id }) { summary ->
            TopicRow(summary, compact = compact, useRing = useRing, onClick = { onTopicClick(summary) })
        }
    } else {
        val rows = topics.chunked(2)
        items(rows, key = { it.first().topic.id }) { pair ->
            Row(
                modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(itemSpacing),
            ) {
                pair.forEach { summary ->
                    TopicRow(
                        summary = summary,
                        compact = false,
                        useRing = useRing,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        onClick = { onTopicClick(summary) },
                    )
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

/** A part or a topic of a list: its name, what it is about, what is in it and how far the student has got. */
@Composable
private fun TopicRow(
    summary: TopicSummary,
    compact: Boolean,
    useRing: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val fractionLabel = stringResource(Res.string.learning_steps_fraction, summary.steps.done, summary.steps.total)
    AppProgressCard(
        title = summary.topic.title,
        modifier = modifier,
        // the topics inside a part omit the description on phones to stay crisp and scannable
        subtitle = if (compact) null else summary.topic.description,
        meta = when {
            summary.childTopics > 0 -> stringResource(Res.string.learning_part_meta, summary.childTopics, summary.steps.total)
            else -> stringResource(Res.string.learning_topic_meta, summary.lessons, summary.tests)
        },
        progress = if (useRing) null else CardProgress(summary.steps.fraction, fractionLabel),
        ring = if (useRing) {
            RingProgress(
                done = summary.steps.done,
                total = summary.steps.total,
                description = stringResource(Res.string.learning_ring_description, summary.steps.done, summary.steps.total),
            )
        } else {
            null
        },
        onClick = onClick,
        compact = compact,
    )
}

@Composable
private fun BackRow(label: String?, onBack: () -> Unit) {
    val layout = MaterialTheme.layout
    val spacing = MaterialTheme.spacing
    Row(
        modifier = Modifier
            .heightIn(min = layout.touchTarget)
            .focusRing(MaterialTheme.shapes.small)
            .clip(MaterialTheme.shapes.small)
            .clickable(role = Role.Button, onClick = onBack)
            .padding(horizontal = spacing.space2),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing.space2),
    ) {
        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(Res.string.common_back))
        if (label != null) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
