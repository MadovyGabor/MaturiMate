package com.madovygabor.maturimate.core.presentation.uiComponents

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import com.madovygabor.maturimate.core.presentation.theme.focusRing
import com.madovygabor.maturimate.core.presentation.theme.layout
import com.madovygabor.maturimate.core.presentation.theme.motion
import com.madovygabor.maturimate.core.presentation.theme.pressScale
import com.madovygabor.maturimate.core.presentation.theme.spacing
import maturimate.shared.generated.resources.Res
import maturimate.shared.generated.resources.test_state_empty
import org.jetbrains.compose.resources.stringResource

/**
 * A gap in a sentence that is filled from a word list (docs/design-system/components/GapSlot.md). Empty it shows
 * its number; filled it shows the word, and a tap on it empties the gap again.
 *
 * @param number The number of the gap in the sentence (`[[n]]`).
 * @param word The word in the gap; null while it is empty.
 * @param state `DEFAULT` while empty, `SELECTED` when filled; `CORRECT` or `WRONG` after checking.
 */
@Composable
fun AppGapSlot(
    number: Int,
    word: String?,
    state: AnswerState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    description: String? = null,
) {
    val layout = MaterialTheme.layout
    val spacing = MaterialTheme.spacing
    val motion = MaterialTheme.motion
    val interactionSource = remember { MutableInteractionSource() }
    val look = answerColors(state)
    val containerColor by animateColorAsState(
        targetValue = if (word == null) MaterialTheme.colorScheme.surfaceContainerLowest else look.container,
        animationSpec = motion.spec(motion.durationShort),
        label = "gapSlotContainer",
    )
    val emptyLabel = if (word == null) stringResource(Res.string.test_state_empty) else null
    val stateDesc = answerStateDescription(state, emptyLabel = emptyLabel)
    Surface(
        modifier = modifier
            .defaultMinSize(minWidth = layout.gapSlotMinWidth)
            .heightIn(min = layout.gapSlotHeight)
            .pressScale(interactionSource)
            .focusRing(MaterialTheme.shapes.small)
            .clip(MaterialTheme.shapes.small)
            .semantics {
                if (description != null) contentDescription = description
                if (stateDesc != null) stateDescription = stateDesc
            }
            .selectable(
                selected = word != null,
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            ),
        shape = MaterialTheme.shapes.small,
        color = containerColor,
        contentColor = if (word == null) MaterialTheme.colorScheme.onSurfaceVariant else look.content,
        border = look.border,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = spacing.space3, vertical = spacing.space1),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing.space1, Alignment.CenterHorizontally),
        ) {
            Text(word ?: number.toString(), style = MaterialTheme.typography.labelLarge)
            when (state) {
                AnswerState.CORRECT -> Icon(Icons.Rounded.Check, contentDescription = null, tint = look.iconTint, modifier = Modifier.size(layout.iconSmall))
                AnswerState.WRONG -> Icon(Icons.Rounded.Close, contentDescription = null, tint = look.iconTint, modifier = Modifier.size(layout.iconSmall))
                else -> Unit
            }
        }
    }
}
