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
 * part switcher of the wide subjects tab: without the back row, the title, the hint and the search button, which the
 * switcher above already shows.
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
        val columns = if (maxWidth >= layout.breakpointMedium) 2 else 1
        val branchListState = rememberLazyListState()
        val showSearch = !embedded && level.topics.isNotEmpty()
        var searchOpen by rememberSaveable(level.title) { mutableStateOf(false) }
        LazyColumn(
            state = branchListState,
            modifier = Modifier.widthIn(max = layout.contentMaxWidth * 2).fillMaxWidth(),
            contentPadding = PaddingValues(
                start = spacing.space4,
                top = spacing.space4,
                end = spacing.space4,
                bottom = if (showSearch) layout.touchTarget + spacing.space8 else spacing.space4,
            ),
            verticalArrangement = Arrangement.spacedBy(spacing.space3),
        ) {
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
                        itemSpacing = spacing.space3,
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
                            itemSpacing = spacing.space3,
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
        val rows = topics.chunked(2)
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
                if (pair.size == 1) Spacer(Modifier.weight(1f))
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
        // the topics inside a part omit the description on phones to stay crisp and scannable
        subtitle = if (compact) null else summary.topic.description,
        meta = when {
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
