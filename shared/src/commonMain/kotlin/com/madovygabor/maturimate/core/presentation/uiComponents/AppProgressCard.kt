package com.madovygabor.maturimate.core.presentation.uiComponents

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.madovygabor.maturimate.core.presentation.theme.extendedColors
import com.madovygabor.maturimate.core.presentation.theme.focusRing
import com.madovygabor.maturimate.core.presentation.theme.layout
import com.madovygabor.maturimate.core.presentation.theme.motion
import com.madovygabor.maturimate.core.presentation.theme.pressScale
import com.madovygabor.maturimate.core.presentation.theme.spacing

/**
 * The progress shown at the bottom of an [AppProgressCard]: the bar, its value as text ("2 / 8 lépés"),
 * an optional [initialFraction] to animate from on arrival, and an optional screen-reader [description].
 */
data class CardProgress(
    val fraction: Float,
    val label: String,
    val initialFraction: Float = fraction,
    val description: String? = null,
)

/** Circular progress shown on the side of an [AppProgressCard] instead of a linear bar. */
data class RingProgress(val done: Int, val total: Int, val description: String)

/**
 * A big card of a list the student picks from: a subject, a part, a topic (docs/design-system/components/ProgressCard.md).
 * It shows the name, an optional line about it, what is in it, and how far the student has got.
 *
 * @param subtitle A line under the name, for example what the part is about.
 * @param meta What is in it, for example "2 téma · 8 lépés".
 * @param progress The gold bar with its value as text; null when there is nothing to show yet.
 * @param ring Optional circular progress shown beside the title instead of the linear bar.
 * @param tag A small label instead of the arrow, for example "Hamarosan"; the card then cannot be opened.
 * @param compact A smaller card for the topics inside a part: less padding and a smaller name.
 * @param selected Highlights the card as the active selection in a two-pane list.
 * @param onClick Opens it; null for a card that cannot be opened.
 */
@Composable
fun AppProgressCard(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    meta: String? = null,
    progress: CardProgress? = null,
    ring: RingProgress? = null,
    tag: String? = null,
    onClick: (() -> Unit)? = null,
    compact: Boolean = false,
    selected: Boolean = false,
) {
    val colors = MaterialTheme.colorScheme
    val spacing = MaterialTheme.spacing
    val layout = MaterialTheme.layout
    val motion = MaterialTheme.motion
    val isSelected = onClick != null && selected
    val secondaryTextColor = if (isSelected) colors.onPrimaryContainer else colors.onSurfaceVariant
    val interactionSource = remember { MutableInteractionSource() }
    val hovered by interactionSource.collectIsHoveredAsState()
    val arrowShift by animateDpAsState(
        targetValue = if (onClick != null && hovered) spacing.space1 else 0.dp,
        animationSpec = motion.spec(motion.durationShort),
        label = "progressCardArrowShift",
    )
    val body = @Composable {
        Column(
            modifier = Modifier.fillMaxWidth().heightIn(min = if (compact) layout.answerOptionMinHeight else layout.choiceCardMinHeight).padding(if (compact) spacing.space3 else spacing.space4),
            verticalArrangement = Arrangement.spacedBy(spacing.space2),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(spacing.space3)) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(spacing.space1)) {
                    Text(title, style = if (compact) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge)
                    if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = secondaryTextColor)
                    if (meta != null) Text(meta, style = MaterialTheme.typography.bodyMedium, color = secondaryTextColor)
                }
                if (ring != null) AppProgressRing(ring.done, ring.total, ring.description)
                if (tag != null) {
                    AppTag(tag)
                } else if (onClick != null && !isSelected) {
                    Icon(
                        Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        modifier = Modifier.graphicsLayer { translationX = arrowShift.toPx() },
                    )
                }
            }
            if (progress != null && ring == null) {
                val progressRowModifier = if (progress.description != null) {
                    Modifier.clearAndSetSemantics { contentDescription = progress.description }
                } else {
                    Modifier
                }
                Row(
                    modifier = progressRowModifier,
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(spacing.space3),
                ) {
                    // the gold bar always has its value as text beside it (design system)
                    Column(Modifier.weight(1f)) {
                        AppProgressBar(
                            fraction = progress.fraction,
                            color = MaterialTheme.extendedColors.brandGold,
                            initialFraction = progress.initialFraction,
                        )
                    }
                    Text(progress.label, style = MaterialTheme.typography.labelLarge, color = secondaryTextColor)
                }
            }
        }
    }
    val border = BorderStroke(layout.borderThin, colors.outlineVariant)
    if (onClick != null) {
        val containerColor by animateColorAsState(
            targetValue = when {
                isSelected -> colors.primaryContainer
                hovered -> colors.surfaceContainer
                else -> colors.surfaceContainerLow
            },
            animationSpec = motion.spec(motion.durationShort),
            label = "progressCardContainer",
        )
        Surface(
            onClick = onClick,
            modifier = modifier
                .fillMaxWidth()
                .semantics { if (isSelected) this.selected = true }
                .pressScale(interactionSource)
                .focusRing(MaterialTheme.shapes.large),
            shape = MaterialTheme.shapes.large,
            color = containerColor,
            contentColor = if (isSelected) colors.onPrimaryContainer else colors.onBackground,
            border = when {
                isSelected -> BorderStroke(layout.borderThick, colors.primary)
                hovered -> BorderStroke(layout.borderThin, colors.outline)
                else -> border
            },
            interactionSource = interactionSource,
        ) { body() }
    } else {
        Surface(
            modifier = modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            color = colors.background,
            contentColor = colors.onSurfaceVariant,
            border = border,
        ) { body() }
    }
}
