package com.madovygabor.maturimate.features.learning.presentation

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.madovygabor.maturimate.core.presentation.theme.extendedTypography
import com.madovygabor.maturimate.core.presentation.theme.focusRing
import com.madovygabor.maturimate.core.presentation.theme.layout
import com.madovygabor.maturimate.core.presentation.theme.motion
import com.madovygabor.maturimate.core.presentation.theme.spacing
import com.madovygabor.maturimate.core.presentation.uiComponents.AppButton
import com.madovygabor.maturimate.core.presentation.uiComponents.AppButtonVariant
import com.madovygabor.maturimate.core.presentation.uiComponents.AppDelayedSpinner
import com.madovygabor.maturimate.core.presentation.uiComponents.AppLessonBox
import com.madovygabor.maturimate.core.presentation.uiComponents.AppLoadError
import com.madovygabor.maturimate.core.presentation.uiComponents.AppRichText
import com.madovygabor.maturimate.core.presentation.uiComponents.AppSegmentedProgress
import com.madovygabor.maturimate.core.presentation.uiComponents.LessonBoxType
import com.madovygabor.maturimate.core.presentation.uiComponents.PlatformVerticalScrollbar
import com.madovygabor.maturimate.features.learning.domain.model.BlockType
import com.madovygabor.maturimate.features.learning.domain.model.LessonBlock
import com.madovygabor.maturimate.features.learning.domain.model.LessonPage
import maturimate.shared.generated.resources.Res
import maturimate.shared.generated.resources.common_next
import maturimate.shared.generated.resources.lesson_box_example
import maturimate.shared.generated.resources.lesson_box_note
import maturimate.shared.generated.resources.lesson_box_quote
import maturimate.shared.generated.resources.lesson_box_tip
import maturimate.shared.generated.resources.lesson_box_warning
import maturimate.shared.generated.resources.lesson_close
import maturimate.shared.generated.resources.lesson_contents
import maturimate.shared.generated.resources.lesson_finish
import maturimate.shared.generated.resources.lesson_minutes
import maturimate.shared.generated.resources.lesson_next_test
import maturimate.shared.generated.resources.lesson_page_description
import maturimate.shared.generated.resources.lesson_page_meta
import maturimate.shared.generated.resources.lesson_page_n
import maturimate.shared.generated.resources.lesson_page_position
import maturimate.shared.generated.resources.lesson_previous
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/**
 * A lesson, one page at a time (docs/learning/prototype.html). Next and previous page by the buttons or by
 * swiping; the table of contents is a sheet on a phone and a list at the side on a wide window.
 */
