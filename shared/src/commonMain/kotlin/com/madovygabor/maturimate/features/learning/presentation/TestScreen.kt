package com.madovygabor.maturimate.features.learning.presentation

import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.TextUnit
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.madovygabor.maturimate.core.presentation.theme.extendedColors
import com.madovygabor.maturimate.core.presentation.theme.extendedTypography
import com.madovygabor.maturimate.core.presentation.theme.layout
import com.madovygabor.maturimate.core.presentation.theme.spacing
import com.madovygabor.maturimate.core.presentation.uiComponents.AnswerState
import com.madovygabor.maturimate.core.presentation.uiComponents.AppAnswerOption
import com.madovygabor.maturimate.core.presentation.uiComponents.AppButton
import com.madovygabor.maturimate.core.presentation.uiComponents.AppButtonVariant
import com.madovygabor.maturimate.core.presentation.uiComponents.AppChoiceChip
import com.madovygabor.maturimate.core.presentation.uiComponents.AppDialog
import com.madovygabor.maturimate.core.presentation.uiComponents.AppFeedbackSheet
import com.madovygabor.maturimate.core.presentation.uiComponents.AppGapField
import com.madovygabor.maturimate.core.presentation.uiComponents.AppGapSlot
import com.madovygabor.maturimate.core.presentation.uiComponents.AppMatchPair
import com.madovygabor.maturimate.core.presentation.uiComponents.AppProgressBar
import com.madovygabor.maturimate.core.presentation.uiComponents.AppResultRow
import com.madovygabor.maturimate.core.presentation.uiComponents.AppTag
import com.madovygabor.maturimate.core.presentation.uiComponents.AppTextField
import com.madovygabor.maturimate.core.presentation.uiComponents.AppTrueFalseCard
import com.madovygabor.maturimate.core.presentation.uiComponents.FeedbackLine
import com.madovygabor.maturimate.core.presentation.uiComponents.TagStyle
import com.madovygabor.maturimate.core.presentation.utils.AppRichText
import com.madovygabor.maturimate.core.presentation.utils.TextPart
import com.madovygabor.maturimate.core.presentation.utils.plainText
import com.madovygabor.maturimate.core.presentation.utils.richText
import com.madovygabor.maturimate.core.presentation.utils.splitGaps
import com.madovygabor.maturimate.features.learning.domain.RoundEntry
import com.madovygabor.maturimate.features.learning.domain.RoundKind
import com.madovygabor.maturimate.features.learning.domain.model.OptionRole
import com.madovygabor.maturimate.features.learning.domain.model.Task
import com.madovygabor.maturimate.features.learning.domain.model.TaskFormat
import maturimate.shared.generated.resources.Res
import maturimate.shared.generated.resources.common_next
import maturimate.shared.generated.resources.learning_load_error
import maturimate.shared.generated.resources.learning_retry
import maturimate.shared.generated.resources.lesson_close
import maturimate.shared.generated.resources.lesson_page_position
import maturimate.shared.generated.resources.mistakes_none_left
import maturimate.shared.generated.resources.practice_again
import maturimate.shared.generated.resources.practice_back
import maturimate.shared.generated.resources.practice_result_title
import maturimate.shared.generated.resources.test_again
import maturimate.shared.generated.resources.test_answer_here
import maturimate.shared.generated.resources.test_back_to_path
import maturimate.shared.generated.resources.test_check
import maturimate.shared.generated.resources.test_correct
import maturimate.shared.generated.resources.test_correct_value
import maturimate.shared.generated.resources.test_empty
import maturimate.shared.generated.resources.test_exit_confirm
import maturimate.shared.generated.resources.test_exit_message
import maturimate.shared.generated.resources.test_exit_stay
import maturimate.shared.generated.resources.test_exit_title
import maturimate.shared.generated.resources.test_finish
import maturimate.shared.generated.resources.test_gap_choice_hint
import maturimate.shared.generated.resources.test_gap_description
import maturimate.shared.generated.resources.test_gap_fill_hint
import maturimate.shared.generated.resources.test_hint
import maturimate.shared.generated.resources.test_hint_request
import maturimate.shared.generated.resources.test_match_hint
import maturimate.shared.generated.resources.test_one_word
import maturimate.shared.generated.resources.test_order_hint
import maturimate.shared.generated.resources.test_pass_needed
import maturimate.shared.generated.resources.test_pick_placeholder
import maturimate.shared.generated.resources.test_result_failed
import maturimate.shared.generated.resources.test_result_good
import maturimate.shared.generated.resources.test_right_answer
import maturimate.shared.generated.resources.test_why_not
import maturimate.shared.generated.resources.test_wrong
import maturimate.shared.generated.resources.test_your_answer
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/** What the screen of a test can ask of its ViewModel. */
class TestActions(
    val onClose: () -> Unit = {},
    val onSelect: (String) -> Unit = {},
    val onType: (String) -> Unit = {},
    val onHint: () -> Unit = {},
    val onCheck: () -> Unit = {},
    val onNext: () -> Unit = {},
    val onRetry: () -> Unit = {},
    val onPick: (String) -> Unit = {},
    val onClear: (Int) -> Unit = {},
    val onActivate: (Int) -> Unit = {},
    val onTypeIn: (Int, String) -> Unit = { _, _ -> },
    /** Starts a new round after the result. */
    val onAgain: () -> Unit = {},
    val onConfirmExit: () -> Unit = {},
    val onDismissExit: () -> Unit = {},
)

