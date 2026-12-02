package com.madovygabor.maturimate.features.learning.presentation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.madovygabor.maturimate.core.presentation.theme.focusRing
import com.madovygabor.maturimate.core.presentation.theme.layout
import com.madovygabor.maturimate.core.presentation.theme.spacing
import com.madovygabor.maturimate.core.presentation.uiComponents.AppTag
import com.madovygabor.maturimate.core.presentation.uiComponents.AppTextField
import com.madovygabor.maturimate.features.learning.domain.TopicSearch
import com.madovygabor.maturimate.features.learning.domain.TopicSearchHit
import maturimate.shared.generated.resources.Res
import maturimate.shared.generated.resources.learning_search_clear
import maturimate.shared.generated.resources.learning_search_empty
import maturimate.shared.generated.resources.learning_search_placeholder
import org.jetbrains.compose.resources.stringResource

/**
 * Compact accent-insensitive search field with up to 3 topic/tag results directly underneath.
 */
@Composable
internal fun TopicSearchSection(
    query: String,
    hits: List<TopicSearchHit>,
    onQueryChange: (String) -> Unit,
    onHitClick: (TopicSearchHit) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = MaterialTheme.spacing
    val colors = MaterialTheme.colorScheme
    val layout = MaterialTheme.layout
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(spacing.space2)) {
        AppTextField(
            value = query,
            onValueChange = onQueryChange,
            label = null,
            placeholder = stringResource(Res.string.learning_search_placeholder),
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            trailingAction = if (query.isNotEmpty()) {
                {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(Icons.Rounded.Close, contentDescription = stringResource(Res.string.learning_search_clear))
                    }
                }
            } else {
                null
            },
        )
        if (query.trim().length >= TopicSearch.MIN_QUERY_LENGTH) {
            if (hits.isEmpty()) {
                Text(
                    stringResource(Res.string.learning_search_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = spacing.space1),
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
                                    Text(hit.title, style = MaterialTheme.typography.titleMedium)
                                    val parent = hit.parentTitle
                                    if (parent != null || hit.matchedTag != null) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(spacing.space2),
                                        ) {
                                            if (parent != null) {
                                                Text(parent, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                                            }
                                            hit.matchedTag?.let { AppTag(it) }
                                        }
                                    }
                                }
                                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null)
                            }
                        }
                    }
                }
            }
        }
    }
}
