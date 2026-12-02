package com.madovygabor.maturimate.features.learning.presentation.test

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import com.madovygabor.maturimate.core.presentation.theme.extendedColors
import com.madovygabor.maturimate.core.presentation.theme.layout
import com.madovygabor.maturimate.core.presentation.theme.spacing
import com.madovygabor.maturimate.core.presentation.uiComponents.AppButton
import com.madovygabor.maturimate.core.presentation.uiComponents.AppButtonVariant
import com.madovygabor.maturimate.core.presentation.uiComponents.AppFeedbackSheet
import com.madovygabor.maturimate.core.presentation.uiComponents.AppProgressBar
import com.madovygabor.maturimate.core.presentation.uiComponents.AppResultRow
import com.madovygabor.maturimate.core.presentation.uiComponents.FeedbackLine
import com.madovygabor.maturimate.core.presentation.uiComponents.PlatformVerticalScrollbar
import com.madovygabor.maturimate.core.presentation.utils.plainText
import com.madovygabor.maturimate.features.learning.domain.RoundEntry
import com.madovygabor.maturimate.features.learning.domain.RoundKind
import com.madovygabor.maturimate.features.learning.domain.model.OptionRole
import com.madovygabor.maturimate.features.learning.domain.model.Task
import com.madovygabor.maturimate.features.learning.domain.model.TaskFormat
import com.madovygabor.maturimate.features.learning.presentation.TestUiState
import com.madovygabor.maturimate.features.learning.presentation.wrongWhys
import maturimate.shared.generated.resources.Res
import maturimate.shared.generated.resources.common_next
import maturimate.shared.generated.resources.lesson_close
import maturimate.shared.generated.resources.lesson_page_position
import maturimate.shared.generated.resources.practice_again
import maturimate.shared.generated.resources.practice_back
import maturimate.shared.generated.resources.practice_result_title
import maturimate.shared.generated.resources.test_again
import maturimate.shared.generated.resources.test_back_to_path
import maturimate.shared.generated.resources.test_correct
import maturimate.shared.generated.resources.test_finish
import maturimate.shared.generated.resources.test_pass_needed
import maturimate.shared.generated.resources.test_result_failed
import maturimate.shared.generated.resources.test_result_good
import maturimate.shared.generated.resources.test_right_answer
import maturimate.shared.generated.resources.test_why_not
import maturimate.shared.generated.resources.test_wrong
import org.jetbrains.compose.resources.stringResource

/**
 * The end of a round: how it went, every task in a row, and what to do next. A test speaks of passing and of the
 * path; practice has no passing, only the result and another round.
 */
@Composable
internal fun ResultContent(
    state: TestUiState.Result,
    actions: TestActions,
    titleOverride: String? = null,
) {
    val practice = state.kind == RoundKind.PRACTICE
    val spacing = MaterialTheme.spacing
    val layout = MaterialTheme.layout
    val listState = rememberLazyListState()
    val headerBlock = @Composable {
        Column(verticalArrangement = Arrangement.spacedBy(spacing.space4)) {
            Text(titleOverride ?: state.title, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                stringResource(
                    when {
                        practice -> Res.string.practice_result_title
                        state.passed -> Res.string.test_result_good
                        else -> Res.string.test_result_failed
                    }
                ),
                style = MaterialTheme.typography.displaySmall,
            )
            Text(stringResource(Res.string.lesson_page_position, state.correctCount, state.total), style = MaterialTheme.typography.displayMedium)
            AppProgressBar(state.correctCount.toFloat() / state.total.coerceAtLeast(1), color = MaterialTheme.extendedColors.brandGold)
            if (!practice && !state.passed) {
                // the next step of the path stays locked until a round is passed
                Text(
                    stringResource(Res.string.test_pass_needed),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
    val actionButtons = @Composable {
        // a passed test goes back to the path; one that is not passed tries again first; practice offers another round
        val back = stringResource(if (practice) Res.string.practice_back else Res.string.test_back_to_path)
        val again = stringResource(if (practice) Res.string.practice_again else Res.string.test_again)
        if (state.passed && !practice) {
            AppButton(back, actions.onClose, modifier = Modifier.fillMaxWidth())
            AppButton(again, actions.onAgain, modifier = Modifier.fillMaxWidth(), variant = AppButtonVariant.OUTLINED)
        } else {
            AppButton(again, actions.onAgain, modifier = Modifier.fillMaxWidth())
            AppButton(back, actions.onClose, modifier = Modifier.fillMaxWidth(), variant = AppButtonVariant.OUTLINED)
        }
    }
    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown && event.key == Key.Escape) {
                    actions.onClose()
                    true
                } else {
                    false
                }
            },
        contentAlignment = Alignment.TopCenter,
    ) {
        val wide = maxWidth >= layout.breakpointExpanded
        if (wide) {
            Row(Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier
                        .width(layout.sidePanelWidth)
                        .fillMaxHeight()
                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                        .padding(spacing.space4),
                    verticalArrangement = Arrangement.spacedBy(spacing.space4),
                ) {
                    IconButton(onClick = actions.onClose) { Icon(Icons.Rounded.Close, contentDescription = stringResource(Res.string.lesson_close)) }
                    headerBlock()
                    Spacer(Modifier.weight(1f))
                    Column(verticalArrangement = Arrangement.spacedBy(spacing.space2)) {
                        actionButtons()
                    }
                }
                Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.TopCenter) {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.widthIn(max = layout.contentMaxWidth).fillMaxWidth(),
                        contentPadding = PaddingValues(spacing.space4),
                        verticalArrangement = Arrangement.spacedBy(spacing.space3),
                    ) {
                        items(state.entries, key = { it.task.id }) { entry ->
                            AppResultRow(
                                correct = entry.correct,
                                title = plainText(entry.task.questionText),
                                lines = if (entry.correct) emptyList() else reviewLines(entry),
                            )
                        }
                    }
                    PlatformVerticalScrollbar(listState, Modifier.align(Alignment.CenterEnd).fillMaxHeight())
                }
            }
        } else {
            Column(Modifier.widthIn(max = layout.contentMaxWidth).fillMaxHeight()) {
                Row(Modifier.fillMaxWidth().padding(horizontal = spacing.space4, vertical = spacing.space2)) {
                    IconButton(onClick = actions.onClose) { Icon(Icons.Rounded.Close, contentDescription = stringResource(Res.string.lesson_close)) }
                }
                LazyColumn(
                    state = listState,
                    modifier = Modifier.weight(1f).padding(horizontal = spacing.space4),
                    verticalArrangement = Arrangement.spacedBy(spacing.space3),
                ) {
                    item(key = "header") { headerBlock() }
                    items(state.entries, key = { it.task.id }) { entry ->
                        AppResultRow(
                            correct = entry.correct,
                            title = plainText(entry.task.questionText),
                            lines = if (entry.correct) emptyList() else reviewLines(entry),
                        )
                    }
                }
                Column(Modifier.fillMaxWidth().padding(spacing.space4), verticalArrangement = Arrangement.spacedBy(spacing.space2)) {
                    actionButtons()
                }
            }
        }
    }
}

