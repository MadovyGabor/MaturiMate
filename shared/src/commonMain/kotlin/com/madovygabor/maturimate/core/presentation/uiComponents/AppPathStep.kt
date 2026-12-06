package com.madovygabor.maturimate.core.presentation.uiComponents

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FactCheck
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Quiz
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.material3.HorizontalDivider
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalDensity
import com.madovygabor.maturimate.core.presentation.theme.extendedColors
import com.madovygabor.maturimate.core.presentation.theme.focusRing
import com.madovygabor.maturimate.core.presentation.theme.layout
import com.madovygabor.maturimate.core.presentation.theme.motion
import com.madovygabor.maturimate.core.presentation.theme.pressScale
import com.madovygabor.maturimate.core.presentation.theme.spacing
import maturimate.shared.generated.resources.Res
import maturimate.shared.generated.resources.learning_step_locked
import org.jetbrains.compose.resources.stringResource

/** The look of a step of a learning path: lesson, mini test, block test, or topic-end final test. */
enum class PathStepStyle { LESSON, MINI, TEST, FINAL }

enum class PathStepState { DONE, CURRENT, TODO }

/** The width of the column of nodes: the largest node (the final test) and its halo, the same for every step. */
@Composable
fun pathNodeColumnWidth(): Dp = MaterialTheme.layout.pathNodeFinal + MaterialTheme.spacing.space2

/**
 * One step of a learning path: a node on the vertical line and a card
 * (docs/design-system/components/PathStep.md). The line is drawn by the steps themselves: it is `primary`, like a done node,
 * down to the current step and grey below it, so a column of steps (without gaps between them)
 * shows the progress.
 *
 * @param typeLabel The kind of step as a small chip at the top of the card ("Lecke", "Mini teszt").
 * @param stateLabel What a screen reader says about a done or current step ("Kész", "Következő"); not drawn. A step
 * still ahead says "Zárolva" itself.
 * @param meta The amount next to the chip, for example "3 perc" or "5 feladat".
 * @param isFirst The line starts at the node.
 * @param isLast The line ends at the node.
 */
@Composable
fun AppPathStep(
    style: PathStepStyle,
    state: PathStepState,
    title: String,
    typeLabel: String,
    meta: String,
    stateLabel: String?,
    isFirst: Boolean,
    isLast: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    // the done part of the line has the colour of the done node, so line and nodes match in both themes
    val doneLine = colors.primary
    val layout = MaterialTheme.layout
    val spacing = MaterialTheme.spacing
    val locked = state == PathStepState.TODO
    val nodeSize = when (style) {
        PathStepStyle.LESSON -> layout.pathNode
        PathStepStyle.MINI -> layout.pathNodeSmall
        PathStepStyle.TEST -> layout.pathNodeBlock
        PathStepStyle.FINAL -> layout.pathNodeFinal
    }
    val lineAbove = if (locked) colors.surfaceContainerHighest else doneLine
    val lineBelow = if (state == PathStepState.DONE) doneLine else colors.surfaceContainerHighest

    Row(modifier = modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
        // the node column: the line above and below the node, and the node in the middle
        Box(modifier = Modifier.width(pathNodeColumnWidth()).fillMaxHeight(), contentAlignment = Alignment.Center) {
            Column(Modifier.fillMaxHeight().width(layout.pathLine)) {
                Box(Modifier.weight(1f).fillMaxWidth().background(if (isFirst) Color.Transparent else lineAbove))
                Box(Modifier.weight(1f).fillMaxWidth().background(if (isLast) Color.Transparent else lineBelow))
            }
            PathNode(style, state, nodeSize, halo = spacing.space2)
        }
        // the state is not drawn as a tag: the node (check, gold) and the border say it, and a screen reader hears it
        val stateText = if (locked) stringResource(Res.string.learning_step_locked) else stateLabel
        val motion = MaterialTheme.motion
        val interactionSource = remember { MutableInteractionSource() }
        val hovered by interactionSource.collectIsHoveredAsState()
        // a locked step has one calm look whatever its type: the chip and the node icon say what it is
        val baseContainer = when {
            locked -> colors.surfaceContainerLow
            else -> when (style) {
                PathStepStyle.LESSON -> colors.surfaceContainerLow
                PathStepStyle.MINI -> colors.tertiaryContainer
                PathStepStyle.TEST -> colors.secondaryContainer
                PathStepStyle.FINAL -> colors.primaryContainer
            }
        }
        val containerColor by animateColorAsState(
            targetValue = if (hovered && !locked && style == PathStepStyle.LESSON) colors.surfaceContainer else baseContainer,
            animationSpec = motion.spec(motion.durationShort),
            label = "pathStepContainer",
        )
        val verticalPadding = when (style) {
            PathStepStyle.MINI -> spacing.space2
            PathStepStyle.LESSON -> spacing.space3
            PathStepStyle.TEST -> spacing.space4
            PathStepStyle.FINAL -> spacing.space6
        }
        Surface(
            modifier = Modifier
                .weight(1f)
                .padding(start = spacing.space3, top = spacing.space2, bottom = spacing.space2)
                .pressScale(interactionSource)
                .focusRing(MaterialTheme.shapes.medium)
                .clip(MaterialTheme.shapes.medium)
                .clickable(
                    interactionSource = interactionSource,
                    indication = LocalIndication.current,
                    role = Role.Button,
                    onClick = onClick,
                )
                .semantics { stateText?.let { stateDescription = it } },
            shape = MaterialTheme.shapes.medium,
            color = containerColor,
            contentColor = when {
                locked -> colors.onSurfaceVariant
                else -> when (style) {
                    PathStepStyle.LESSON -> colors.onBackground
                    PathStepStyle.MINI -> colors.onTertiaryContainer
                    PathStepStyle.TEST -> colors.onSecondaryContainer
                    PathStepStyle.FINAL -> colors.onPrimaryContainer
                }
            },
            border = if (state == PathStepState.CURRENT) BorderStroke(layout.borderThick, colors.primary)
            else if (!locked && (style == PathStepStyle.TEST || style == PathStepStyle.FINAL)) null
            else BorderStroke(layout.borderThin, if (hovered && !locked) colors.outline else colors.outlineVariant),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = if (style == PathStepStyle.TEST || style == PathStepStyle.FINAL) spacing.space4 else spacing.space3, vertical = verticalPadding),
                verticalArrangement = Arrangement.spacedBy(spacing.space1),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(spacing.space2),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    PathTypeChip(typeLabel)
                    Text(
                        meta,
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    title,
                    style = when (style) {
                        PathStepStyle.MINI -> MaterialTheme.typography.titleSmall
                        PathStepStyle.LESSON -> MaterialTheme.typography.titleMedium
                        PathStepStyle.TEST, PathStepStyle.FINAL -> MaterialTheme.typography.titleLarge
                    },
                )
            }
        }
    }
}

