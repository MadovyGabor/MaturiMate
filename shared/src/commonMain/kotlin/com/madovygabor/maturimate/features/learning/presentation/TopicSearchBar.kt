package com.madovygabor.maturimate.features.learning.presentation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.madovygabor.maturimate.core.presentation.theme.focusRing
import com.madovygabor.maturimate.core.presentation.theme.layout
import com.madovygabor.maturimate.core.presentation.theme.spacing
import com.madovygabor.maturimate.core.presentation.uiComponents.AppTag
import com.madovygabor.maturimate.core.presentation.uiComponents.AppTextField
import com.madovygabor.maturimate.features.learning.domain.TopicSearch
import com.madovygabor.maturimate.features.learning.domain.TopicSearchHit
import com.madovygabor.maturimate.features.learning.domain.findNormalizedMatchRange
import maturimate.shared.generated.resources.Res
import maturimate.shared.generated.resources.learning_search_clear
import maturimate.shared.generated.resources.learning_search_close
import maturimate.shared.generated.resources.learning_search_empty
import maturimate.shared.generated.resources.learning_search_placeholder
import org.jetbrains.compose.resources.stringResource

/**
 * Spotlight-style floating search dialog positioned near top-center, showing up to
 * [TopicSearch.MAX_RESULTS] topic/tag hits with accent-insensitive match highlighting.
 */
@Composable
internal fun TopicSearchDialog(
    query: String,
    hits: List<TopicSearchHit>,
    onQueryChange: (String) -> Unit,
    onHitClick: (TopicSearchHit) -> Unit,
    onDismiss: () -> Unit,
) {
    val spacing = MaterialTheme.spacing
    val colors = MaterialTheme.colorScheme
    val layout = MaterialTheme.layout
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss,
                )
                .padding(horizontal = spacing.space4, vertical = spacing.space8),
            contentAlignment = Alignment.TopCenter,
        ) {
            Surface(
                modifier = Modifier
                    .widthIn(max = layout.contentMaxWidth)
                    .fillMaxWidth()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    ),
                shape = MaterialTheme.shapes.extraLarge,
                color = colors.surfaceContainerHigh,
                contentColor = colors.onBackground,
                border = BorderStroke(layout.borderThin, colors.outlineVariant),
            ) {
                Column(
                    modifier = Modifier.padding(spacing.space4),
                    verticalArrangement = Arrangement.spacedBy(spacing.space3),
                ) {
                    AppTextField(
                        value = query,
                        onValueChange = onQueryChange,
                        label = null,
                        modifier = Modifier.focusRequester(focusRequester),
                        placeholder = stringResource(Res.string.learning_search_placeholder),
                        imeAction = ImeAction.Search,
                        onImeAction = { hits.firstOrNull()?.let(onHitClick) },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        trailingAction = {
                            if (query.isNotEmpty()) {
                                IconButton(onClick = { onQueryChange("") }) {
                                    Icon(Icons.Rounded.Close, contentDescription = stringResource(Res.string.learning_search_clear))
                                }
                            } else {
                                IconButton(onClick = onDismiss) {
                                    Icon(Icons.Rounded.Close, contentDescription = stringResource(Res.string.learning_search_close))
                                }
                            }
                        },
                    )
                    if (query.trim().length >= TopicSearch.MIN_QUERY_LENGTH) {
                        HorizontalDivider(color = colors.outlineVariant)
                        if (hits.isEmpty()) {
                            Text(
                                stringResource(Res.string.learning_search_empty),
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = spacing.space2, vertical = spacing.space1),
                            )
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(spacing.space2)) {
                                hits.forEach { hit ->
                                    Surface(
                                        onClick = { onHitClick(hit) },
                                        modifier = Modifier.fillMaxWidth().focusRing(MaterialTheme.shapes.medium),
                                        shape = MaterialTheme.shapes.medium,
                                        color = colors.surfaceContainerLow,
                                        contentColor = colors.onBackground,
                                        border = BorderStroke(layout.borderThin, colors.outlineVariant),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = spacing.space3, vertical = spacing.space3),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(spacing.space3),
                                        ) {
                                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(spacing.space1)) {
                                                Text(
                                                    highlightedMatch(hit.title, query),
                                                    style = MaterialTheme.typography.titleMedium,
                                                )
                                                hit.matchedDescription?.let { desc ->
                                                    Text(
                                                        highlightedMatch(desc, query),
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = colors.onSurfaceVariant,
                                                        maxLines = 2,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                }
                                                val parent = hit.parentTitle
                                                if (parent != null || hit.matchedTag != null) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(spacing.space2),
                                                    ) {
                                                        if (parent != null) {
                                                            Text(parent, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                                                        }
                                                        hit.matchedTag?.let { AppTag(highlightedMatch(it, query)) }
                                                    }
                                                }
                                            }
                                            Icon(
                                                Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                                contentDescription = null,
                                                tint = colors.onSurfaceVariant,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun highlightedMatch(text: String, query: String): AnnotatedString {
    val range = findNormalizedMatchRange(text, query) ?: return AnnotatedString(text)
    val colors = MaterialTheme.colorScheme
    return buildAnnotatedString {
        append(text)
        addStyle(
            style = SpanStyle(
                fontWeight = FontWeight.Bold,
                background = colors.primaryContainer,
                color = colors.onPrimaryContainer,
            ),
            start = range.first,
            end = range.last + 1,
        )
    }
}