@Composable
internal fun Feedback(
    state: TestUiState.Ready,
    onNext: () -> Unit,
    floating: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val task = state.task
    val correct = state.result?.correct == true
    val whyLabel = stringResource(Res.string.test_why_not)
    val lines = buildList {
        if (!correct) {
            correctAnswerText(task)?.let { add(FeedbackLine(stringResource(Res.string.test_right_answer), it)) }
            state.wrongWhys.forEach { add(FeedbackLine(whyLabel, it)) }
        }
        task.explanation?.trim()?.takeIf { it.isNotEmpty() }?.let { add(FeedbackLine(null, it)) }
    }
    Box(modifier.fillMaxWidth(), contentAlignment = Alignment.BottomCenter) {
        AppFeedbackSheet(
            correct = correct,
            title = stringResource(if (correct) Res.string.test_correct else Res.string.test_wrong),
            lines = lines,
            buttonText = stringResource(if (state.isLast) Res.string.test_finish else Res.string.common_next),
            onNext = onNext,
            floating = floating,
        )
    }
}

/** What opens under a wrong task of the result: the right answer, why not the chosen option, the explanation. */
@Composable
private fun reviewLines(entry: RoundEntry): List<FeedbackLine> = buildList {
    val task = entry.task
    correctAnswerText(task)?.let { add(FeedbackLine(stringResource(Res.string.test_right_answer), it)) }
    val whyLabel = stringResource(Res.string.test_why_not)
    wrongWhys(task, entry.answer, entry.result).forEach { add(FeedbackLine(whyLabel, it)) }
    task.explanation?.trim()?.takeIf { it.isNotEmpty() }?.let { add(FeedbackLine(null, it)) }
}

private val Task.answerOptions get() = options.filter { it.role == OptionRole.ANSWER }

/** The right answer as text, by format: the pairs, the order, the words of the gaps, or the accepted answer. */
private fun correctAnswerText(task: Task): String? {
    fun text(label: String) = task.answerOptions.firstOrNull { it.label == label }?.text
    val key = task.key.sortedBy { it.slot }
    return when (task.format) {
        TaskFormat.SHORT_ANSWER -> task.acceptedAnswers.firstOrNull()?.text
        TaskFormat.GAP_FILL -> task.acceptedAnswers
            .groupBy { it.slot }
            .entries
            .sortedBy { it.key }
            .mapNotNull { it.value.firstOrNull()?.text }
            .joinToString(", ")
            .takeIf { it.isNotEmpty() }
        TaskFormat.MATCHING -> key.mapNotNull { slot ->
            val prompt = task.options.firstOrNull { it.role == OptionRole.PROMPT && it.label == slot.promptLabel }?.text
                ?: return@mapNotNull null
            val answer = text(slot.optionLabel) ?: return@mapNotNull null
            "$prompt → $answer"
        }.joinToString("; ").takeIf { it.isNotEmpty() }
        TaskFormat.ORDERING -> key.mapNotNull { text(it.optionLabel) }.joinToString(" → ").takeIf { it.isNotEmpty() }
        TaskFormat.GAP_CHOICE -> key.mapNotNull { text(it.optionLabel) }.joinToString(", ").takeIf { it.isNotEmpty() }
        TaskFormat.MC_SINGLE, TaskFormat.TRUE_FALSE -> key.firstOrNull()?.let { text(it.optionLabel) }
    }
}
