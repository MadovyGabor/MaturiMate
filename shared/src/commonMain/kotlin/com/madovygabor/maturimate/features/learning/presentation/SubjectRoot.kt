package com.madovygabor.maturimate.features.learning.presentation

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import com.madovygabor.maturimate.features.learning.domain.TopicSearchHit
import com.madovygabor.maturimate.features.userProfile.domain.CatalogSubject

/**
 * The part of a subject to show at its root: the first valid one of the part on the back stack ([stackPart]), the
 * part the student chose last ([remembered]), the first loaded part and, before the parts are loaded, the first part
 * the subject list knows ([firstPartId]). Once the parts of [subjectId] are loaded, an id that is no longer among them
 * is skipped. Null when nothing is known, or when the loaded subject has no parts.
 */
internal fun selectedPartId(
    subjectId: Long,
    stackPart: Long?,
    remembered: Long?,
    chromeState: SubjectPartsChromeState,
    firstPartId: Long?,
): Long? {
    val loaded = chromeState.subjectId == subjectId && chromeState.loaded
    if (!loaded) return stackPart ?: remembered ?: firstPartId
    val ids = chromeState.parts.map { it.topic.id }
    return listOfNotNull(stackPart, remembered).firstOrNull { it in ids } ?: ids.firstOrNull()
}

/**
 * The route of a subject (`Parts(subjectId)`), which draws what fits the width. Narrow: the parts to choose from.
 * Wide: the part tabs with the search, and below them the topics of the selected part. The choice is made by
 * [LocalInTwoPane], the same flag the scene sets, so the scene and this root can never disagree and no back stack
 * is ever invalid.
 */
@Composable
internal fun SubjectRoot(
    subjectId: Long,
    selectedPartId: Long?,
    chromeState: SubjectPartsChromeState,
    searchQuery: String,
    searchHits: List<TopicSearchHit>,
    onRefreshParts: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSwitchPart: (Long) -> Unit,
    onOpenPart: (Long) -> Unit,
    onOpenChild: (partId: Long, childId: Long) -> Unit,
    onSearchHitClick: (TopicSearchHit) -> Unit,
    onBack: () -> Unit,
    onOpenLesson: (Long) -> Unit,
    onOpenTest: (Long) -> Unit,
    onSignUp: () -> Unit,
) {
    val subject = CatalogSubject.byId(subjectId)
    if (!LocalInTwoPane.current) {
        SubjectPartsScreen(
            subjectId = subjectId,
            subject = subject,
            onBack = onBack,
            onPartClick = { onOpenPart(it.topic.id) },
        )
        return
    }

    val ownState = chromeState.takeIf { it.subjectId == subjectId }
    when {
        selectedPartId != null -> {
            LaunchedEffect(Unit) { onRefreshParts() }
            Column {
                SubjectPartChrome(
                    subject = subject,
                    parts = ownState?.parts.orEmpty(),
                    selectedPartId = selectedPartId,
                    onSelectPart = { if (it != selectedPartId) onSwitchPart(it) },
                    searchQuery = searchQuery,
                    searchHits = searchHits,
                    onSearchQueryChange = onSearchQueryChange,
                    onSearchHitClick = onSearchHitClick,
                )
                // a fresh screen per part: its state and view model belong to that part
                key(selectedPartId) {
                    TopicScreen(
                        topicId = selectedPartId,
                        subject = subject,
                        onBack = onBack,
                        onTopicClick = { onOpenChild(selectedPartId, it.topic.id) },
                        onLessonClick = onOpenLesson,
                        onTestClick = onOpenTest,
                        onSignUp = onSignUp,
                        onSearchHitClick = onSearchHitClick,
                        embedded = true,
                    )
                }
            }
        }
        // the parts are not read yet and none is known
        ownState?.loaded != true -> TopicLoadingState(
            subjectName = null,
            onBack = onBack,
            showBackRow = false,
        )
        // loaded but empty, or the read failed: the parts screen shows the empty or the error state
        else -> SubjectPartsScreen(
            subjectId = subjectId,
            subject = subject,
            onBack = onBack,
            onPartClick = { onOpenPart(it.topic.id) },
            showBackRow = false,
        )
    }
}
