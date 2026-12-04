package com.madovygabor.maturimate.features.learning.presentation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import com.madovygabor.maturimate.core.presentation.theme.focusRing
import com.madovygabor.maturimate.core.presentation.theme.layout
import com.madovygabor.maturimate.core.presentation.theme.spacing
import com.madovygabor.maturimate.core.presentation.uiComponents.AppDelayedSpinner
import com.madovygabor.maturimate.core.presentation.uiComponents.AppLoadError
import com.madovygabor.maturimate.features.learning.domain.TopicSearchHit
import com.madovygabor.maturimate.features.learning.domain.model.PathStep
import com.madovygabor.maturimate.features.learning.domain.model.StepKind
import com.madovygabor.maturimate.features.learning.domain.model.StepState
import com.madovygabor.maturimate.features.learning.domain.model.TopicLevel
import com.madovygabor.maturimate.features.learning.domain.model.TopicSummary
import com.madovygabor.maturimate.features.userProfile.domain.CatalogSubject
import com.madovygabor.maturimate.features.userProfile.presentation.label
import maturimate.shared.generated.resources.Res
import maturimate.shared.generated.resources.common_back
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/**
 * The topics below a topic, or the path of a leaf topic. [subject] is the subject
 * the user opened; its name is used as the fallback back-row label when there is no parent topic.
 */
@Composable
fun TopicScreen(
    topicId: Long,
    subject: CatalogSubject?,
    onBack: () -> Unit,
    onTopicClick: (TopicSummary) -> Unit,
    onLessonClick: (Long) -> Unit,
    onTestClick: (Long) -> Unit,
    /** The sign-up step of a guest opens the account screen. */
    onSignUp: () -> Unit = {},
    onSearchHitClick: (TopicSearchHit) -> Unit = {},
    /**
     * True under the part switcher of the wide two-pane tab: the switcher already names the subject and the part and
     * holds the search, so the screen shows only the topics.
     */
    embedded: Boolean = false,
    viewModel: TopicViewModel = koinViewModel(key = TopicTarget.Topic(topicId).toString()) {
        parametersOf(TopicTarget.Topic(topicId))
    },
) {
    // read again whenever the screen comes back, so progress made deeper in shows here
    LaunchedEffect(Unit) { viewModel.refresh() }
    val state by viewModel.state.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val searchHits by viewModel.searchHits.collectAsState()
    TopicContent(
        state = state,
        subjectName = subject?.let { stringResource(it.label) },
        onBack = {
            viewModel.dismissNotice()
            onBack()
        },
        onTopicClick = {
            viewModel.dismissNotice()
            onTopicClick(it)
        },
        onStepClick = { step ->
            when {
                step.state == StepState.TODO -> viewModel.onLockedStepClicked()
                step.state == StepState.SIGN_UP -> { viewModel.dismissNotice(); onSignUp() }
                step.kind == StepKind.LESSON -> { viewModel.dismissNotice(); onLessonClick(step.unit.id) }
                else -> { viewModel.dismissNotice(); onTestClick(step.unit.id) }
            }
        },
        onRetry = viewModel::refresh,
        searchQuery = searchQuery,
        searchHits = searchHits,
        onSearchQueryChange = viewModel::onSearchQueryChange,
        onSearchHitClick = {
            viewModel.dismissNotice()
            onSearchHitClick(it)
        },
        embedded = embedded,
    )
}

@Composable
fun TopicContent(
    state: TopicUiState,
    subjectName: String?,
    onBack: () -> Unit,
    onTopicClick: (TopicSummary) -> Unit,
    onStepClick: (PathStep) -> Unit,
    onRetry: () -> Unit,
    searchQuery: String = "",
    searchHits: List<TopicSearchHit> = emptyList(),
    onSearchQueryChange: (String) -> Unit = {},
    onSearchHitClick: (TopicSearchHit) -> Unit = {},
    embedded: Boolean = false,
) {
    when (state) {
        TopicUiState.Loading -> TopicLoadingState(subjectName = subjectName, onBack = onBack, showBackRow = !embedded)
        TopicUiState.Failed -> TopicFailedState(subjectName = subjectName, onBack = onBack, onRetry = onRetry, showBackRow = !embedded)
        is TopicUiState.Ready -> when (val level = state.level) {
            is TopicLevel.Branch -> TopicBranchScreen(
                level = level,
                subjectName = subjectName,
                onBack = onBack,
                onTopicClick = onTopicClick,
                searchQuery = searchQuery,
                searchHits = searchHits,
                onSearchQueryChange = onSearchQueryChange,
                onSearchHitClick = onSearchHitClick,
                embedded = embedded,
            )
            is TopicLevel.Path -> TopicPathScreen(
                level = level,
                subjectName = subjectName,
                onBack = onBack,
                onStepClick = onStepClick,
                showBackRow = !embedded,
            )
        }
    }
}

@Composable
internal fun TopicLoadingState(subjectName: String?, onBack: () -> Unit, showBackRow: Boolean = true) {
    val spacing = MaterialTheme.spacing
    val layout = MaterialTheme.layout
    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(Modifier.widthIn(max = layout.contentMaxWidth).fillMaxWidth().padding(spacing.space4)) {
            if (showBackRow) TopicBackRow(label = subjectName, onBack = onBack)
            AppDelayedSpinner(Modifier.fillMaxWidth().padding(vertical = spacing.space6))
        }
    }
}

@Composable
internal fun TopicFailedState(
    subjectName: String?,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    showBackRow: Boolean = true,
) {
    val spacing = MaterialTheme.spacing
    val layout = MaterialTheme.layout
    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(Modifier.widthIn(max = layout.contentMaxWidth).fillMaxWidth().padding(spacing.space4)) {
            if (showBackRow) TopicBackRow(label = subjectName, onBack = onBack)
            AppLoadError(onRetry)
        }
    }
}

@Composable
internal fun TopicBackRow(label: String?, onBack: () -> Unit) {
    val layout = MaterialTheme.layout
    val spacing = MaterialTheme.spacing
    Row(
        modifier = Modifier
            .heightIn(min = layout.touchTarget)
            .focusRing(MaterialTheme.shapes.small)
            .clip(MaterialTheme.shapes.small)
            .clickable(role = Role.Button, onClick = onBack)
            .padding(horizontal = spacing.space2),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing.space2),
    ) {
        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(Res.string.common_back))
        if (label != null) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