/** A test: its tasks one after the other, with feedback after each (docs/learning/prototype.html). */
@Composable
fun TestScreen(
    unitId: Long,
    onClose: () -> Unit,
    viewModel: TestSessionViewModel = koinViewModel(key = "test$unitId") { parametersOf(unitId) },
) {
    RoundScreen(viewModel, onClose)
}

/**
 * A running round of any kind (a test or practice) with its view-model. Closing in the middle of a test ends its
 * attempt as abandoned; closing a practice round after some answers shows their result first (see
 * [TestSessionViewModel.close]); after the result it only closes.
 */
@Composable
fun RoundScreen(
    viewModel: TestSessionViewModel,
    onClose: () -> Unit,
    titleOverride: String? = null,
) {
    val state by viewModel.state.collectAsState()
    val close by rememberUpdatedState(onClose)
    val backState = rememberNavigationEventState(NavigationEventInfo.None)
    NavigationBackHandler(
        state = backState,
        isBackEnabled = true,
        onBackCompleted = { viewModel.closeScreen(close) },
    )
    TestContent(
        state = state,
        titleOverride = titleOverride,
        actions = TestActions(
            onClose = { viewModel.closeScreen(close) },
            onAgain = viewModel::load,
            onSelect = viewModel::select,
            onType = viewModel::type,
            onHint = viewModel::showHint,
            onCheck = viewModel::check,
            onNext = viewModel::next,
            onRetry = viewModel::load,
            onPick = viewModel::pick,
            onClear = viewModel::clear,
            onActivate = viewModel::activate,
            onTypeIn = viewModel::typeIn,
            onConfirmExit = { viewModel.confirmExit(close) },
            onDismissExit = viewModel::dismissExit,
        ),
    )
}

