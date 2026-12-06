package com.madovygabor.maturimate.features.learning.presentation

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.lazy.LazyListLayoutInfo
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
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
import com.madovygabor.maturimate.core.presentation.theme.focusRing
import com.madovygabor.maturimate.core.presentation.theme.layout
import com.madovygabor.maturimate.core.presentation.theme.motion
import com.madovygabor.maturimate.core.presentation.theme.spacing
import com.madovygabor.maturimate.core.presentation.uiComponents.AppButton
import com.madovygabor.maturimate.core.presentation.uiComponents.AppPathGroupHeader
import com.madovygabor.maturimate.core.presentation.uiComponents.AppPathStep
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
import maturimate.shared.generated.resources.learning_step_minutes
import maturimate.shared.generated.resources.learning_step_type_block
import maturimate.shared.generated.resources.learning_step_type_final
import maturimate.shared.generated.resources.learning_step_type_lesson
import maturimate.shared.generated.resources.learning_step_type_mini
import maturimate.shared.generated.resources.learning_step_next
import maturimate.shared.generated.resources.learning_step_tasks_meta
import maturimate.shared.generated.resources.path_sign_up_step_text
import maturimate.shared.generated.resources.path_sign_up_step_title
import org.jetbrains.compose.resources.stringResource

private enum class JumpDirection { NONE, UP, DOWN }

/**
 * Leaf topic learning path ([TopicLevel.Path]): a short text header and the steps in one column. On wide screens
 * the subjects tab puts it in the right pane of its two-pane scene. A button jumps to the current step while it is
 * out of sight; the list never scrolls by itself.
 */
@Composable
internal fun TopicPathScreen(
    level: TopicLevel.Path,
    subjectName: String?,
    onBack: () -> Unit,
    onStepClick: (PathStep) -> Unit,
    /** False for a leaf part under the tabs of the wide subject root: the subjects are already on the left. */
    showBackRow: Boolean = true,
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
        val jump by remember(currentIndex) {
            derivedStateOf {
                val info = listState.layoutInfo
                val visible = info.visibleItemsInfo
                if (currentIndex < 0 || visible.isEmpty()) {
                    JumpDirection.NONE
                } else {
                    val item = visible.firstOrNull { it.index == scrollTarget }
                    when {
                        item == null -> if (scrollTarget < visible.first().index) JumpDirection.UP else JumpDirection.DOWN
                        else -> {
                            val middle = item.offset + item.size / 2
                            when {
                                middle < info.viewportStartOffset -> JumpDirection.UP
                                middle > info.viewportEndOffset -> JumpDirection.DOWN
                                else -> JumpDirection.NONE
                            }
                        }
                    }
                }
            }
        }
        val jumpToCurrent: () -> Unit = {
            scope.launch {
                if (motion.reduced) {
                    val info = listState.layoutInfo
                    val viewport = info.viewportEndOffset - info.viewportStartOffset
                    val sizes = info.visibleItemsInfo.filter { it.index > 0 }.map { it.size }
                    val itemSize = info.visibleItemsInfo.firstOrNull { it.index == scrollTarget }?.size
                        ?: if (sizes.isEmpty()) 0 else sizes.sum() / sizes.size
                    // a negative offset leaves room above the item: the current step ends up in the middle of the list
                    val offset = -((viewport - itemSize) / 2).coerceAtLeast(0)
                    listState.scrollToItem(scrollTarget, offset)
                } else {
                    smoothScrollToCentered(listState, scrollTarget)
                }
            }
        }
        // the group of a step is a field of the content; a path with no group at all has plain dividers
        val hasGroups = level.steps.any { it.unit.group != null }
        LazyColumn(
            state = listState,
            modifier = Modifier.widthIn(max = layout.contentMaxWidth).fillMaxWidth(),
            contentPadding = PaddingValues(spacing.space4),
        ) {
            item {
                Column(
                    // with group names the first header brings the rest of the gap (same gap as between two groups)
                    modifier = Modifier.padding(bottom = if (hasGroups) spacing.space2 else spacing.space4),
                    verticalArrangement = Arrangement.spacedBy(spacing.space1),
                ) {
                    if (showBackRow) TopicBackRow(label = level.parentTitle ?: subjectName, onBack = onBack)
                    Text(level.title, style = MaterialTheme.typography.headlineMedium)
                    if (!level.description.isNullOrBlank()) {
                        Text(
                            level.description,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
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
                        val group = step.unit.group
                        val previous = level.steps.getOrNull(index - 1)
                        if (hasGroups) {
                            // the name of the sub-topic on the line between two groups, and above the first one;
                            // a step without a group after grouped ones (the final test) gets the plain line
                            if (index == 0 && group != null) {
                                AppPathGroupHeader(name = group, lineAbove = false, lineDone = step.state != StepState.TODO)
                            } else if (index > 0 && group != previous?.unit?.group) {
                                AppPathGroupHeader(name = group, lineAbove = true, lineDone = previous?.state == StepState.DONE)
                            }
                        } else if (previous?.kind == StepKind.TOPIC_TEST) {
                            AppPathGroupHeader(name = null, lineAbove = true, lineDone = previous.state == StepState.DONE)
                        }
                        Step(step, step.unit.title, isFirst = index == 0 && !(hasGroups && group != null), isLast = index == level.steps.lastIndex, onClick = { onStepClick(step) })
                    }
                }
            }
        }
        PlatformVerticalScrollbar(listState, Modifier.align(Alignment.CenterEnd).fillMaxHeight())
        if (jump != JumpDirection.NONE) {
            val up = jump == JumpDirection.UP
            AppButton(
                text = stringResource(Res.string.learning_jump_to_current),
                onClick = jumpToCurrent,
                leadingIcon = if (up) Icons.Rounded.ArrowUpward else Icons.Rounded.ArrowDownward,
                modifier = Modifier
                    .align(if (up) Alignment.TopCenter else Alignment.BottomCenter)
                    .padding(spacing.space4)
                    .focusRing(CircleShape),
            )
        }
    }
}

