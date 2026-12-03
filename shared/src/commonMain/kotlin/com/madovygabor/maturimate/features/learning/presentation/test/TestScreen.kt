package com.madovygabor.maturimate.features.learning.presentation.test

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.madovygabor.maturimate.core.presentation.theme.AppTheme
import com.madovygabor.maturimate.core.presentation.theme.extendedColors
import com.madovygabor.maturimate.core.presentation.theme.layout
import com.madovygabor.maturimate.core.presentation.theme.motion
import com.madovygabor.maturimate.core.presentation.theme.spacing
import com.madovygabor.maturimate.core.presentation.uiComponents.AppButton
import com.madovygabor.maturimate.core.presentation.uiComponents.AppButtonVariant
import com.madovygabor.maturimate.core.presentation.uiComponents.AppDelayedSpinner
import com.madovygabor.maturimate.core.presentation.uiComponents.AppDialog
import com.madovygabor.maturimate.core.presentation.uiComponents.AppLoadError
import com.madovygabor.maturimate.core.presentation.uiComponents.AppProgressBar
import com.madovygabor.maturimate.features.learning.domain.Answer
import com.madovygabor.maturimate.features.learning.domain.AnswerResult
import com.madovygabor.maturimate.features.learning.domain.RoundEntry
import com.madovygabor.maturimate.features.learning.domain.RoundKind
import com.madovygabor.maturimate.features.learning.domain.model.KeySlot
import com.madovygabor.maturimate.features.learning.domain.model.OptionRole
import com.madovygabor.maturimate.features.learning.domain.model.Task
import com.madovygabor.maturimate.features.learning.domain.model.TaskFormat
import com.madovygabor.maturimate.features.learning.domain.model.TaskOption
import com.madovygabor.maturimate.features.learning.presentation.TestSessionViewModel
import com.madovygabor.maturimate.features.learning.presentation.TestUiState
import maturimate.shared.generated.resources.Res
import maturimate.shared.generated.resources.lesson_close
import maturimate.shared.generated.resources.lesson_page_position
import maturimate.shared.generated.resources.mistakes_none_left
import maturimate.shared.generated.resources.practice_back
import maturimate.shared.generated.resources.test_check
import maturimate.shared.generated.resources.test_empty
import maturimate.shared.generated.resources.test_exit_confirm
import maturimate.shared.generated.resources.test_exit_message
import maturimate.shared.generated.resources.test_exit_stay
import maturimate.shared.generated.resources.test_exit_title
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
            TestUiState.Loading -> CloseableStateShell(actions.onClose) {
                AppDelayedSpinner(Modifier.fillMaxWidth().padding(vertical = spacing.space6))
            }
            TestUiState.Failed -> CloseableStateShell(actions.onClose) {
                AppLoadError(actions.onRetry, buttonVariant = AppButtonVariant.FILLED)
            }
            TestUiState.Empty -> CloseableStateShell(actions.onClose) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(vertical = spacing.space6),
                    verticalArrangement = Arrangement.spacedBy(spacing.space3),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(stringResource(Res.string.test_empty), style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
                }
            }
            // every mistake was answered right: praise, and the way back
            TestUiState.NoMistakes -> CloseableStateShell(actions.onClose) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(vertical = spacing.space6),
                    verticalArrangement = Arrangement.spacedBy(spacing.space3),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(stringResource(Res.string.mistakes_none_left), style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
                    AppButton(stringResource(Res.string.practice_back), actions.onClose)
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
                    val wide = maxWidth >= layout.breakpointExpanded
                    val motion = MaterialTheme.motion
                    val slidePx = with(LocalDensity.current) { motion.slideOffset.roundToPx() }
                    Column(Modifier.widthIn(max = layout.contentMaxWidth).fillMaxHeight()) {
                        Column(
                            modifier = Modifier.weight(1f).padding(horizontal = spacing.space4).padding(top = spacing.space4),
                            verticalArrangement = Arrangement.spacedBy(spacing.space4),
                        ) {
                            TopBar(state, actions.onClose)
                            Text(titleOverride ?: state.title, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            AnimatedContent(
                                targetState = state.index,
                                modifier = Modifier.weight(1f).fillMaxWidth(),
                                transitionSpec = {
                                    (slideInHorizontally(motion.spec(motion.durationMedium)) { slidePx } +
                                        fadeIn(motion.spec(motion.durationMedium)))
                                        .togetherWith(
                                            slideOutHorizontally(motion.spec(motion.durationShort)) { -slidePx } +
                                                fadeOut(motion.spec(motion.durationShort))
                                        )
                                },
                                label = "testTaskTransition",
                            ) { _ ->
                                Column(Modifier.fillMaxSize()) {
                                    TaskBody(state, actions)
                                }
                            }
                        }
                        AnimatedVisibility(
                            visible = state.checked,
                            enter = expandVertically(motion.spec(motion.durationMedium)) + fadeIn(motion.spec(motion.durationMedium)),
                            exit = shrinkVertically(motion.spec(motion.durationShort)) + fadeOut(motion.spec(motion.durationShort)),
                        ) {
                            Feedback(
                                state = state,
                                onNext = actions.onNext,
                                floating = wide,
                                modifier = if (wide) Modifier.padding(spacing.space4) else Modifier,
                            )
                        }
                        if (!state.checked) {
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

@Composable
private fun CloseableStateShell(onClose: () -> Unit, content: @Composable () -> Unit) {
    val spacing = MaterialTheme.spacing
    val layout = MaterialTheme.layout
    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown && event.key == Key.Escape) {
                    onClose()
                    true
                } else {
                    false
                }
            },
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(Modifier.widthIn(max = layout.contentMaxWidth).fillMaxWidth().padding(spacing.space4)) {
            IconButton(onClick = onClose) { Icon(Icons.Rounded.Close, contentDescription = stringResource(Res.string.lesson_close)) }
            content()
        }
    }
}

private val optionKeys = listOf(
    Key.One, Key.Two, Key.Three, Key.Four, Key.Five, Key.Six, Key.Seven, Key.Eight, Key.Nine,
)

private val Task.answerOptions get() = options.filter { it.role == OptionRole.ANSWER }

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

private fun previewSampleTask(): Task = Task(
    id = 1L,
    topicId = 1L,
    format = TaskFormat.MC_SINGLE,
    questionText = "Melyik szókép azonosít két dolgot kötőszó nélkül?",
    explanation = "A metafora névátvitel, amely hasonlóságon alapul, kötőszó nélkül.",
    maxPoints = 1,
    answerWordLimit = null,
    isActive = true,
    options = listOf(
        TaskOption("A", "Hasonlat", OptionRole.ANSWER, why = "A hasonlatban mindig van kötőszó (pl. mint)."),
        TaskOption("B", "Metafora", OptionRole.ANSWER),
        TaskOption("C", "Alliteráció", OptionRole.ANSWER, why = "Az alliteráció hangalakzat, nem szókép."),
    ),
    key = listOf(KeySlot(1, "B", null)),
    acceptedAnswers = emptyList(),
    attachments = emptyList(),
)

@Composable
private fun TestQuestionPreviewContent() {
    val task = previewSampleTask()
    TestContent(
        state = TestUiState.Ready(
            title = "Villámteszt",
            tasks = listOf(task, task),
            index = 0,
            choices = mapOf(1 to "A"),
            result = AnswerResult(mapOf(1 to false)),
        ),
        actions = TestActions(),
    )
}

@Composable
private fun TestResultPreviewContent() {
    val task = previewSampleTask()
    TestContent(
        state = TestUiState.Result(
            title = "Villámteszt",
            entries = listOf(
                RoundEntry(task, Answer.Choice(mapOf(1 to "B")), AnswerResult(mapOf(1 to true)), 1, 1),
                RoundEntry(task, Answer.Choice(mapOf(1 to "A")), AnswerResult(mapOf(1 to false)), 0, 1),
            ),
            kind = RoundKind.TEST,
        ),
        actions = TestActions(),
    )
}

@Composable
@Preview
private fun TestQuestionLightPreview() {
    AppTheme(darkTheme = false) { TestQuestionPreviewContent() }
}

@Composable
@Preview
private fun TestQuestionDarkPreview() {
    AppTheme(darkTheme = true) { TestQuestionPreviewContent() }
}

@Composable
@Preview
private fun TestResultLightPreview() {
    AppTheme(darkTheme = false) { TestResultPreviewContent() }
}

@Composable
@Preview
private fun TestResultDarkPreview() {
    AppTheme(darkTheme = true) { TestResultPreviewContent() }
}
