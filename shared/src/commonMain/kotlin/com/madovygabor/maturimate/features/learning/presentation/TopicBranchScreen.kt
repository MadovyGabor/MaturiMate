package com.madovygabor.maturimate.features.learning.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import com.madovygabor.maturimate.core.presentation.theme.AppTheme
import com.madovygabor.maturimate.core.presentation.theme.focusRing
import com.madovygabor.maturimate.core.presentation.theme.layout
import com.madovygabor.maturimate.core.presentation.theme.spacing
import com.madovygabor.maturimate.core.presentation.uiComponents.AppProgressCard
import com.madovygabor.maturimate.core.presentation.uiComponents.PlatformVerticalScrollbar
import com.madovygabor.maturimate.core.presentation.uiComponents.RingProgress
import com.madovygabor.maturimate.features.learning.domain.TopicSearchHit
import com.madovygabor.maturimate.features.learning.domain.model.StepCount
import com.madovygabor.maturimate.features.learning.domain.model.Topic
import com.madovygabor.maturimate.features.learning.domain.model.TopicLevel
import com.madovygabor.maturimate.features.learning.domain.model.TopicSummary
import maturimate.shared.generated.resources.Res
import maturimate.shared.generated.resources.learning_part_meta
import maturimate.shared.generated.resources.learning_ring_description
import maturimate.shared.generated.resources.learning_search_open
import maturimate.shared.generated.resources.learning_topic_meta
import maturimate.shared.generated.resources.learning_topics_empty
import maturimate.shared.generated.resources.learning_topics_hint
import org.jetbrains.compose.resources.stringResource

/**
 * Nested topic list inside a subject part or parent topic ([TopicLevel.Branch]). [embedded] is the list under the
 * part switcher of the wide subjects tab: without the back row, the title and the search button, which the
 * switcher above already shows; the hint is the first line of the list (shown once, not in the switcher).
 */
