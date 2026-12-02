package com.madovygabor.maturimate.features.learning.presentation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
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
import com.madovygabor.maturimate.core.presentation.uiComponents.AppProgressCard
import com.madovygabor.maturimate.core.presentation.uiComponents.CardProgress
import com.madovygabor.maturimate.core.presentation.uiComponents.PathStepState
import com.madovygabor.maturimate.core.presentation.uiComponents.PathStepStyle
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
    viewModel: TopicViewModel = koinViewModel(key = target.toString()) { parametersOf(target) },
) {
    // read again whenever the screen comes back, so progress made deeper in shows here
    LaunchedEffect(Unit) { viewModel.refresh() }
    val state by viewModel.state.collectAsState()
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
                LazyVerticalGrid(
                    columns = GridCells.Fixed(columns),
                    modifier = Modifier.widthIn(max = layout.contentMaxWidth * 2),
                    contentPadding = PaddingValues(spacing.space4),
                    verticalArrangement = Arrangement.spacedBy(spacing.space3),
                    horizontalArrangement = Arrangement.spacedBy(spacing.space3),
                ) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Column(verticalArrangement = Arrangement.spacedBy(spacing.space2)) {
                            BackRow(label = level.parentTitle ?: subjectName, onBack = onBack)
                            Text(level.title ?: stringResource(Res.string.learning_parts_title), style = MaterialTheme.typography.headlineMedium)
                            Text(
                                stringResource(if (isSubjectParts) Res.string.learning_parts_hint else Res.string.learning_topics_hint),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    if (level.topics.isEmpty()) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            Text(
                                stringResource(Res.string.learning_topics_empty),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    } else {
                        items(level.topics, key = { it.topic.id }) { summary ->
                            TopicRow(summary, compact = columns == 1 && level.title != null, onClick = { onTopicClick(summary) })
                        }
                    }
                }
            }
            is TopicLevel.Path -> BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                val listState = rememberLazyListState()
                val scope = rememberCoroutineScope()
                val motion = MaterialTheme.motion
                val currentIndex = level.steps.indexOfFirst { it.state == StepState.CURRENT || it.state == StepState.SIGN_UP }
                var scrolledOnce by rememberSaveable(level.title) { mutableStateOf(false) }
                LaunchedEffect(currentIndex) {
                    if (currentIndex > 0 && !scrolledOnce) {
                        scrolledOnce = true
                        if (motion.reduced) listState.scrollToItem(currentIndex + 1)
                        else listState.animateScrollToItem(currentIndex + 1)
                    }
                }
                val showJump by remember(currentIndex) {
                    derivedStateOf {
                        currentIndex >= 0 &&
                            listState.layoutInfo.visibleItemsInfo.isNotEmpty() &&
                            listState.layoutInfo.visibleItemsInfo.none { it.index == currentIndex + 1 }
                    }
                }
                LazyColumn(
                    state = listState,
                    modifier = Modifier.widthIn(max = layout.contentMaxWidth),
                    contentPadding = PaddingValues(spacing.space4),
                ) {
                    item {
                        Column(
                            modifier = Modifier.padding(bottom = spacing.space4),
                            verticalArrangement = Arrangement.spacedBy(spacing.space2),
                        ) {
                            BackRow(label = level.parentTitle ?: subjectName, onBack = onBack)
                            Text(level.title, style = MaterialTheme.typography.headlineMedium)
                            Text(
                                stringResource(Res.string.learning_steps_done, level.steps.count { it.state == StepState.DONE }, level.steps.size),
                                style = MaterialTheme.typography.bodyMedium,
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
                            Step(step, isFirst = index == 0, isLast = index == level.steps.lastIndex, onClick = { onStepClick(step) })
                        }
                    }
                }
                if (showJump) {
                    AppButton(
                        text = stringResource(Res.string.learning_jump_to_current),
                        onClick = {
                            scope.launch {
                                if (motion.reduced) listState.scrollToItem(currentIndex + 1)
                                else listState.animateScrollToItem(currentIndex + 1)
                            }
                        },
                        variant = AppButtonVariant.TONAL,
                        modifier = Modifier.align(Alignment.BottomCenter).padding(spacing.space4),
                    )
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
            StepKind.TOPIC_TEST, StepKind.FINAL_TEST -> PathStepStyle.TEST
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

/** A part or a topic of a list: its name, what it is about, what is in it and how far the student has got. */
@Composable
private fun TopicRow(summary: TopicSummary, compact: Boolean, onClick: () -> Unit) {
    AppProgressCard(
        title = summary.topic.title,
        // the topics inside a part are a plain list: the name and how far the student has got
        subtitle = if (compact) null else summary.topic.description,
        meta = when {
            compact -> null
            summary.childTopics > 0 -> stringResource(Res.string.learning_part_meta, summary.childTopics, summary.steps.total)
            else -> stringResource(Res.string.learning_topic_meta, summary.lessons, summary.tests)
        },
        progress = CardProgress(summary.steps.fraction, stringResource(Res.string.learning_steps_fraction, summary.steps.done, summary.steps.total)),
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
