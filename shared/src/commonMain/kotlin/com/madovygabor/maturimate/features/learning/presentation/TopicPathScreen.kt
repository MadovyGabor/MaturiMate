package com.madovygabor.maturimate.features.learning.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.madovygabor.maturimate.core.presentation.theme.AppTheme
import com.madovygabor.maturimate.core.presentation.theme.extendedColors
import com.madovygabor.maturimate.core.presentation.theme.layout
import com.madovygabor.maturimate.core.presentation.theme.motion
import com.madovygabor.maturimate.core.presentation.theme.spacing
import com.madovygabor.maturimate.core.presentation.uiComponents.AppButton
import com.madovygabor.maturimate.core.presentation.uiComponents.AppButtonVariant
import com.madovygabor.maturimate.core.presentation.uiComponents.AppPathStep
import com.madovygabor.maturimate.core.presentation.uiComponents.AppProgressBar
import com.madovygabor.maturimate.core.presentation.uiComponents.PathStepState
import com.madovygabor.maturimate.core.presentation.uiComponents.PathStepStyle
import com.madovygabor.maturimate.core.presentation.uiComponents.PlatformVerticalScrollbar
import com.madovygabor.maturimate.features.learning.domain.model.LearningUnit
import com.madovygabor.maturimate.features.learning.domain.model.PathStep
import com.madovygabor.maturimate.features.learning.domain.model.PracticeKind
import com.madovygabor.maturimate.features.learning.domain.model.StepKind
import com.madovygabor.maturimate.features.learning.domain.model.StepState
import com.madovygabor.maturimate.features.learning.domain.model.TopicLevel
import kotlinx.coroutines.launch
import maturimate.shared.generated.resources.Res
import maturimate.shared.generated.resources.learning_jump_to_current
import maturimate.shared.generated.resources.learning_path_empty
import maturimate.shared.generated.resources.learning_step_done
import maturimate.shared.generated.resources.learning_step_lesson_meta
import maturimate.shared.generated.resources.learning_step_next
import maturimate.shared.generated.resources.learning_step_tasks_meta
import maturimate.shared.generated.resources.learning_steps_done
import maturimate.shared.generated.resources.path_sign_up_step_text
import maturimate.shared.generated.resources.path_sign_up_step_title
import org.jetbrains.compose.resources.stringResource

/**
 * Leaf topic learning path ([TopicLevel.Path]): a short text header and the steps in one column. On wide screens
 * the subjects tab puts it in the right pane of its two-pane scene.
 */
@Composable
internal fun TopicPathScreen(
    level: TopicLevel.Path,
    subjectName: String?,
    onBack: () -> Unit,
    onStepClick: (PathStep) -> Unit,
) {
    val spacing = MaterialTheme.spacing
    val layout = MaterialTheme.layout
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        val listState = rememberLazyListState()
        val scope = rememberCoroutineScope()
        val motion = MaterialTheme.motion
        val currentIndex = level.steps.indexOfFirst { it.state == StepState.CURRENT || it.state == StepState.SIGN_UP }
        // item 0 is the header
        val scrollTarget = currentIndex + 1
        var scrolledOnce by rememberSaveable(level.title) { mutableStateOf(false) }
        LaunchedEffect(currentIndex) {
            if (currentIndex > 0 && !scrolledOnce) {
                scrolledOnce = true
                if (motion.reduced) listState.scrollToItem(scrollTarget)
                else listState.animateScrollToItem(scrollTarget)
            }
        }
        val showJump by remember(currentIndex) {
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
        LazyColumn(
            state = listState,
            modifier = Modifier.widthIn(max = layout.contentMaxWidth).fillMaxWidth(),
            contentPadding = PaddingValues(spacing.space4),
        ) {
            item {
                Column(
                    modifier = Modifier.padding(bottom = spacing.space4),
                    verticalArrangement = Arrangement.spacedBy(spacing.space1),
                ) {
                    TopicBackRow(label = level.parentTitle ?: subjectName, onBack = onBack)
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
        PlatformVerticalScrollbar(listState, Modifier.align(Alignment.CenterEnd).fillMaxHeight())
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

@Composable
private fun TopicPathPreviewContent() {
    val level = TopicLevel.Path(
        title = "Petőfi Sándor",
        parentTitle = "Irodalom",
        steps = listOf(
            PathStep(
                unit = LearningUnit.Summary(1L, 1L, "Életrajz és pályakezdés", emptyList(), 5, 10, 1),
                kind = StepKind.LESSON,
                state = StepState.DONE,
            ),
            PathStep(
                unit = LearningUnit.Practice(2L, 1L, "Villámteszt", 3, PracticeKind.MINI, 5, 10, 2),
                kind = StepKind.MINI_TEST,
                state = StepState.DONE,
            ),
            PathStep(
                unit = LearningUnit.Practice(3L, 1L, "Blokk teszt", 6, PracticeKind.TOPIC, 10, 20, 3),
                kind = StepKind.TOPIC_TEST,
                state = StepState.CURRENT,
            ),
            PathStep(
                unit = LearningUnit.Summary(4L, 1L, "Forradalmi költészet", emptyList(), 6, 10, 4),
                kind = StepKind.LESSON,
                state = StepState.TODO,
            ),
            PathStep(
                unit = LearningUnit.Practice(5L, 1L, "Záró teszt", 10, PracticeKind.TOPIC, 15, 30, 5),
                kind = StepKind.TOPIC_TEST,
                state = StepState.TODO,
            ),
        ),
    )
    Surface(color = MaterialTheme.colorScheme.background) {
        TopicPathScreen(
            level = level,
            subjectName = "Magyar nyelv és irodalom",
            onBack = {},
            onStepClick = {},
        )
    }
}

@Composable
@Preview
private fun TopicPathLightPreview() {
    AppTheme(darkTheme = false) { TopicPathPreviewContent() }
}

@Composable
@Preview
private fun TopicPathDarkPreview() {
    AppTheme(darkTheme = true) { TopicPathPreviewContent() }
}