@Composable
internal fun TopicBranchScreen(
    level: TopicLevel.Branch,
    subjectName: String?,
    onBack: () -> Unit,
    onTopicClick: (TopicSummary) -> Unit,
    searchQuery: String = "",
    searchHits: List<TopicSearchHit> = emptyList(),
    onSearchQueryChange: (String) -> Unit = {},
    onSearchHitClick: (TopicSearchHit) -> Unit = {},
    embedded: Boolean = false,
) {
    val spacing = MaterialTheme.spacing
    val layout = MaterialTheme.layout
    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        val columns = when {
            maxWidth >= layout.breakpointThreeColumns -> 3
            maxWidth >= layout.breakpointMedium -> 2
            else -> 1
        }
        val branchListState = rememberLazyListState()
        val showSearch = !embedded && level.topics.isNotEmpty()
        // the wide grid gets more air between its cards than the phone list
        val itemSpacing = if (columns >= 2) spacing.space4 else spacing.space3
        var searchOpen by rememberSaveable(level.title) { mutableStateOf(false) }
        LazyColumn(
            state = branchListState,
            modifier = Modifier.widthIn(max = layout.contentMaxWidth * 2).fillMaxWidth(),
            contentPadding = PaddingValues(
                start = if (embedded) spacing.space6 else spacing.space4,
                top = if (embedded) spacing.space6 else spacing.space4,
                end = if (embedded) spacing.space6 else spacing.space4,
                bottom = if (showSearch) layout.touchTarget + spacing.space8 else if (embedded) spacing.space6 else spacing.space4,
            ),
            verticalArrangement = Arrangement.spacedBy(itemSpacing),
        ) {
            if (embedded && level.topics.isNotEmpty()) {
                // the part switcher above holds the title and the search; the hint sits between it and the grid
                item(key = "hint") {
                    Text(
                        stringResource(Res.string.learning_topics_hint),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (!embedded) {
                item(key = "header") {
                    Column(verticalArrangement = Arrangement.spacedBy(spacing.space1)) {
                        TopicBackRow(label = level.parentTitle ?: subjectName, onBack = onBack)
                        Text(level.title.orEmpty(), style = MaterialTheme.typography.headlineMedium)
                        Text(
                            stringResource(Res.string.learning_topics_hint),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            if (level.topics.isEmpty()) {
                item(key = "empty") {
                    Text(
                        stringResource(Res.string.learning_topics_empty),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                val hasSections = level.topics.any { it.topic.section != null }
                if (!hasSections) {
                    branchTopicItems(
                        topics = level.topics,
                        columns = columns,
                        itemSpacing = itemSpacing,
                        onTopicClick = onTopicClick,
                    )
                } else {
                    val grouped = linkedMapOf<String?, MutableList<TopicSummary>>()
                    level.topics.forEach { grouped.getOrPut(it.topic.section) { mutableListOf() }.add(it) }
                    grouped.forEach { (section, sectionTopics) ->
                        if (section != null) {
                            item(key = "section_$section") {
                                TopicSectionHeader(section)
                            }
                        }
                        branchTopicItems(
                            topics = sectionTopics,
                            columns = columns,
                            itemSpacing = itemSpacing,
                            onTopicClick = onTopicClick,
                        )
                    }
                }
            }
        }
        PlatformVerticalScrollbar(branchListState, Modifier.align(Alignment.CenterEnd).fillMaxHeight())
        if (showSearch) {
            FloatingActionButton(
                onClick = { searchOpen = true },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(spacing.space4)
                    .focusRing(MaterialTheme.shapes.large),
                shape = MaterialTheme.shapes.large,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ) {
                Icon(Icons.Rounded.Search, contentDescription = stringResource(Res.string.learning_search_open))
            }
        }
        if (showSearch && searchOpen) {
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
}

/** Inline section header breaking up long flat topic lists (W2). */
@Composable
private fun TopicSectionHeader(title: String) {
    val spacing = MaterialTheme.spacing
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = spacing.space3, bottom = spacing.space1),
        verticalArrangement = Arrangement.spacedBy(spacing.space2),
    ) {
        Text(
            title.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = colors.onSurfaceVariant,
        )
        HorizontalDivider(color = colors.outlineVariant)
    }
}

private fun LazyListScope.branchTopicItems(
    topics: List<TopicSummary>,
    columns: Int,
    itemSpacing: Dp,
    onTopicClick: (TopicSummary) -> Unit,
) {
    if (columns == 1) {
        items(topics, key = { it.topic.id }) { summary ->
            TopicRow(summary, compact = true, onClick = { onTopicClick(summary) })
        }
    } else {
        val rows = topics.chunked(columns)
        items(rows, key = { it.first().topic.id }) { pair ->
            Row(
                modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(itemSpacing),
            ) {
                pair.forEach { summary ->
                    TopicRow(
                        summary = summary,
                        compact = false,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        onClick = { onTopicClick(summary) },
                    )
                }
                repeat(columns - pair.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

/** A topic of a list: its name, what it is about, what is in it and how far the student has got. */
@Composable
private fun TopicRow(
    summary: TopicSummary,
    compact: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    AppProgressCard(
        title = summary.topic.title,
        modifier = modifier,
        // phones keep the name and the line about what is in it; the wide grid shows the name and a short
        // description, as the ring already says how far the student has got
        subtitle = if (compact) null else summary.topic.description,
        meta = if (!compact) null else when {
            summary.childTopics > 0 -> stringResource(Res.string.learning_part_meta, summary.childTopics, summary.steps.total)
            else -> stringResource(Res.string.learning_topic_meta, summary.lessons, summary.tests)
        },
        progress = null,
        ring = RingProgress(
            done = summary.steps.done,
            total = summary.steps.total,
            description = stringResource(Res.string.learning_ring_description, summary.steps.done, summary.steps.total),
        ),
        onClick = onClick,
        compact = compact,
        raised = !compact,
    )
}

@Composable
private fun TopicBranchPreviewContent() {
    val level = TopicLevel.Branch(
        title = "Irodalom",
        parentTitle = null,
        topics = listOf(
            TopicSummary(
                topic = Topic(1L, 1L, 10L, "Petőfi Sándor", "Költészete és korszakai", 1, section = "XIX. század"),
                lessons = 4,
                steps = StepCount(done = 3, total = 8),
            ),
            TopicSummary(
                topic = Topic(2L, 1L, 10L, "Arany János", "Balladák és epika", 2, section = "XIX. század"),
                lessons = 3,
                steps = StepCount(done = 0, total = 6),
            ),
            TopicSummary(
                topic = Topic(3L, 1L, 10L, "Ady Endre", "Új versek és szimbolizmus", 3, section = "XX. század"),
                lessons = 3,
                steps = StepCount(done = 6, total = 6),
            ),
        ),
    )
    Surface(color = MaterialTheme.colorScheme.background) {
        TopicBranchScreen(
            level = level,
            subjectName = "Magyar nyelv és irodalom",
            onBack = {},
            onTopicClick = {},
        )
    }
}

@Composable
@Preview
private fun TopicBranchLightPreview() {
    AppTheme(darkTheme = false) { TopicBranchPreviewContent() }
}

@Composable
@Preview
private fun TopicBranchDarkPreview() {
    AppTheme(darkTheme = true) { TopicBranchPreviewContent() }
}