@Composable
fun TestContent(
    state: TestUiState,
    actions: TestActions,
    titleOverride: String? = null,
) {
    val spacing = MaterialTheme.spacing
    val layout = MaterialTheme.layout
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background, contentColor = MaterialTheme.colorScheme.onBackground) {
        when (state) {
            TestUiState.Loading -> BoxWithConstraints(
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
                Column(Modifier.widthIn(max = layout.contentMaxWidth).fillMaxWidth().padding(spacing.space4)) {
                    IconButton(onClick = actions.onClose) { Icon(Icons.Rounded.Close, contentDescription = stringResource(Res.string.lesson_close)) }
                    DelayedSpinner(Modifier.fillMaxWidth().padding(vertical = spacing.space6))
                }
            }
            TestUiState.Failed, TestUiState.Empty -> BoxWithConstraints(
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
                Column(Modifier.widthIn(max = layout.contentMaxWidth).fillMaxWidth().padding(spacing.space4)) {
                    IconButton(onClick = actions.onClose) { Icon(Icons.Rounded.Close, contentDescription = stringResource(Res.string.lesson_close)) }
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = spacing.space6),
                        verticalArrangement = Arrangement.spacedBy(spacing.space3),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        if (state == TestUiState.Empty) {
                            Text(stringResource(Res.string.test_empty), style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
                        } else {
                            Text(stringResource(Res.string.learning_load_error), style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
                            AppButton(stringResource(Res.string.learning_retry), actions.onRetry)
                        }
                    }
                }
            }
            // every mistake was answered right: praise, and the way back
            TestUiState.NoMistakes -> BoxWithConstraints(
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
                Column(Modifier.widthIn(max = layout.contentMaxWidth).fillMaxWidth().padding(spacing.space4)) {
                    IconButton(onClick = actions.onClose) { Icon(Icons.Rounded.Close, contentDescription = stringResource(Res.string.lesson_close)) }
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = spacing.space6),
                        verticalArrangement = Arrangement.spacedBy(spacing.space3),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(stringResource(Res.string.mistakes_none_left), style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
                        AppButton(stringResource(Res.string.practice_back), actions.onClose)
                    }
                }
            }
            is TestUiState.Result -> ResultContent(state, actions, titleOverride)
            is TestUiState.Ready -> {
                if (state.confirmExit) {
                    AppDialog(
                        title = stringResource(Res.string.test_exit_title),
                        text = stringResource(Res.string.test_exit_message),
                        confirmText = stringResource(Res.string.test_exit_confirm),
                        onConfirm = actions.onConfirmExit,
                        dismissText = stringResource(Res.string.test_exit_stay),
                        onDismiss = actions.onDismissExit,
                        destructive = true,
                    )
                }
                val screenFocus = remember { FocusRequester() }
                var hasFocus by remember { mutableStateOf(false) }
                LaunchedEffect(state.index, state.checked) {
                    if (!hasFocus) runCatching { screenFocus.requestFocus() }
                }
                BoxWithConstraints(
                    Modifier
                        .fillMaxSize()
                        .focusRequester(screenFocus)
                        .onFocusChanged { hasFocus = it.hasFocus }
                        .focusable()
                        .onPreviewKeyEvent { event -> handleReadyKeyEvent(event, state, actions) },
                    contentAlignment = Alignment.TopCenter,
                ) {
                    Column(Modifier.widthIn(max = layout.contentMaxWidth).fillMaxHeight()) {
                        Column(
                            modifier = Modifier.weight(1f).padding(horizontal = spacing.space4).padding(top = spacing.space4),
                            verticalArrangement = Arrangement.spacedBy(spacing.space4),
                        ) {
                            TopBar(state, actions.onClose)
                            Text(titleOverride ?: state.title, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            TaskBody(state, actions)
                        }
                        if (state.checked) {
                            Feedback(state, actions.onNext)
                        } else {
                            AppButton(
                                text = stringResource(Res.string.test_check),
                                onClick = actions.onCheck,
                                enabled = state.canCheck,
                                modifier = Modifier.fillMaxWidth().padding(spacing.space4),
                            )
                        }
                    }
                }
            }
        }
    }
}

private val optionKeys = listOf(
    Key.One, Key.Two, Key.Three, Key.Four, Key.Five, Key.Six, Key.Seven, Key.Eight, Key.Nine,
)

private fun handleReadyKeyEvent(event: KeyEvent, state: TestUiState.Ready, actions: TestActions): Boolean {
    if (event.type != KeyEventType.KeyDown) return false
    if (event.key == Key.Escape) {
        actions.onClose()
        return true
    }
    val textInput = state.task.format == TaskFormat.SHORT_ANSWER || state.task.format == TaskFormat.GAP_FILL
    if (event.key == Key.Enter || event.key == Key.NumPadEnter) {
        if (state.checked) {
            actions.onNext()
            return true
        }
        if (state.canCheck && !textInput) {
            actions.onCheck()
            return true
        }
        return false
    }
    if (!state.checked && !textInput) {
        val index = optionKeys.indexOf(event.key)
        val option = state.task.answerOptions.getOrNull(index)
        if (option != null) {
            when (state.task.format) {
                TaskFormat.MC_SINGLE, TaskFormat.TRUE_FALSE -> actions.onSelect(option.label)
                TaskFormat.MATCHING, TaskFormat.ORDERING, TaskFormat.GAP_CHOICE -> actions.onPick(option.label)
                TaskFormat.SHORT_ANSWER, TaskFormat.GAP_FILL -> return false
            }
            return true
        }
    }
    return false
}

