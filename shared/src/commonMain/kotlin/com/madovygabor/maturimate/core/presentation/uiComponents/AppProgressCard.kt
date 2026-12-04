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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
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
 * @param raised One surface step above the usual card (`surface-container`), for the big topic cards of the wide
 * layout; layering instead of a shadow. Raised cards are all at least `topic-card-min-height` tall (one size),
 * the name takes at most two lines and the line under it one.
 * @param titleStyle Overrides the style of the name, for example the larger name of a subject in the side pane.
 * @param minHeight Overrides the smallest height, so cards of one list are one size.
 * @param stacked For a card with a bar: the text (with the chevron beside it) on top and the bar row across the
 * full width below it, `space-3` apart; the height follows the content.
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
    raised: Boolean = false,
    titleStyle: TextStyle? = null,
    minHeight: Dp? = null,
    stacked: Boolean = false,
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
        if (stacked && progress != null && ring == null && tag == null) {
            StackedCardBody(
                title = title,
                subtitle = subtitle,
                meta = meta,
                progress = progress,
                titleStyle = titleStyle ?: MaterialTheme.typography.titleLarge,
                textColor = secondaryTextColor,
                showArrow = onClick != null && !isSelected,
                arrowShift = arrowShift,
            )
        } else Column(
            modifier = Modifier.fillMaxWidth().heightIn(min = minHeight ?: if (compact) layout.answerOptionMinHeight else if (raised) layout.topicCardMinHeight else layout.choiceCardMinHeight).padding(if (compact) spacing.space3 else spacing.space4),
            verticalArrangement = Arrangement.spacedBy(spacing.space2, Alignment.CenterVertically),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(if (raised) spacing.space2 else spacing.space3)) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(spacing.space1)) {
                    Text(
                        title,
                        style = titleStyle ?: if (compact || raised) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge,
                        maxLines = if (raised) 2 else Int.MAX_VALUE,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (subtitle != null) {
                        Text(
                            subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = secondaryTextColor,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (meta != null) Text(meta, style = MaterialTheme.typography.bodyMedium, color = secondaryTextColor)
                }
                if (ring != null) AppProgressRing(ring.done, ring.total, ring.description, large = !compact)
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
                hovered -> if (raised) colors.surfaceContainerHigh else colors.surfaceContainer
                raised -> colors.surfaceContainer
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

/** The body of a [AppProgressCard] with `stacked = true`: text and chevron above, the bar full width at the bottom. */
@Composable
private fun StackedCardBody(
    title: String,
    subtitle: String?,
    meta: String?,
    progress: CardProgress,
    titleStyle: androidx.compose.ui.text.TextStyle,
    textColor: androidx.compose.ui.graphics.Color,
    showArrow: Boolean,
    arrowShift: androidx.compose.ui.unit.Dp,
) {
    val spacing = MaterialTheme.spacing
    Column(
        modifier = Modifier.fillMaxWidth().padding(spacing.space4),
        verticalArrangement = Arrangement.spacedBy(spacing.space3),
    ) {
        // the chevron sits next to the text only; the bar below spans the whole card
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(spacing.space3)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(spacing.space1)) {
                Text(title, style = titleStyle)
                if (subtitle != null) {
                    Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = textColor, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
                if (meta != null) Text(meta, style = MaterialTheme.typography.bodyMedium, color = textColor)
            }
            if (showArrow) {
                Icon(
                    Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    modifier = Modifier.graphicsLayer { translationX = arrowShift.toPx() },
                )
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (progress.description != null) Modifier.clearAndSetSemantics { contentDescription = progress.description } else Modifier
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing.space3),
        ) {
            Column(Modifier.weight(1f)) {
                AppProgressBar(
                    fraction = progress.fraction,
                    color = MaterialTheme.extendedColors.brandGold,
                    initialFraction = progress.initialFraction,
                )
            }
            Text(progress.label, style = MaterialTheme.typography.labelLarge, color = textColor)
        }
    }
}
