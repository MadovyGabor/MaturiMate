package com.madovygabor.maturimate.features.learning.presentation

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import com.madovygabor.maturimate.core.presentation.theme.extendedColors
import com.madovygabor.maturimate.core.presentation.theme.focusRing
import com.madovygabor.maturimate.core.presentation.theme.layout
import com.madovygabor.maturimate.core.presentation.theme.motion
import com.madovygabor.maturimate.core.presentation.theme.spacing
import com.madovygabor.maturimate.features.learning.domain.TopicSearchHit
import com.madovygabor.maturimate.features.learning.domain.model.TopicSummary
import com.madovygabor.maturimate.features.userProfile.domain.CatalogSubject
import maturimate.shared.generated.resources.Res
import maturimate.shared.generated.resources.learning_ring_description
import maturimate.shared.generated.resources.learning_search_open
import org.jetbrains.compose.resources.stringResource

/**
 * The chrome of the wide subjects tab above the topics of a big part: the part tabs with an icon-only search button at the
 * right on one row (the subject is named by the list on the left) (`Nyelvtan 1/392` / `Irodalom 0/128`). It is drawn by the wide subject root (`SubjectRoot`): choosing another
 * part changes the remembered part and the topics below the tabs (see `LearningNavigation`).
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

    // the band is as wide as the right pane and has the surface of the subjects pane on the left
    Box(
        modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainerLow),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = layout.contentMaxWidth * 2)
                .fillMaxWidth()
                .padding(start = spacing.space6, top = spacing.space4, end = spacing.space6),
        ) {
            // the tabs are the header: the subject is already named by the list on the left
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(spacing.space3),
            ) {
                // with many parts the tabs scroll sideways; the search button stays at the right
                Box(Modifier.weight(1f)) {
                    if (parts.size > 1) {
                        PartTabs(parts = parts, selectedPartId = selectedPartId, onSelectPart = onSelectPart)
                    }
                }
                SearchIconButton(onClick = { searchOpen = true })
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

/** The search of the subject as an icon at the right of the title; it opens the same spotlight as on the phone. */
@Composable
private fun SearchIconButton(onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val layout = MaterialTheme.layout
    Surface(
        onClick = onClick,
        modifier = Modifier.size(layout.touchTarget).focusRing(MaterialTheme.shapes.medium),
        shape = MaterialTheme.shapes.medium,
        color = colors.surfaceContainerLow,
        contentColor = colors.onSurfaceVariant,
        border = BorderStroke(layout.borderThin, colors.outlineVariant),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.Search, contentDescription = stringResource(Res.string.learning_search_open))
        }
    }
}

/** The parts of the subject as tabs: the name with its progress as text, the shown one underlined in gold. */
@Composable
private fun PartTabs(
    parts: List<TopicSummary>,
    selectedPartId: Long?,
    onSelectPart: (Long) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.space3),
    ) {
        parts.forEach { part ->
            PartTab(part = part, selected = part.topic.id == selectedPartId, onClick = { onSelectPart(part.topic.id) })
        }
    }
}

@Composable
private fun PartTab(
    part: TopicSummary,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val spacing = MaterialTheme.spacing
    val layout = MaterialTheme.layout
    val motion = MaterialTheme.motion
    val interactionSource = remember { MutableInteractionSource() }
    val hovered by interactionSource.collectIsHoveredAsState()
    val containerColor by animateColorAsState(
        targetValue = if (hovered && !selected) colors.surfaceContainer else Color.Transparent,
        animationSpec = motion.spec(motion.durationShort),
        label = "partTabColor",
    )
    val underlineColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.extendedColors.brandGold else Color.Transparent,
        animationSpec = motion.spec(motion.durationShort),
        label = "partTabUnderline",
    )
    val contentColor = colors.onBackground
    val stepDescription = stringResource(Res.string.learning_ring_description, part.steps.done, part.steps.total)

    Surface(
        onClick = onClick,
        modifier = Modifier
            .semantics {
                role = Role.Tab
                this.selected = selected
            }
            .focusRing(MaterialTheme.shapes.small),
        shape = MaterialTheme.shapes.small,
        color = containerColor,
        contentColor = contentColor,
        interactionSource = interactionSource,
    ) {
        // the underline is as wide as the tab, not as wide as the row
        Column(Modifier.width(IntrinsicSize.Max)) {
            Box(
                modifier = Modifier
                    .heightIn(min = layout.touchTarget + spacing.space2)
                    .padding(horizontal = spacing.space4, vertical = spacing.space2),
                contentAlignment = Alignment.CenterStart,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(spacing.space2)) {
                    Text(
                        part.topic.title,
                        modifier = Modifier.alignByBaseline(),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                    )
                    // the progress is always text, not only the underline colour; it shares the baseline of the name
                    Text(
                        "${part.steps.done}/${part.steps.total}",
                        modifier = Modifier.alignByBaseline().clearAndSetSemantics { contentDescription = stepDescription },
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.onSurfaceVariant,
                    )
                }
            }
            Box(Modifier.fillMaxWidth().height(layout.borderThick).background(underlineColor))
        }
    }
}