@Composable
private fun TopBar(state: TestUiState.Ready, onClose: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.space3)) {
        IconButton(onClick = onClose) { Icon(Icons.Rounded.Close, contentDescription = stringResource(Res.string.lesson_close)) }
        Box(Modifier.weight(1f)) { AppProgressBar(state.index.toFloat() / state.tasks.size, color = MaterialTheme.extendedColors.brandGold) }
        Text(
            stringResource(Res.string.lesson_page_position, state.index + 1, state.tasks.size),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/**
 * The end of a round: how it went, every task in a row, and what to do next. A test speaks of passing and of the
 * path; practice has no passing, only the result and another round.
 */
@Composable
private fun ResultContent(
    state: TestUiState.Result,
    actions: TestActions,
    titleOverride: String? = null,
) {
    val practice = state.kind == RoundKind.PRACTICE
    val spacing = MaterialTheme.spacing
    val layout = MaterialTheme.layout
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
        Column(Modifier.widthIn(max = layout.contentMaxWidth).fillMaxHeight()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = spacing.space4, vertical = spacing.space2)) {
                IconButton(onClick = actions.onClose) { Icon(Icons.Rounded.Close, contentDescription = stringResource(Res.string.lesson_close)) }
            }
            LazyColumn(
                modifier = Modifier.weight(1f).padding(horizontal = spacing.space4),
                verticalArrangement = Arrangement.spacedBy(spacing.space3),
            ) {
                item(key = "header") {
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
                            style = MaterialTheme.typography.headlineMedium,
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
                items(state.entries, key = { it.task.id }) { entry ->
                    AppResultRow(
                        correct = entry.correct,
                        title = plainText(entry.task.questionText),
                        lines = if (entry.correct) emptyList() else reviewLines(entry),
                    )
                }
            }
            Column(Modifier.fillMaxWidth().padding(spacing.space4), verticalArrangement = Arrangement.spacedBy(spacing.space2)) {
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
        }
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

internal fun trueFalseIcon(label: String) = if (label == "I") Icons.Rounded.Check else Icons.Rounded.Close

/** The question and the answer of the task, by its format. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColumnScope.TaskBody(state: TestUiState.Ready, actions: TestActions) {
    val spacing = MaterialTheme.spacing
    val task = state.task
    val question = @Composable { AppRichText(task.questionText, MaterialTheme.typography.headlineSmall) }
    val hint = @Composable { text: String ->
        Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    when (task.format) {
        TaskFormat.TRUE_FALSE -> Scrolling(state.index) {
            question()
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = spacing.space4, bottom = spacing.space8),
                horizontalArrangement = Arrangement.spacedBy(spacing.space3),
            ) {
                task.answerOptions.forEach { option ->
                    AppTrueFalseCard(
                        label = option.text.replaceFirstChar { it.uppercase() },
                        icon = trueFalseIcon(option.label),
                        state = optionState(state, option.label),
                        onClick = { actions.onSelect(option.label) },
                        enabled = !state.checked,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
        TaskFormat.SHORT_ANSWER -> Scrolling(state.index) {
            question()
            Column(verticalArrangement = Arrangement.spacedBy(spacing.space2)) {
                Text(
                    stringResource(Res.string.test_your_answer).uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                AppTextField(
                    value = state.typed,
                    onValueChange = actions.onType,
                    label = null,
                    placeholder = stringResource(Res.string.test_answer_here),
                    readOnly = state.checked,
                    correct = state.result?.correct,
                    imeAction = ImeAction.Done,
                    onImeAction = { if (state.canCheck) actions.onCheck() },
                )
            }
            val answerHint = state.hint
            val showWordLimit = task.answerWordLimit == 1
            val showHintAction = answerHint != null && !state.checked
            if (showWordLimit || showHintAction) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalArrangement = Arrangement.spacedBy(spacing.space2),
                ) {
                    if (showWordLimit) AppTag(stringResource(Res.string.test_one_word))
                    if (showHintAction) {
                        if (state.hintShown) {
                            AppTag(stringResource(Res.string.test_hint, answerHint.firstLetter.uppercase(), answerHint.length), style = TagStyle.HIGHLIGHT)
                        } else {
                            AppButton(stringResource(Res.string.test_hint_request), actions.onHint, variant = AppButtonVariant.TEXT)
                        }
                    }
                }
            }
        }
        TaskFormat.MATCHING -> Scrolling(state.index) {
            question()
            hint(stringResource(Res.string.test_match_hint))
            val placeholder = stringResource(Res.string.test_pick_placeholder)
            Column(verticalArrangement = Arrangement.spacedBy(spacing.space3)) {
                state.slots.forEach { slot ->
                    val key = task.key.firstOrNull { it.slot == slot }
                    val prompt = key?.promptLabel?.let { promptLabel ->
                        task.options.firstOrNull { it.role == OptionRole.PROMPT && it.label == promptLabel }
                    }
                    if (prompt != null) {
                        AppMatchPair(
                            prompt = prompt.text,
                            answer = state.choices[slot]?.let { label -> task.answerOptions.firstOrNull { it.label == label }?.text },
                            placeholder = placeholder,
                            active = state.activeSlot == slot,
                            state = slotState(state, slot),
                            onClick = { actions.onActivate(slot) },
                            enabled = !state.checked,
                            correction = rightAnswerFor(state, slot)?.let { stringResource(Res.string.test_correct_value, it) },
                        )
                    }
                }
            }
            Chips {
                task.answerOptions.forEach { option ->
                    AppChoiceChip(
                        option.text,
                        selected = state.activeSlot?.let { state.choices[it] } == option.label,
                        onClick = { actions.onPick(option.label) },
                        enabled = !state.checked,
                    )
                }
            }
        }
        TaskFormat.ORDERING -> Scrolling(state.index) {
            question()
            hint(stringResource(Res.string.test_order_hint))
            Column(verticalArrangement = Arrangement.spacedBy(spacing.space3)) {
                task.answerOptions.forEach { option ->
                    val position = state.choices.entries.firstOrNull { it.value == option.label }?.key
                    AppAnswerOption(
                        letter = position?.toString().orEmpty(),
                        text = option.text,
                        state = if (position == null) AnswerState.DEFAULT else slotState(state, position, picked = AnswerState.SELECTED),
                        onClick = { actions.onPick(option.label) },
                        enabled = !state.checked,
                    )
                }
            }
        }
        TaskFormat.GAP_CHOICE -> Scrolling(state.index) {
            hint(stringResource(Res.string.test_gap_choice_hint))
            GapSentence(task.questionText, choiceWords = task.answerOptions.map { it.text }) { number ->
                val word = state.choices[number]?.let { label -> task.answerOptions.firstOrNull { it.label == label }?.text }
                AppGapSlot(
                    number = number,
                    word = word,
                    state = if (word == null) AnswerState.DEFAULT else slotState(state, number, picked = AnswerState.SELECTED),
                    onClick = { actions.onClear(number) },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !state.checked,
                    description = stringResource(Res.string.test_gap_description, number),
                )
            }
            Chips {
                task.answerOptions.forEach { option ->
                    AppChoiceChip(
                        option.text,
                        selected = option.label in state.choices.values,
                        onClick = { actions.onPick(option.label) },
                        enabled = !state.checked,
                    )
                }
            }
        }
        TaskFormat.GAP_FILL -> Scrolling(state.index) {
            val focusManager = LocalFocusManager.current
            val lastSlot = state.slots.lastOrNull()
            hint(stringResource(Res.string.test_gap_fill_hint))
            GapSentence(task.questionText) { number ->
                AppGapField(
                    value = state.texts[number].orEmpty(),
                    onValueChange = { actions.onTypeIn(number, it) },
                    description = stringResource(Res.string.test_gap_description, number),
                    state = slotState(state, number),
                    readOnly = state.checked,
                    imeAction = if (number == lastSlot) ImeAction.Done else ImeAction.Next,
                    onImeAction = {
                        if (number == lastSlot) {
                            if (state.canCheck) actions.onCheck()
                        } else {
                            focusManager.moveFocus(FocusDirection.Next)
                        }
                    },
                )
            }
        }
        TaskFormat.MC_SINGLE -> Scrolling(state.index) {
            question()
            Column(verticalArrangement = Arrangement.spacedBy(spacing.space3)) {
                task.answerOptions.forEach { option ->
                    AppAnswerOption(
                        letter = option.label,
                        text = option.text,
                        state = optionState(state, option.label),
                        onClick = { actions.onSelect(option.label) },
                        enabled = !state.checked,
                    )
                }
            }
        }
    }
}

/** A column that scrolls when the task is longer than the screen. */
@Composable
private fun ColumnScope.Scrolling(resetKey: Any, content: @Composable ColumnScope.() -> Unit) {
    val scrollState = rememberScrollState()
    LaunchedEffect(resetKey) { scrollState.scrollTo(0) }
    Column(
        modifier = Modifier.weight(1f).verticalScroll(scrollState),
        verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.space4),
        content = content,
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Chips(content: @Composable () -> Unit) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.space2),
        verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.space2),
    ) { content() }
}

