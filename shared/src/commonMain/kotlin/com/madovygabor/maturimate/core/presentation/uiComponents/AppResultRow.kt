package com.madovygabor.maturimate.core.presentation.uiComponents

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.style.TextOverflow
import com.madovygabor.maturimate.core.presentation.theme.extendedColors
import com.madovygabor.maturimate.core.presentation.theme.focusRing
import com.madovygabor.maturimate.core.presentation.theme.layout
import com.madovygabor.maturimate.core.presentation.theme.motion
import com.madovygabor.maturimate.core.presentation.theme.pressScale
import com.madovygabor.maturimate.core.presentation.theme.spacing
import com.madovygabor.maturimate.core.presentation.utils.richText
import maturimate.shared.generated.resources.Res
import maturimate.shared.generated.resources.test_result_collapsed
import maturimate.shared.generated.resources.test_result_expanded
import maturimate.shared.generated.resources.test_state_correct
import maturimate.shared.generated.resources.test_state_wrong
import org.jetbrains.compose.resources.stringResource

/**
 * One task in the result of a round (docs/design-system/components/ResultRow.md): a check or an X and the question.
 * A wrong task opens on a tap and shows [lines]: the right answer, why not the chosen option, the explanation.
 *
 * @param title The question as plain text.
 * @param lines What opens under a wrong task; empty for a right one, which does not open.
 */
@Composable
fun AppResultRow(
    correct: Boolean,
    title: String,
    lines: List<FeedbackLine>,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val spacing = MaterialTheme.spacing
    val layout = MaterialTheme.layout
    val motion = MaterialTheme.motion
    var open by rememberSaveable { mutableStateOf(false) }
    val interactionSource = remember { MutableInteractionSource() }
    val hovered by interactionSource.collectIsHoveredAsState()
    val containerColor by animateColorAsState(
        targetValue = if (hovered && lines.isNotEmpty()) colors.surfaceContainer else colors.surfaceContainerLow,
        animationSpec = motion.spec(motion.durationShort),
        label = "resultRowContainer",
    )
    val chevronRotation by animateFloatAsState(
        targetValue = if (open) 180f else 0f,
        animationSpec = motion.spec(motion.durationShort),
        label = "resultChevron",
    )
    val mark = if (correct) MaterialTheme.extendedColors.success else colors.error
    val statusText = stringResource(if (correct) Res.string.test_state_correct else Res.string.test_state_wrong)
    val rowStateDesc = if (lines.isNotEmpty()) {
        val expandText = stringResource(if (open) Res.string.test_result_expanded else Res.string.test_result_collapsed)
        "$statusText, $expandText"
    } else {
        statusText
    }
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .let { if (lines.isNotEmpty()) it.pressScale(interactionSource) else it }
            .focusRing(MaterialTheme.shapes.medium)
            .clip(MaterialTheme.shapes.medium)
            .semantics { stateDescription = rowStateDesc }
            .clickable(
                enabled = lines.isNotEmpty(),
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
            ) { open = !open },
        shape = MaterialTheme.shapes.medium,
        color = containerColor,
        contentColor = colors.onBackground,
        border = BorderStroke(layout.borderThin, colors.outlineVariant),
    ) {
        Column(
            modifier = Modifier
                .heightIn(min = layout.touchTarget)
                .padding(spacing.space3),
            verticalArrangement = Arrangement.spacedBy(spacing.space2),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(spacing.space3)) {
                Icon(
                    if (correct) Icons.Rounded.Check else Icons.Rounded.Close,
                    contentDescription = null,
                    tint = mark,
                    modifier = Modifier.size(layout.icon),
                )
                Text(
                    title,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodyLarge,
                    maxLines = if (open) Int.MAX_VALUE else 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (lines.isNotEmpty()) {
                    Icon(
                        Icons.Rounded.KeyboardArrowDown,
                        contentDescription = null,
                        modifier = Modifier.size(layout.icon).graphicsLayer { rotationZ = chevronRotation },
                    )
                }
            }
            AnimatedVisibility(
                visible = open,
                enter = expandVertically(motion.spec(motion.durationShort)) + fadeIn(motion.spec(motion.durationShort)),
                exit = shrinkVertically(motion.spec(motion.durationShort)) + fadeOut(motion.spec(motion.durationShort)),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(spacing.space2)) {
                    lines.forEach { line ->
                        Text(
                            buildAnnotatedString {
                                if (line.label != null) withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(line.label + " ") }
                                append(richText(line.text))
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}