/** The kind of a step as a small chip: it sits on any card fill, so it has its own surface and a thin border. */
@Composable
private fun PathTypeChip(text: String) {
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = MaterialTheme.shapes.small,
        color = colors.surfaceContainerLowest,
        contentColor = colors.onSurfaceVariant,
        border = BorderStroke(MaterialTheme.layout.borderThin, colors.outlineVariant),
    ) {
        Text(
            text,
            modifier = Modifier.padding(horizontal = MaterialTheme.spacing.space2, vertical = MaterialTheme.spacing.space1 / 2),
            style = MaterialTheme.typography.labelSmall,
        )
    }
}

/**
 * The name of a group of steps (a sub-topic) above a line as wide as the cards, between two groups or above the first
 * one (docs/design-system/components/PathStep.md). Both start at the left edge of the card column. The vertical line of
 * the path runs beside them when [lineAbove]. Without a name it is only the line.
 *
 * @param name The group's name (up to two lines); null for a plain line.
 * @param lineDone The line and the marker are `primary`, the colour of a done node (the step before is done).
 */
@Composable
fun AppPathGroupHeader(
    name: String?,
    lineAbove: Boolean,
    lineDone: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val layout = MaterialTheme.layout
    val spacing = MaterialTheme.spacing
    val lineColor = if (lineDone) colors.primary else colors.surfaceContainerHighest
    if (name == null) {
        Row(modifier = modifier.fillMaxWidth().height(IntrinsicSize.Min), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.width(pathNodeColumnWidth()).fillMaxHeight(), contentAlignment = Alignment.Center) {
                if (lineAbove) Box(Modifier.fillMaxHeight().width(layout.pathLine).background(lineColor))
            }
            HorizontalDivider(
                modifier = Modifier.weight(1f).padding(start = spacing.space3, top = spacing.space3, bottom = spacing.space3),
                color = colors.outlineVariant,
            )
        }
        return
    }
    // the gap above the name separates it from the group before (the card above adds its own space2)
    val gapAbove = spacing.space4
    val titleStyle = MaterialTheme.typography.titleSmall
    val lineHeight = with(LocalDensity.current) { titleStyle.lineHeight.takeIf { it.isSp }?.toDp() } ?: layout.icon
    // the marker sits on the middle of the first line of the name
    val markerTop = gapAbove + lineHeight / 2 - layout.pathGroupMarker / 2
    Row(modifier = modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
        Box(Modifier.width(pathNodeColumnWidth()).fillMaxHeight(), contentAlignment = Alignment.TopCenter) {
            // the line runs down from the marker, and from above when the group follows another
            Box(
                Modifier
                    .fillMaxHeight()
                    .width(layout.pathLine)
                    .padding(top = if (lineAbove) 0.dp else markerTop + layout.pathGroupMarker / 2)
                    .background(lineColor),
            )
            Box(Modifier.padding(top = markerTop).size(layout.pathGroupMarker).clip(CircleShape).background(lineColor))
        }
        Column(Modifier.weight(1f).padding(start = spacing.space3, top = gapAbove, bottom = spacing.space1)) {
            Text(
                name,
                modifier = Modifier.padding(bottom = spacing.space2).semantics { heading() },
                style = titleStyle,
                color = colors.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            HorizontalDivider(color = colors.outlineVariant)
        }
    }
}