/**
 * The sentence of a gap task, with a gap where the text has `[[n]]`. The gaps sit in the line of text as inline
 * content, so the text flows around them. `*italic*` markers must stay inside one text piece (not span a gap).
 */
@Composable
private fun GapSentence(
    text: String,
    choiceWords: List<String> = emptyList(),
    gap: @Composable (Int) -> Unit,
) {
    val layout = MaterialTheme.layout
    val spacing = MaterialTheme.spacing
    val density = LocalDensity.current
    val measurer = rememberTextMeasurer()
    val labelStyle = MaterialTheme.typography.labelLarge
    val scale = density.fontScale.coerceAtLeast(1f)
    val minWidthPx = with(density) { (layout.gapFieldWidth * scale).toPx() }
    val choicePaddingPx = with(density) { (spacing.space3 * 2 + layout.borderThick * 2 + layout.iconSmall + spacing.space1).toPx() }
    val maxChoicePx = remember(choiceWords, labelStyle, density, choicePaddingPx) {
        choiceWords.maxOfOrNull { word ->
            measurer.measure(AnnotatedString(word), style = labelStyle).size.width + choicePaddingPx
        } ?: 0f
    }
    val targetWidthPx = maxOf(minWidthPx, maxChoicePx)
    val targetHeightPx = with(density) { (layout.gapSlotHeight * scale).toPx() }
    val width: TextUnit = with(density) { targetWidthPx.toSp() }
    val height: TextUnit = with(density) { targetHeightPx.toSp() }
    val parts = remember(text) { splitGaps(text) }
    val annotated = buildAnnotatedString {
        parts.forEach { part ->
            when (part) {
                is TextPart.Text -> append(richText(part.text))
                is TextPart.Gap -> appendInlineContent("gap${part.number}", "[${part.number}]")
            }
        }
    }
    val inline = parts.filterIsInstance<TextPart.Gap>().associate { part ->
        "gap${part.number}" to InlineTextContent(Placeholder(width, height, PlaceholderVerticalAlign.Center)) { gap(part.number) }
    }
    // the line height follows the gaps, so it is left unset
    Text(annotated, inlineContent = inline, style = MaterialTheme.extendedTypography.reading.copy(lineHeight = TextUnit.Unspecified))
}

