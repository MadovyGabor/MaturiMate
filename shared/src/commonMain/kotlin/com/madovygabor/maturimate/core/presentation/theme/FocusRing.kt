package com.madovygabor.maturimate.core.presentation.theme

import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.unit.LayoutDirection

/**
 * Draws a keyboard focus ring around the element outside its bounds (`2.dp` stroke, `2.dp` away, using
 * `MaterialTheme.extendedColors.focusRing`). Tracks both direct focus and focus inside a descendant so containers
 * such as cards and text fields share one outline. Apply after outer padding/sizing and before `.clip(...)` or
 * `.clickable(...)` so the ring is not clipped away.
 */
@Composable
fun Modifier.focusRing(shape: Shape): Modifier {
    val ringColor = MaterialTheme.extendedColors.focusRing
    val ringWidth = MaterialTheme.layout.borderThick
    val ringGap = MaterialTheme.layout.borderThick
    val inputMode = LocalInputModeManager.current.inputMode
    var focused by remember { mutableStateOf(false) }

    return this
        .onFocusChanged { focused = it.hasFocus }
        .drawWithContent {
            drawContent()
            if (!focused || inputMode != InputMode.Keyboard) return@drawWithContent

            val strokePx = ringWidth.toPx()
            val expand = ringGap.toPx() + strokePx / 2f
            val stroke = Stroke(width = strokePx)

            if (shape is CornerBasedShape) {
                val maxRadius = minOf(size.width, size.height) / 2f
                fun expandRadius(px: Float): Float {
                    val clamped = px.coerceIn(0f, maxRadius)
                    return if (clamped > 0f) clamped + expand else 0f
                }

                val topStart = expandRadius(shape.topStart.toPx(size, this))
                val topEnd = expandRadius(shape.topEnd.toPx(size, this))
                val bottomEnd = expandRadius(shape.bottomEnd.toPx(size, this))
                val bottomStart = expandRadius(shape.bottomStart.toPx(size, this))

                if (topStart == topEnd && topStart == bottomEnd && topStart == bottomStart) {
                    drawRoundRect(
                        color = ringColor,
                        topLeft = Offset(-expand, -expand),
                        size = Size(size.width + expand * 2f, size.height + expand * 2f),
                        cornerRadius = CornerRadius(topStart),
                        style = stroke,
                    )
                } else {
                    val ltr = layoutDirection == LayoutDirection.Ltr
                    val topLeft = if (ltr) topStart else topEnd
                    val topRight = if (ltr) topEnd else topStart
                    val bottomLeft = if (ltr) bottomStart else bottomEnd
                    val bottomRight = if (ltr) bottomEnd else bottomStart
                    val path = Path().apply {
                        addRoundRect(
                            RoundRect(
                                left = -expand,
                                top = -expand,
                                right = size.width + expand,
                                bottom = size.height + expand,
                                topLeftCornerRadius = CornerRadius(topLeft),
                                topRightCornerRadius = CornerRadius(topRight),
                                bottomRightCornerRadius = CornerRadius(bottomRight),
                                bottomLeftCornerRadius = CornerRadius(bottomLeft),
                            )
                        )
                    }
                    drawPath(path = path, color = ringColor, style = stroke)
                }
            } else {
                val expanded = Size(size.width + expand * 2f, size.height + expand * 2f)
                val outline = shape.createOutline(expanded, layoutDirection, this)
                translate(left = -expand, top = -expand) {
                    drawOutline(outline = outline, color = ringColor, style = stroke)
                }
            }
        }
}