@Composable
private fun PathNode(style: PathStepStyle, state: PathStepState, size: Dp, halo: Dp) {
    val colors = MaterialTheme.colorScheme
    val layout = MaterialTheme.layout
    val shape: Shape = if (style == PathStepStyle.TEST || style == PathStepStyle.FINAL) MaterialTheme.shapes.medium else CircleShape
    val fill = when (state) {
        PathStepState.DONE -> colors.primary
        PathStepState.CURRENT -> MaterialTheme.extendedColors.brandGold
        PathStepState.TODO -> colors.surfaceContainerHigh
    }
    val content = when (state) {
        PathStepState.DONE -> colors.onPrimary
        PathStepState.CURRENT -> MaterialTheme.extendedColors.onBrandGold
        PathStepState.TODO -> colors.onSurfaceVariant
    }
    // a halo around the current step, so it stands out by shape as well as by color
    Box(
        modifier = Modifier.size(if (state == PathStepState.CURRENT) size + halo else size),
        contentAlignment = Alignment.Center,
    ) {
        if (state == PathStepState.CURRENT) {
            val reduced = MaterialTheme.motion.reduced
            val haloScale: Float
            val haloAlpha: Float
            if (reduced) {
                haloScale = 1f
                haloAlpha = 0.85f
            } else {
                val infiniteTransition = rememberInfiniteTransition(label = "currentStepHalo")
                val animatedScale by infiniteTransition.animateFloat(
                    initialValue = 0.94f,
                    targetValue = 1.08f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(durationMillis = 1600, easing = FastOutSlowInEasing),
                        repeatMode = RepeatMode.Reverse,
                    ),
                    label = "haloScale",
                )
                val animatedAlpha by infiniteTransition.animateFloat(
                    initialValue = 0.55f,
                    targetValue = 0.95f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(durationMillis = 1600, easing = FastOutSlowInEasing),
                        repeatMode = RepeatMode.Reverse,
                    ),
                    label = "haloAlpha",
                )
                haloScale = animatedScale
                haloAlpha = animatedAlpha
            }
            Box(
                Modifier
                    .matchParentSize()
                    .graphicsLayer {
                        scaleX = haloScale
                        scaleY = haloScale
                        alpha = haloAlpha
                    }
                    .clip(shape)
                    .background(colors.primaryContainer),
            )
        }
        Surface(
            modifier = Modifier.size(size),
            shape = shape,
            color = fill,
            contentColor = content,
            border = when (state) {
                PathStepState.DONE -> null
                PathStepState.CURRENT -> BorderStroke(layout.borderThick, colors.primary)
                PathStepState.TODO -> BorderStroke(layout.borderThick, colors.outline)
            },
        ) {
            Box(contentAlignment = Alignment.Center) {
                // a locked step keeps the icon of its type (a small lock badge says it is locked)
                val icon = if (state == PathStepState.DONE) Icons.Rounded.Check else when (style) {
                    PathStepStyle.LESSON -> Icons.AutoMirrored.Rounded.MenuBook
                    PathStepStyle.MINI -> Icons.Rounded.Quiz
                    PathStepStyle.TEST -> Icons.AutoMirrored.Rounded.FactCheck
                    PathStepStyle.FINAL -> Icons.Rounded.EmojiEvents
                }
                Icon(
                    icon,
                    contentDescription = null,
                    modifier = Modifier.size(if (style == PathStepStyle.MINI) layout.iconSmall else layout.icon),
                )
            }
        }
        if (state == PathStepState.TODO) {
            Surface(
                modifier = Modifier.align(Alignment.BottomEnd).size(layout.pathLockBadge),
                shape = CircleShape,
                color = colors.surfaceContainerHighest,
                contentColor = colors.onSurfaceVariant,
                border = BorderStroke(layout.borderThin, colors.outline),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(layout.pathLockBadge - MaterialTheme.spacing.space1 * 1.5f))
                }
            }
        }
    }
}
