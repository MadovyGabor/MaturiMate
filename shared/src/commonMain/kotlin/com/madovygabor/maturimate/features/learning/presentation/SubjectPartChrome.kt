package com.madovygabor.maturimate.features.learning.presentation

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import com.madovygabor.maturimate.core.presentation.theme.extendedColors
import com.madovygabor.maturimate.core.presentation.theme.focusRing
import com.madovygabor.maturimate.core.presentation.theme.layout
import com.madovygabor.maturimate.core.presentation.theme.motion
import com.madovygabor.maturimate.core.presentation.theme.pressScale
import com.madovygabor.maturimate.core.presentation.theme.spacing
import com.madovygabor.maturimate.core.presentation.uiComponents.AppProgressBar
import com.madovygabor.maturimate.features.learning.domain.TopicSearchHit
import com.madovygabor.maturimate.features.learning.domain.model.TopicSummary
import com.madovygabor.maturimate.features.userProfile.domain.CatalogSubject
import com.madovygabor.maturimate.features.userProfile.presentation.label
import maturimate.shared.generated.resources.Res
import maturimate.shared.generated.resources.learning_part_meta
import maturimate.shared.generated.resources.learning_ring_description
import maturimate.shared.generated.resources.learning_search_placeholder
import maturimate.shared.generated.resources.learning_subject_steps
import org.jetbrains.compose.resources.stringResource

/**
 * The chrome of the wide subjects tab above the topics of a big part: the subject's name with a search trigger, and
 * the part switcher (`Nyelvtan` / `Irodalom`). It belongs to the two-pane scene, not to a screen: choosing another
 * part swaps the topic route below it (see `LearningNavigation`).
 */
@Composable
internal fun SubjectPartChrome(
    subject: CatalogSubject?,
    parts: List<TopicSummary>,
    selectedPartId: Long,
    onSelectPart: (Long) -> Unit,
    searchQuery: String,
    searchHits: List<TopicSearchHit>,
    onSearchQueryChange: (String) -> Unit,
    onSearchHitClick: (TopicSearchHit) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = MaterialTheme.spacing
    val layout = MaterialTheme.layout
    var searchOpen by rememberSaveable(subject) { mutableStateOf(false) }

    Box(modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .widthIn(max = layout.contentMaxWidth * 2)
                .fillMaxWidth()
                .padding(start = spacing.space4, top = spacing.space4, end = spacing.space4),
            verticalArrangement = Arrangement.spacedBy(spacing.space4),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(spacing.space3),
            ) {
                Text(
                    subject?.let { stringResource(it.label) }.orEmpty(),
                    modifier = Modifier.weight(1f).semantics { heading() },
                    style = MaterialTheme.typography.headlineMedium,
                )
                SearchTriggerButton(onClick = { searchOpen = true })
            }
            if (parts.size > 1) {
                PartSwitcherBar(parts = parts, selectedPartId = selectedPartId, onSelectPart = onSelectPart)
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }
    }

    if (searchOpen) {
        TopicSearchDialog(
            query = searchQuery,
            hits = searchHits,
            onQueryChange = onSearchQueryChange,
            onHitClick = { hit ->
                searchOpen = false
                onSearchQueryChange("")
                onSearchHitClick(hit)
            },
            onDismiss = {
                searchOpen = false
                onSearchQueryChange("")
            },
        )
    }
}

@Composable
private fun SearchTriggerButton(onClick: () -> Unit) {
    val spacing = MaterialTheme.spacing
    val colors = MaterialTheme.colorScheme
    val layout = MaterialTheme.layout
    Surface(
        onClick = onClick,
        modifier = Modifier
            .heightIn(min = layout.touchTarget)
            .focusRing(MaterialTheme.shapes.medium),
        shape = MaterialTheme.shapes.medium,
        color = colors.surfaceContainerLow,
        contentColor = colors.onSurfaceVariant,
        border = BorderStroke(layout.borderThin, colors.outlineVariant),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = spacing.space3, vertical = spacing.space2),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(spacing.space2),
        ) {
            Icon(Icons.Rounded.Search, contentDescription = null)
            Text(
                stringResource(Res.string.learning_search_placeholder),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@Composable
private fun PartSwitcherBar(
    parts: List<TopicSummary>,
    selectedPartId: Long?,
    onSelectPart: (Long) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val spacing = MaterialTheme.spacing
    val layout = MaterialTheme.layout
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = colors.surfaceContainerLow,
        border = BorderStroke(layout.borderThin, colors.outlineVariant),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Max)
                .padding(spacing.space1),
            horizontalArrangement = Arrangement.spacedBy(spacing.space1),
        ) {
            parts.forEach { part ->
                PartSwitcherSegment(
                    part = part,
                    selected = part.topic.id == selectedPartId,
                    onClick = { onSelectPart(part.topic.id) },
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                )
            }
        }
    }
}

@Composable
private fun PartSwitcherSegment(
    part: TopicSummary,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val spacing = MaterialTheme.spacing
    val layout = MaterialTheme.layout
    val motion = MaterialTheme.motion
    val interactionSource = remember { MutableInteractionSource() }
    val hovered by interactionSource.collectIsHoveredAsState()
    val containerColor by animateColorAsState(
        targetValue = when {
            selected -> colors.primaryContainer
            hovered -> colors.surfaceContainer
            else -> Color.Transparent
        },
        animationSpec = motion.spec(motion.durationShort),
        label = "partSwitcherSegmentColor",
    )
    val contentColor = if (selected) colors.onPrimaryContainer else colors.onBackground
    val secondaryColor = if (selected) colors.onPrimaryContainer else colors.onSurfaceVariant
    val stepDescription = stringResource(Res.string.learning_ring_description, part.steps.done, part.steps.total)

    Surface(
        onClick = onClick,
        modifier = modifier
            .semantics {
                role = Role.Tab
                this.selected = selected
            }
            .pressScale(interactionSource)
            .focusRing(MaterialTheme.shapes.medium),
        shape = MaterialTheme.shapes.medium,
        color = containerColor,
        contentColor = contentColor,
        border = if (selected) BorderStroke(layout.borderThin, colors.primary) else null,
        interactionSource = interactionSource,
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(spacing.space3),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(spacing.space1)) {
                Text(part.topic.title, style = MaterialTheme.typography.titleMedium)
                part.topic.description?.let { desc ->
                    Text(desc, style = MaterialTheme.typography.bodySmall, color = secondaryColor)
                }
                Text(
                    stringResource(Res.string.learning_part_meta, part.childTopics, part.steps.total),
                    style = MaterialTheme.typography.bodySmall,
                    color = secondaryColor,
                )
            }
            Row(
                modifier = Modifier
                    .padding(top = spacing.space2)
                    .clearAndSetSemantics { contentDescription = stepDescription },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(spacing.space2),
            ) {
                Column(Modifier.weight(1f)) {
                    AppProgressBar(
                        fraction = part.steps.fraction,
                        color = MaterialTheme.extendedColors.brandGold,
                    )
                }
                Text(
                    stringResource(Res.string.learning_subject_steps, part.steps.done, part.steps.total),
                    style = MaterialTheme.typography.labelMedium,
                    color = secondaryColor,
                )
            }
        }
    }
}
