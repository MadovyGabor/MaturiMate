package com.madovygabor.maturimate.core.presentation.uiComponents

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import com.madovygabor.maturimate.core.presentation.theme.extendedColors
import com.madovygabor.maturimate.core.presentation.theme.layout
import com.madovygabor.maturimate.core.presentation.theme.spacing
import com.madovygabor.maturimate.core.presentation.utils.richText

/** A line of the feedback: an optional bold [label] ("Jó válasz:") and a [text] of the content. */
data class FeedbackLine(val label: String?, val text: String)

/**
 * The sheet at the bottom of a task after the answer is checked (docs/design-system/components/FeedbackSheet.md).
 * Uses a calm neutral surface with a semantic top accent bar, a Check/X badge, and the standard primary CTA button.
 */
@Composable
fun AppFeedbackSheet(
    correct: Boolean,
    title: String,
    lines: List<FeedbackLine>,
    buttonText: String,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
    floating: Boolean = false,
) {
    val colors = MaterialTheme.colorScheme
    val extended = MaterialTheme.extendedColors
    val spacing = MaterialTheme.spacing
    val layout = MaterialTheme.layout
    val accent = if (correct) extended.success else colors.error
    val badgeBg = if (correct) extended.successContainer else colors.errorContainer
    val badgeFg = if (correct) extended.onSuccessContainer else colors.onErrorContainer
    val shape = if (floating) MaterialTheme.shapes.large else MaterialTheme.shapes.extraLarge.copy(bottomStart = CornerSize(0f), bottomEnd = CornerSize(0f))
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = shape,
        color = colors.surfaceContainer,
        contentColor = colors.onBackground,
        border = if (floating) BorderStroke(layout.borderThin, colors.outlineVariant) else null,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(Modifier.fillMaxWidth().height(layout.pathLine).background(accent))
            Column(
                modifier = Modifier.padding(horizontal = spacing.space4, vertical = spacing.space4),
                verticalArrangement = Arrangement.spacedBy(spacing.space3),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(spacing.space2)) {
                    Surface(
                        modifier = Modifier.size(layout.stepDot + spacing.space1),
                        shape = CircleShape,
                        color = badgeBg,
                        contentColor = badgeFg,
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(if (correct) Icons.Rounded.Check else Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(layout.iconSmall))
                        }
                    }
                    Text(title, style = MaterialTheme.typography.titleMedium)
                }
                if (lines.isNotEmpty()) {
                    Column(
                        modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(spacing.space2),
                    ) {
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
                AppButton(text = buttonText, onClick = onNext, modifier = Modifier.fillMaxWidth())
            }
        }
    }
}
