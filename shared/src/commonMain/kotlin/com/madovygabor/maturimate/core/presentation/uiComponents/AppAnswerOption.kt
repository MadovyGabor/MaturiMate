package com.madovygabor.maturimate.core.presentation.uiComponents

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import com.madovygabor.maturimate.core.presentation.theme.extendedColors
import com.madovygabor.maturimate.core.presentation.theme.focusRing
import com.madovygabor.maturimate.core.presentation.theme.layout
import com.madovygabor.maturimate.core.presentation.theme.motion
import com.madovygabor.maturimate.core.presentation.theme.pressScale
import com.madovygabor.maturimate.core.presentation.theme.spacing
import maturimate.shared.generated.resources.Res
import maturimate.shared.generated.resources.test_state_correct
import maturimate.shared.generated.resources.test_state_wrong
import org.jetbrains.compose.resources.stringResource

/**
 * How an answer looks. After checking, the answer the student gave is [CORRECT] or [WRONG], the right one is
 * [CORRECT] too, and the rest is [DIMMED].
 */
enum class AnswerState { DEFAULT, SELECTED, CORRECT, WRONG, DIMMED }

/** The colors of an answer in [state], shared by the answer components. */
internal data class AnswerColors(
    val container: Color,
    val content: Color,
    val border: BorderStroke,
    val badge: Color,
    val onBadge: Color,
    val iconTint: Color = content,
)

@Composable
internal fun answerColors(state: AnswerState): AnswerColors {
    val colors = MaterialTheme.colorScheme
    val extended = MaterialTheme.extendedColors
    val layout = MaterialTheme.layout
    return when (state) {
        AnswerState.DEFAULT, AnswerState.DIMMED ->
            AnswerColors(colors.surfaceContainerLowest, colors.onBackground, BorderStroke(layout.borderThin, colors.outline), colors.surfaceContainerHigh, colors.onSurfaceVariant)
        AnswerState.SELECTED ->
            AnswerColors(colors.primaryContainer, colors.onPrimaryContainer, BorderStroke(layout.borderThick, colors.primary), colors.primary, colors.onPrimary)
        AnswerState.CORRECT ->
            AnswerColors(
                container = extended.successContainer.copy(alpha = 0.32f).compositeOver(colors.surfaceContainerLowest),
                content = colors.onBackground,
                border = BorderStroke(layout.borderThick, extended.success),
                badge = extended.successContainer,
                onBadge = extended.onSuccessContainer,
                iconTint = extended.success,
            )
        AnswerState.WRONG ->
            AnswerColors(
                container = colors.errorContainer.copy(alpha = 0.32f).compositeOver(colors.surfaceContainerLowest),
                content = colors.onBackground,
                border = BorderStroke(layout.borderThick, colors.error),
                badge = colors.errorContainer,
                onBadge = colors.onErrorContainer,
                iconTint = colors.error,
            )
    }
}

/** Localized TalkBack state description for an answer control; null when no extra status applies. */
@Composable
internal fun answerStateDescription(state: AnswerState, emptyLabel: String? = null): String? = when (state) {
    AnswerState.CORRECT -> stringResource(Res.string.test_state_correct)
    AnswerState.WRONG -> stringResource(Res.string.test_state_wrong)
    AnswerState.DEFAULT -> emptyLabel
    AnswerState.SELECTED, AnswerState.DIMMED -> null
}

/**
 * One option of a multiple-choice task, with a letter (docs/design-system/components/AnswerOption.md).
 * A right or wrong option also shows a check or an X, so the state is not shown by color alone.
 *
 * @param letter The label of the option, for example "A"; null for an option without one.
 * @param text The option text (the text format of the content).
 */
@Composable
fun AppAnswerOption(
    letter: String?,
    text: String,
    state: AnswerState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val spacing = MaterialTheme.spacing
    val layout = MaterialTheme.layout
    val colors = MaterialTheme.colorScheme
    val motion = MaterialTheme.motion
    val interactionSource = remember { MutableInteractionSource() }
    val hovered by interactionSource.collectIsHoveredAsState()
    val look = answerColors(state)
    val targetContainer = if (hovered && enabled && state == AnswerState.DEFAULT) colors.surfaceContainerLow else look.container
    val containerColor by animateColorAsState(targetContainer, motion.spec(motion.durationShort), label = "optionContainer")
    val contentColor by animateColorAsState(look.content, motion.spec(motion.durationShort), label = "optionContent")
    val badgeColor by animateColorAsState(look.badge, motion.spec(motion.durationShort), label = "optionBadge")
    val onBadgeColor by animateColorAsState(look.onBadge, motion.spec(motion.durationShort), label = "optionOnBadge")
    val stateDesc = answerStateDescription(state)
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .alpha(if (state == AnswerState.DIMMED) 0.55f else 1f)
            .heightIn(min = layout.answerOptionMinHeight)
            .pressScale(interactionSource)
            .focusRing(MaterialTheme.shapes.medium)
            .semantics { if (stateDesc != null) stateDescription = stateDesc }
            .selectable(
                selected = state == AnswerState.SELECTED,
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                role = Role.RadioButton,
                onClick = onClick,
            ),
        shape = MaterialTheme.shapes.medium,
        color = containerColor,
        contentColor = contentColor,
        border = look.border,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = spacing.space3, vertical = spacing.space2),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing.space3),
        ) {
            if (letter != null) {
                val emptyBadge = letter.isEmpty() && state == AnswerState.DEFAULT
                Surface(
                    modifier = Modifier.size(layout.stepDot + spacing.space1),
                    shape = MaterialTheme.shapes.small,
                    color = if (emptyBadge) colors.surfaceContainerLowest else badgeColor,
                    contentColor = onBadgeColor,
                    border = if (emptyBadge) BorderStroke(layout.borderThin, colors.outline) else null,
                ) {
                    Box(contentAlignment = Alignment.Center) { Text(letter, style = MaterialTheme.typography.labelMedium) }
                }
            }
            Box(Modifier.weight(1f)) { AppRichText(text, MaterialTheme.typography.bodyLarge) }
            when (state) {
                AnswerState.CORRECT -> Icon(Icons.Rounded.Check, contentDescription = null, tint = look.iconTint, modifier = Modifier.size(layout.iconSmall))
                AnswerState.WRONG -> Icon(Icons.Rounded.Close, contentDescription = null, tint = look.iconTint, modifier = Modifier.size(layout.iconSmall))
                else -> Unit
            }
        }
    }
}