private suspend fun smoothScrollToCentered(listState: LazyListState, targetIndex: Int) {
    listState.scroll {
        var prevProgress = 0f
        animate(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing),
        ) { value, _ ->
            val remaining = remainingOffsetToCenter(listState.layoutInfo, targetIndex)
            val denom = 1f - prevProgress
            val fraction = if (denom > 1e-4f) ((value - prevProgress) / denom).coerceIn(0f, 1f) else 1f
            prevProgress = value
            if (remaining != 0f) {
                scrollBy(remaining * fraction)
            }
        }
    }
}

private fun remainingOffsetToCenter(info: LazyListLayoutInfo, targetIndex: Int): Float {
    val visible = info.visibleItemsInfo
    if (visible.isEmpty()) return 0f
    val viewportCenter = (info.viewportStartOffset + info.viewportEndOffset) / 2f
    val targetItem = visible.firstOrNull { it.index == targetIndex }
    if (targetItem != null) {
        val itemCenter = targetItem.offset + targetItem.size / 2f
        return itemCenter - viewportCenter
    }
    val avgSize = visible.map { it.size }.average().toFloat().coerceAtLeast(1f)
    val first = visible.first()
    val last = visible.last()
    return if (targetIndex < first.index) {
        (targetIndex - first.index) * avgSize + (first.offset - viewportCenter)
    } else {
        (targetIndex - last.index) * avgSize + (last.offset + last.size - viewportCenter)
    }
}

@Composable
private fun Step(step: PathStep, title: String, isFirst: Boolean, isLast: Boolean, onClick: () -> Unit) {
    val unit = step.unit
    val meta = when {
        // the step stays the one that comes, the card says what to do first
        step.state == StepState.SIGN_UP -> stringResource(Res.string.path_sign_up_step_text)
        else -> when (unit) {
            is LearningUnit.Summary -> stringResource(Res.string.learning_step_minutes, unit.estimatedMinutes)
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
        title = title,
        typeLabel = stringResource(
            when (step.kind) {
                StepKind.LESSON -> Res.string.learning_step_type_lesson
                StepKind.MINI_TEST -> Res.string.learning_step_type_mini
                StepKind.TOPIC_TEST -> Res.string.learning_step_type_block
                StepKind.FINAL_TEST -> Res.string.learning_step_type_final
            }
        ),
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

@Composable
private fun TopicPathPreviewContent() {
    val level = TopicLevel.Path(
        title = "Petőfi Sándor",
        parentTitle = "Irodalom",
        steps = listOf(
            PathStep(
                unit = LearningUnit.Summary(1L, 1L, "Életrajz és pályakezdés", emptyList(), 5, 10, 1, group = "Élet"),
                kind = StepKind.LESSON,
                state = StepState.DONE,
            ),
            PathStep(
                unit = LearningUnit.Practice(2L, 1L, "Gyermekkor és iskolák", 3, PracticeKind.MINI, 5, 10, 2, group = "Élet"),
                kind = StepKind.MINI_TEST,
                state = StepState.DONE,
            ),
            PathStep(
                unit = LearningUnit.Practice(3L, 1L, "Élet", 6, PracticeKind.TOPIC, 10, 20, 3, group = "Élet"),
                kind = StepKind.TOPIC_TEST,
                state = StepState.CURRENT,
            ),
            PathStep(
                unit = LearningUnit.Summary(4L, 1L, "Forradalmi költészet", emptyList(), 6, 10, 4, group = "Költészet"),
                kind = StepKind.LESSON,
                state = StepState.TODO,
            ),
            PathStep(
                unit = LearningUnit.Practice(5L, 1L, "Petőfi Sándor", 10, PracticeKind.FINAL, 15, 30, 5),
                kind = StepKind.FINAL_TEST,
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
