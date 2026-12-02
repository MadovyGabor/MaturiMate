package com.madovygabor.maturimate.core.presentation.uiComponents

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.input.ImeAction
import com.madovygabor.maturimate.core.presentation.theme.focusRing
import com.madovygabor.maturimate.core.presentation.theme.layout
import com.madovygabor.maturimate.core.presentation.theme.spacing

/**
 * A gap in a sentence that is filled by typing (docs/design-system/components/GapField.md): a small field that sits
 * in the line of text.
 *
 * @param description What a screen reader says, for example "gap 2".
 * @param state `DEFAULT` while writing, `CORRECT` or `WRONG` after checking (then [readOnly]).
 */
@Composable
fun AppGapField(
    value: String,
    onValueChange: (String) -> Unit,
    description: String,
    modifier: Modifier = Modifier,
    state: AnswerState = AnswerState.DEFAULT,
    readOnly: Boolean = false,
    imeAction: ImeAction = ImeAction.Next,
    onImeAction: (() -> Unit)? = null,
) {
    val look = answerColors(state)
    val colors = MaterialTheme.colorScheme
    val layout = MaterialTheme.layout
    val spacing = MaterialTheme.spacing
    val stateDesc = answerStateDescription(state)
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier
            .defaultMinSize(minWidth = layout.gapFieldWidth, minHeight = layout.gapSlotHeight)
            .focusRing(MaterialTheme.shapes.small)
            .semantics {
                contentDescription = description
                if (stateDesc != null) stateDescription = stateDesc
            },
        readOnly = readOnly,
        singleLine = true,
        textStyle = MaterialTheme.typography.bodyLarge.copy(color = look.content),
        cursorBrush = SolidColor(colors.primary),
        keyboardOptions = KeyboardOptions(imeAction = imeAction),
        keyboardActions = if (onImeAction != null) {
            KeyboardActions(onNext = { onImeAction() }, onDone = { onImeAction() }, onGo = { onImeAction() })
        } else {
            KeyboardActions.Default
        },
        decorationBox = { inner ->
            Surface(
                modifier = Modifier.defaultMinSize(minWidth = layout.gapFieldWidth, minHeight = layout.gapSlotHeight),
                shape = MaterialTheme.shapes.small,
                color = if (state == AnswerState.DEFAULT) colors.surfaceContainerLowest else look.container,
                contentColor = look.content,
                border = look.border,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = spacing.space2),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(spacing.space1),
                ) {
                    Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) { inner() }
                    when (state) {
                        AnswerState.CORRECT -> Icon(Icons.Rounded.Check, contentDescription = null, tint = look.iconTint, modifier = Modifier.size(layout.iconSmall))
                        AnswerState.WRONG -> Icon(Icons.Rounded.Close, contentDescription = null, tint = look.iconTint, modifier = Modifier.size(layout.iconSmall))
                        else -> Unit
                    }
                }
            }
        },
    )
}
