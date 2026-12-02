package com.madovygabor.maturimate.core.presentation.uiComponents

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import com.madovygabor.maturimate.core.presentation.theme.focusRing
import com.madovygabor.maturimate.core.presentation.theme.layout
import com.madovygabor.maturimate.core.presentation.theme.motion
import com.madovygabor.maturimate.core.presentation.theme.pressScale
import com.madovygabor.maturimate.core.presentation.theme.spacing

/**
 * One of the two big answers of a true-or-false task: an icon in a circle and the word
 * (docs/design-system/components/TrueFalseCard.md). Before checking the icons are neutral, so the colors do
 * not give the answer away; after checking a check/X status badge and state description appear too.
 *
 * @param icon A check for true, an X for false.
 */
@Composable
fun AppTrueFalseCard(
    label: String,
    icon: ImageVector,
    state: AnswerState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val spacing = MaterialTheme.spacing
    val layout = MaterialTheme.layout
    val motion = MaterialTheme.motion
    val colors = MaterialTheme.colorScheme
    val interactionSource = remember { MutableInteractionSource() }
    val hovered by interactionSource.collectIsHoveredAsState()
    val look = answerColors(state)
    val targetContainer = if (hovered && enabled && state == AnswerState.DEFAULT) colors.surfaceContainerLow else look.container
    val containerColor by animateColorAsState(targetContainer, motion.spec(motion.durationShort), label = "tfContainer")
    val contentColor by animateColorAsState(look.content, motion.spec(motion.durationShort), label = "tfContent")
    val stateDesc = answerStateDescription(state)
    Surface(
        modifier = modifier
            .alpha(if (state == AnswerState.DIMMED) 0.55f else 1f)
            .heightIn(min = layout.trueFalseCardMinHeight)
            .pressScale(interactionSource)
            .focusRing(MaterialTheme.shapes.large)
            .semantics { if (stateDesc != null) stateDescription = stateDesc }
            .selectable(
                selected = state == AnswerState.SELECTED,
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                role = Role.RadioButton,
                onClick = onClick,
            ),
        shape = MaterialTheme.shapes.large,
        color = containerColor,
        contentColor = contentColor,
        border = look.border,
    ) {
        Box(Modifier.fillMaxWidth().heightIn(min = layout.trueFalseCardMinHeight).padding(spacing.space3)) {
            if (state == AnswerState.CORRECT || state == AnswerState.WRONG) {
                Icon(
                    imageVector = if (state == AnswerState.CORRECT) Icons.Rounded.Check else Icons.Rounded.Close,
                    contentDescription = null,
                    tint = look.iconTint,
                    modifier = Modifier.align(Alignment.TopEnd).size(layout.iconSmall),
                )
            }
            Column(
                modifier = Modifier.align(Alignment.Center).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(spacing.space3, Alignment.CenterVertically),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Surface(
                    modifier = Modifier.size(layout.badge),
                    shape = CircleShape,
                    // neutral until the student chooses or the answer is checked
                    color = if (state == AnswerState.DEFAULT || state == AnswerState.DIMMED) colors.tertiaryContainer else look.badge,
                    contentColor = if (state == AnswerState.DEFAULT || state == AnswerState.DIMMED) colors.onTertiaryContainer else look.onBadge,
                ) {
                    Box(contentAlignment = Alignment.Center) { Icon(icon, contentDescription = null, modifier = Modifier.size(layout.icon)) }
                }
                Text(label, style = MaterialTheme.typography.titleLarge)
            }
        }
    }
}