/** What belongs in a slot that was answered wrong, after checking; null for a right slot or before checking. */
private fun rightAnswerFor(state: TestUiState.Ready, slot: Int): String? {
    if (state.result?.slots?.get(slot) != false) return null
    val key = state.task.key.firstOrNull { it.slot == slot } ?: return null
    return state.task.answerOptions.firstOrNull { it.label == key.optionLabel }?.text
}

/** The state of an option of a multiple-choice or true-or-false task. */
private fun optionState(state: TestUiState.Ready, label: String): AnswerState {
    if (!state.checked) return if (state.selected == label) AnswerState.SELECTED else AnswerState.DEFAULT
    val right = state.task.key.any { it.optionLabel == label }
    return when {
        right -> AnswerState.CORRECT
        state.selected == label -> AnswerState.WRONG
        else -> AnswerState.DIMMED
    }
}

/** The state of one slot (a pair, a position, a gap): right or wrong after checking, [picked] before. */
private fun slotState(state: TestUiState.Ready, slot: Int, picked: AnswerState = AnswerState.DEFAULT): AnswerState {
    val result = state.result ?: return picked
    return if (result.slots[slot] == true) AnswerState.CORRECT else AnswerState.WRONG
}

@Composable
private fun Feedback(state: TestUiState.Ready, onNext: () -> Unit) {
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
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.BottomCenter) {
        AppFeedbackSheet(
            correct = correct,
            title = stringResource(if (correct) Res.string.test_correct else Res.string.test_wrong),
            lines = lines,
            buttonText = stringResource(if (state.isLast) Res.string.test_finish else Res.string.common_next),
            onNext = onNext,
        )
    }
}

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
