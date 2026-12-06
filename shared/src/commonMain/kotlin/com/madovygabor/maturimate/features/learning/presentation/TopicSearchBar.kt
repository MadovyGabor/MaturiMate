package com.madovygabor.maturimate.features.learning.presentation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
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
import com.madovygabor.maturimate.core.presentation.theme.motion
import com.madovygabor.maturimate.core.presentation.theme.spacing
import com.madovygabor.maturimate.core.presentation.uiComponents.AppTag
import com.madovygabor.maturimate.features.learning.domain.TopicSearch
import com.madovygabor.maturimate.features.learning.domain.TopicSearchHit
import com.madovygabor.maturimate.features.learning.domain.findNormalizedMatchRange
import maturimate.shared.generated.resources.Res
import maturimate.shared.generated.resources.learning_search_clear
import maturimate.shared.generated.resources.learning_search_close
import maturimate.shared.generated.resources.learning_search_empty
import maturimate.shared.generated.resources.learning_search_hint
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
    val motion = MaterialTheme.motion
    val focusRequester = remember { FocusRequester() }
    var selectedIndex by remember(hits) { mutableStateOf(0) }
    val visibleState = remember { MutableTransitionState(false).apply { targetState = true } }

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
            AnimatedVisibility(
                visibleState = visibleState,
                enter = if (motion.reduced) {
                    EnterTransition.None
                } else {
                    fadeIn(motion.spec(motion.durationShort)) + scaleIn(
                        animationSpec = motion.spec(motion.durationShort),
                        initialScale = 0.96f,
                    )
                },
            ) {
                Surface(
                    modifier = Modifier
                        .widthIn(max = layout.contentMaxWidth)
                        .fillMaxWidth()
                        .animateContentSize(
                            animationSpec = if (motion.reduced) {
                                snap()
                            } else {
                                spring(
                                    dampingRatio = Spring.DampingRatioNoBouncy,
                                    stiffness = Spring.StiffnessMediumLow,
                                )
                            },
                        )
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
                        modifier = Modifier.padding(horizontal = spacing.space4, vertical = spacing.space3),
                        verticalArrangement = Arrangement.spacedBy(spacing.space2),
                    ) {
                        TextField(
                            value = query,
                            onValueChange = onQueryChange,
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(focusRequester)
                                .onPreviewKeyEvent { event ->
                                    if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                                    when (event.key) {
                                        Key.DirectionDown -> {
                                            if (hits.isNotEmpty()) {
                                                selectedIndex = (selectedIndex + 1).coerceAtMost(hits.lastIndex)
                                            }
                                            true
                                        }
                                        Key.DirectionUp -> {
                                            if (hits.isNotEmpty()) {
                                                selectedIndex = (selectedIndex - 1).coerceAtLeast(0)
                                            }
                                            true
                                        }
                                        Key.Enter, Key.NumPadEnter -> {
                                            val target = hits.getOrNull(selectedIndex) ?: hits.firstOrNull()
                                            if (target != null) {
                                                onHitClick(target)
                                                true
                                            } else {
                                                false
                                            }
                                        }
                                        else -> false
                                    }
                                },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyLarge,
                            placeholder = {
                                Text(
                                    stringResource(Res.string.learning_search_placeholder),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                            trailingIcon = {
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
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(
                                onSearch = { (hits.getOrNull(selectedIndex) ?: hits.firstOrNull())?.let(onHitClick) },
                            ),
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = Color.Transparent,
                                unfocusedContainerColor = Color.Transparent,
                                disabledContainerColor = Color.Transparent,
                                focusedIndicatorColor = Color.Transparent,
                                unfocusedIndicatorColor = Color.Transparent,
                                disabledIndicatorColor = Color.Transparent,
                            ),
                        )
                        HorizontalDivider(color = colors.outlineVariant)
                        if (query.trim().length < TopicSearch.MIN_QUERY_LENGTH) {
                            Text(
                                stringResource(Res.string.learning_search_hint),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = spacing.space2, vertical = spacing.space1),
                            )
                        } else if (hits.isEmpty()) {
                            Text(
                                stringResource(Res.string.learning_search_empty),
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = spacing.space2, vertical = spacing.space1),
                            )
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(spacing.space2)) {
                                hits.forEachIndexed { index, hit ->
                                    val isSelected = index == selectedIndex
                                    Surface(
                                        onClick = { onHitClick(hit) },
                                        modifier = Modifier.fillMaxWidth().focusRing(MaterialTheme.shapes.medium),
                                        shape = MaterialTheme.shapes.medium,
                                        color = if (isSelected) colors.secondaryContainer else colors.surfaceContainerLow,
                                        contentColor = if (isSelected) colors.onSecondaryContainer else colors.onBackground,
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
                                                        color = if (isSelected) colors.onSecondaryContainer else colors.onSurfaceVariant,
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
                                                            Text(
                                                                parent,
                                                                style = MaterialTheme.typography.bodySmall,
                                                                color = if (isSelected) colors.onSecondaryContainer else colors.onSurfaceVariant,
                                                            )
                                                        }
                                                        hit.matchedTag?.let { AppTag(highlightedMatch(it, query)) }
                                                    }
                                                }
                                            }
                                            Icon(
                                                Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                                contentDescription = null,
                                                tint = if (isSelected) colors.onSecondaryContainer else colors.onSurfaceVariant,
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