@Composable
fun LessonScreen(
    unitId: Long,
    onClose: () -> Unit,
    /** Opens the test that follows the lesson, after the lesson is closed. */
    onOpenTest: (Long) -> Unit,
    viewModel: LessonViewModel = koinViewModel(key = "lesson$unitId") { parametersOf(unitId) },
) {
    val state by viewModel.state.collectAsState()
    val close by rememberUpdatedState(onClose)
    val openTest by rememberUpdatedState(onOpenTest)
    var savedIndex by rememberSaveable(unitId) { mutableIntStateOf(0) }
    var pendingRestore by remember { mutableStateOf(savedIndex > 0) }
    val readyIndex = (state as? LessonUiState.Ready)?.index

    val backState = rememberNavigationEventState(NavigationEventInfo.None)
    NavigationBackHandler(
        state = backState,
        isBackEnabled = true,
        onBackCompleted = { viewModel.onClose(close) },
    )
    LifecycleResumeEffect(viewModel) {
        viewModel.onResume()
        onPauseOrDispose { viewModel.onPause() }
    }
    LaunchedEffect(viewModel) {
        if (pendingRestore) {
            viewModel.restoreIndex(savedIndex)
            pendingRestore = false
        }
    }
    LaunchedEffect(readyIndex, pendingRestore) {
        if (!pendingRestore && readyIndex != null) savedIndex = readyIndex
    }
    // finishing the lesson saves it, closes the screen and goes on to the test that follows
    LaunchedEffect(viewModel) { viewModel.finished.collect { next -> close(); next?.let { openTest(it) } } }
    LessonContent(
        state = state,
        onClose = { viewModel.onClose(close) },
        onNext = viewModel::next,
        onPrevious = viewModel::previous,
        onGoTo = viewModel::goTo,
        onFinish = viewModel::finish,
        onRetry = viewModel::load,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LessonContent(
    state: LessonUiState,
    onClose: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onGoTo: (Int) -> Unit,
    onFinish: () -> Unit,
    onRetry: () -> Unit,
) {
    val spacing = MaterialTheme.spacing
    val layout = MaterialTheme.layout
    when (state) {
        LessonUiState.Loading -> BoxWithConstraints(
            Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .onPreviewKeyEvent { event ->
                    if (event.type == KeyEventType.KeyDown && event.key == Key.Escape) {
                        onClose()
                        true
                    } else {
                        false
                    }
                },
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = layout.contentMaxWidth)
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .padding(spacing.space4),
            ) {
                IconButton(onClick = onClose) { Icon(Icons.Rounded.Close, contentDescription = stringResource(Res.string.lesson_close)) }
                AppDelayedSpinner(Modifier.fillMaxWidth().padding(vertical = spacing.space6))
            }
        }
        LessonUiState.Failed -> BoxWithConstraints(
            Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .onPreviewKeyEvent { event ->
                    if (event.type == KeyEventType.KeyDown && event.key == Key.Escape) {
                        onClose()
                        true
                    } else {
                        false
                    }
                },
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = layout.contentMaxWidth)
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .padding(spacing.space4),
            ) {
                IconButton(onClick = onClose) { Icon(Icons.Rounded.Close, contentDescription = stringResource(Res.string.lesson_close)) }
                AppLoadError(onRetry, buttonVariant = AppButtonVariant.FILLED)
            }
        }
        is LessonUiState.Ready -> {
            val screenFocus = remember { FocusRequester() }
            var hasFocus by remember { mutableStateOf(false) }
            LaunchedEffect(state.index) {
                if (!hasFocus) runCatching { screenFocus.requestFocus() }
            }
            var contentsOpen by rememberSaveable { mutableStateOf(false) }
            val scrollState = rememberScrollState()
            LaunchedEffect(state.index) { scrollState.scrollTo(0) }

            BoxWithConstraints(
                Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .focusRequester(screenFocus)
                    .onFocusChanged { hasFocus = it.hasFocus }
                    .focusable()
                    .onPreviewKeyEvent { event ->
                        if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                        when (event.key) {
                            Key.Escape -> {
                                if (contentsOpen) contentsOpen = false else onClose()
                                true
                            }
                            Key.DirectionRight -> if (!state.isLast && !state.finishing) {
                                onNext()
                                true
                            } else {
                                false
                            }
                            Key.DirectionLeft -> if (!state.isFirst && !state.finishing) {
                                onPrevious()
                                true
                            } else {
                                false
                            }
                            else -> false
                        }
                    },
            ) {
                val wide = maxWidth >= layout.breakpointExpanded
                val motion = MaterialTheme.motion
                val slidePx = with(LocalDensity.current) { motion.slideOffset.roundToPx() }
                LaunchedEffect(wide) { if (wide) contentsOpen = false }
                val swipeDistance = with(LocalDensity.current) { layout.touchTarget.toPx() }

                Row(Modifier.fillMaxSize()) {
                    if (wide) {
                        Contents(
                            state = state,
                            onGoTo = onGoTo,
                            modifier = Modifier.width(layout.sidePanelWidth).fillMaxHeight()
                                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                                .padding(spacing.space4),
                        )
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            // a swipe to the left goes to the next page, to the right to the previous one
                            .pointerInput(state.index) {
                                var drag = 0f
                                detectHorizontalDragGestures(
                                    onDragStart = { drag = 0f },
                                    onDragEnd = { if (drag <= -swipeDistance) onNext() else if (drag >= swipeDistance) onPrevious() },
                                    onHorizontalDrag = { _, amount -> drag += amount },
                                )
                            },
                        contentAlignment = Alignment.TopCenter,
                    ) {
                        Column(
                            modifier = Modifier
                                .widthIn(max = layout.contentMaxWidth)
                                .fillMaxHeight()
                                .padding(spacing.space4),
                            verticalArrangement = Arrangement.spacedBy(spacing.space4),
                        ) {
                            TopBar(state, wide, onClose, onOpenContents = { contentsOpen = true })
                            Text(
                                stringResource(
                                    Res.string.lesson_page_meta,
                                    stringResource(Res.string.lesson_page_position, state.index + 1, state.pages.size),
                                    stringResource(Res.string.lesson_minutes, state.minutes),
                                ).uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            // a page is short enough to fit; if it does not, it scrolls
                            Box(Modifier.weight(1f).fillMaxWidth()) {
                                AnimatedContent(
                                    targetState = state.index,
                                    transitionSpec = {
                                        val forward = targetState >= initialState
                                        val inOffset = if (forward) slidePx else -slidePx
                                        val outOffset = if (forward) -slidePx else slidePx
                                        (slideInHorizontally(motion.spec(motion.durationMedium)) { inOffset } +
                                            fadeIn(motion.spec(motion.durationMedium)))
                                            .togetherWith(
                                                slideOutHorizontally(motion.spec(motion.durationShort)) { outOffset } +
                                                    fadeOut(motion.spec(motion.durationShort))
                                            )
                                    },
                                    label = "lessonPageTurn",
                                ) { pageIndex ->
                                    Column(
                                        modifier = Modifier.fillMaxSize().verticalScroll(scrollState),
                                        verticalArrangement = Arrangement.spacedBy(spacing.space4),
                                    ) {
                                        PageContent(state.pages[pageIndex])
                                    }
                                }
                                PlatformVerticalScrollbar(scrollState, Modifier.align(Alignment.CenterEnd).fillMaxHeight())
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(spacing.space3), verticalAlignment = Alignment.CenterVertically) {
                                if (!state.isFirst) {
                                    FilledTonalIconButton(
                                        onClick = onPrevious,
                                        enabled = !state.finishing,
                                        modifier = Modifier.size(layout.touchTarget),
                                    ) {
                                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(Res.string.lesson_previous))
                                    }
                                }
                                AppButton(
                                    text = stringResource(
                                        when {
                                            !state.isLast -> Res.string.common_next
                                            state.nextTest != null -> Res.string.lesson_next_test
                                            else -> Res.string.lesson_finish
                                        }
                                    ),
                                    onClick = if (state.isLast) onFinish else onNext,
                                    loading = state.finishing,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }

                if (contentsOpen && !wide) {
                    ModalBottomSheet(onDismissRequest = { contentsOpen = false }) {
                        Contents(
                            state = state,
                            onGoTo = { contentsOpen = false; onGoTo(it) },
                            modifier = Modifier.padding(horizontal = spacing.space4).padding(bottom = spacing.space6),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TopBar(state: LessonUiState.Ready, wide: Boolean, onClose: () -> Unit, onOpenContents: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.space3)) {
        IconButton(onClick = onClose) {
            Icon(Icons.Rounded.Close, contentDescription = stringResource(Res.string.lesson_close))
        }
        AppSegmentedProgress(
            total = state.pages.size,
            current = state.index,
            description = stringResource(Res.string.lesson_page_description, state.index + 1, state.pages.size),
            modifier = Modifier.weight(1f),
        )
        // on a wide window the contents are always at the side
        if (!wide) {
            IconButton(onClick = onOpenContents) {
                Icon(Icons.AutoMirrored.Rounded.FormatListBulleted, contentDescription = stringResource(Res.string.lesson_contents))
            }
        }
    }
}

/** The title, the paragraphs and the boxes of one page. */
@Composable
private fun PageContent(page: LessonPage) {
    page.title?.let { Text(it, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onBackground) }
    page.blocks.forEach { block -> Block(block) }
}

@Composable
private fun Block(block: LessonBlock) {
    when (block.type) {
        BlockType.PARAGRAPH -> AppRichText(block.text, MaterialTheme.extendedTypography.reading, color = MaterialTheme.colorScheme.onBackground)
        BlockType.EXAMPLE -> AppLessonBox(LessonBoxType.EXAMPLE, stringResource(Res.string.lesson_box_example), block.text)
        BlockType.TIP -> AppLessonBox(LessonBoxType.TIP, stringResource(Res.string.lesson_box_tip), block.text)
        BlockType.NOTE -> AppLessonBox(LessonBoxType.NOTE, stringResource(Res.string.lesson_box_note), block.text)
        BlockType.WARNING -> AppLessonBox(LessonBoxType.WARNING, stringResource(Res.string.lesson_box_warning), block.text)
        BlockType.QUOTE -> AppLessonBox(LessonBoxType.QUOTE, stringResource(Res.string.lesson_box_quote), block.text)
    }
}

/** The table of contents: every page by its title, the current one marked. */
@Composable
private fun Contents(state: LessonUiState.Ready, onGoTo: (Int) -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val spacing = MaterialTheme.spacing
    val motion = MaterialTheme.motion
    val tocScroll = rememberScrollState()
    Column(modifier, verticalArrangement = Arrangement.spacedBy(spacing.space2)) {
        Text(state.title, style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
        Text(stringResource(Res.string.lesson_contents), style = MaterialTheme.typography.headlineSmall, color = colors.onBackground)
        Box(Modifier.weight(1f, fill = false).fillMaxWidth()) {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(tocScroll),
                verticalArrangement = Arrangement.spacedBy(spacing.space2),
            ) {
                state.pages.forEachIndexed { index, page ->
                    val current = index == state.index
                    val interactionSource = remember { MutableInteractionSource() }
                    val hovered by interactionSource.collectIsHoveredAsState()
                    val rowColor by animateColorAsState(
                        targetValue = when {
                            current -> colors.primaryContainer
                            hovered -> colors.surfaceContainerHigh
                            else -> Color.Transparent
                        },
                        animationSpec = motion.spec(motion.durationShort),
                        label = "tocRowContainer",
                    )
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = MaterialTheme.layout.touchTarget)
                            .focusRing(MaterialTheme.shapes.medium)
                            .semantics { selected = current },
                        shape = MaterialTheme.shapes.medium,
                        color = rowColor,
                        contentColor = if (current) colors.onPrimaryContainer else colors.onBackground,
                        interactionSource = interactionSource,
                        onClick = { onGoTo(index) },
                    ) {
                    Row(
                        modifier = Modifier.padding(horizontal = spacing.space3, vertical = spacing.space2),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(spacing.space3),
                    ) {
                        Surface(
                            modifier = Modifier.size(MaterialTheme.layout.stepDot),
                            shape = CircleShape,
                            color = if (current) colors.primary else colors.surfaceContainerHighest,
                            contentColor = if (current) colors.onPrimary else colors.onSurfaceVariant,
                        ) {
                            Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("${index + 1}", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                        Text(
                            page.title ?: stringResource(Res.string.lesson_page_n, index + 1),
                            style = if (current) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyLarge,
                        )
                    }
                    }
                }
            }
            PlatformVerticalScrollbar(tocScroll, Modifier.align(Alignment.CenterEnd).fillMaxHeight())
        }
    }
}
