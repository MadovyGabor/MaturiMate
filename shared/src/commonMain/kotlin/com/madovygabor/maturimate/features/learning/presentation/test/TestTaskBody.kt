package com.madovygabor.maturimate.features.learning.presentation.test

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.Modifier
import com.madovygabor.maturimate.core.presentation.theme.extendedTypography
import com.madovygabor.maturimate.core.presentation.theme.layout
import com.madovygabor.maturimate.core.presentation.theme.spacing
import com.madovygabor.maturimate.core.presentation.uiComponents.AnswerState
import com.madovygabor.maturimate.core.presentation.uiComponents.AppAnswerOption
import com.madovygabor.maturimate.core.presentation.uiComponents.AppButton
import com.madovygabor.maturimate.core.presentation.uiComponents.AppButtonVariant
import com.madovygabor.maturimate.core.presentation.uiComponents.AppChoiceChip
import com.madovygabor.maturimate.core.presentation.uiComponents.AppGapField
import com.madovygabor.maturimate.core.presentation.uiComponents.AppGapSlot
import com.madovygabor.maturimate.core.presentation.uiComponents.AppMatchPair
import com.madovygabor.maturimate.core.presentation.uiComponents.AppRichText
import com.madovygabor.maturimate.core.presentation.uiComponents.AppTag
import com.madovygabor.maturimate.core.presentation.uiComponents.AppTextField
import com.madovygabor.maturimate.core.presentation.uiComponents.AppTrueFalseCard
import com.madovygabor.maturimate.core.presentation.uiComponents.PlatformVerticalScrollbar
import com.madovygabor.maturimate.core.presentation.uiComponents.TagStyle
import com.madovygabor.maturimate.core.presentation.utils.TextPart
import com.madovygabor.maturimate.core.presentation.utils.richText
import com.madovygabor.maturimate.core.presentation.utils.splitGaps
import com.madovygabor.maturimate.features.learning.domain.model.OptionRole
import com.madovygabor.maturimate.features.learning.domain.model.Task
import com.madovygabor.maturimate.features.learning.domain.model.TaskFormat
import com.madovygabor.maturimate.features.learning.domain.model.TaskOption
import com.madovygabor.maturimate.features.learning.presentation.TestUiState
import maturimate.shared.generated.resources.Res
import maturimate.shared.generated.resources.test_answer_here
import maturimate.shared.generated.resources.test_correct_value
import maturimate.shared.generated.resources.test_gap_choice_hint
import maturimate.shared.generated.resources.test_gap_description
import maturimate.shared.generated.resources.test_gap_fill_hint
import maturimate.shared.generated.resources.test_hint
import maturimate.shared.generated.resources.test_hint_request
import maturimate.shared.generated.resources.test_match_hint
import maturimate.shared.generated.resources.test_one_word
import maturimate.shared.generated.resources.test_order_hint
import maturimate.shared.generated.resources.test_pick_placeholder
import maturimate.shared.generated.resources.test_your_answer
import org.jetbrains.compose.resources.stringResource

private val Task.answerOptions get() = options.filter { it.role == OptionRole.ANSWER }

/** A check for the true statement, a cross for the false one (and for an option without the value). The label is free. */
internal fun trueFalseIcon(option: TaskOption) = if (option.isTrue == true) Icons.Rounded.Check else Icons.Rounded.Close

/** The question and the answer of the task, by its format. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ColumnScope.TaskBody(state: TestUiState.Ready, actions: TestActions) {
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
                        icon = trueFalseIcon(option),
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
    Box(Modifier.weight(1f).fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(scrollState),
            verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.space4),
            content = content,
        )
        PlatformVerticalScrollbar(scrollState, Modifier.align(Alignment.CenterEnd).fillMaxHeight())
    }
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
