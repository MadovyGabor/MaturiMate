package com.madovygabor.maturimate.core.presentation.uiComponents

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import com.madovygabor.maturimate.core.presentation.theme.layout

/**
 * Circular progress with the count in the middle (docs/design-system/components/ProgressRing.md).
 * Shows how many steps of a topic are done, for example "1/3".
 *
 * @param large The bigger ring of a big topic card in the wide layout.
 * @param description What a screen reader says, for example "1 of 3 steps done".
 */
@Composable
fun AppProgressRing(
    done: Int,
    total: Int,
    description: String,
    modifier: Modifier = Modifier,
    large: Boolean = false,
) {
    val colors = MaterialTheme.colorScheme
    val stroke = MaterialTheme.layout.progressRingStroke
    // the count is text, so the ring grows with the font scale and the count always fits inside
    val fontScale = LocalDensity.current.fontScale.coerceAtLeast(1f)
    val ringSize = (if (large) MaterialTheme.layout.progressRingLarge else MaterialTheme.layout.progressRing) * fontScale
    val fraction = if (total <= 0) 0f else (done.toFloat() / total).coerceIn(0f, 1f)
    Box(
        modifier = modifier
            .size(ringSize)
            .clearAndSetSemantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(ringSize)) {
            val width = stroke.toPx()
            val inset = width / 2
            val arcSize = Size(size.width - width, size.height - width)
            val style = Stroke(width = width, cap = StrokeCap.Round)
            drawArc(colors.surfaceContainerHighest, 0f, 360f, useCenter = false, topLeft = Offset(inset, inset), size = arcSize, style = style)
            if (fraction > 0f) {
                drawArc(colors.primary, -90f, 360f * fraction, useCenter = false, topLeft = Offset(inset, inset), size = arcSize, style = style)
            }
        }
        Text(
            "$done/$total",
            style = if (large) MaterialTheme.typography.labelMedium else MaterialTheme.typography.labelSmall,
            color = colors.onBackground,
        )
    }
}
