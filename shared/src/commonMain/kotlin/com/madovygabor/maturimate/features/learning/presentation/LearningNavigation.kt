package com.madovygabor.maturimate.features.learning.presentation

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import androidx.savedstate.serialization.SavedStateConfiguration
import com.madovygabor.maturimate.core.presentation.navigation.Route
import com.madovygabor.maturimate.core.presentation.navigation.rememberNavTransitions
import com.madovygabor.maturimate.core.presentation.theme.layout
import com.madovygabor.maturimate.features.learning.domain.TopicSearchHit
import com.madovygabor.maturimate.features.userProfile.domain.CatalogSubject
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic
import org.koin.compose.viewmodel.koinViewModel

/**
 * Where to open the subjects tab: the subject and the topics from the big part down to the one that holds the
 * step, so the back stack is built as if the student had walked there.
 */
data class LearningDeepLink(val subjectId: Long, val topicIds: List<Long>)

internal fun deepLinkRoutes(deepLink: LearningDeepLink?): Array<NavKey> =
    if (deepLink == null) {
        arrayOf(Route.Main.Subject.Selection)
    } else {
        buildList<NavKey> {
            add(Route.Main.Subject.Selection)
            add(Route.Main.Subject.Parts(deepLink.subjectId))
            deepLink.topicIds.forEach { add(Route.Main.Subject.Topic(it)) }
        }.toTypedArray()
    }

private val learningSavedState = SavedStateConfiguration {
    serializersModule = SerializersModule {
        polymorphic(NavKey::class) {
            subclass(Route.Main.Subject.Selection::class, Route.Main.Subject.Selection.serializer())
            subclass(Route.Main.Subject.Parts::class, Route.Main.Subject.Parts.serializer())
            subclass(Route.Main.Subject.Topic::class, Route.Main.Subject.Topic.serializer())
        }
    }
}

private val fractionMapSaver = Saver<Map<Long, Float>, String>(
    save = { map -> map.entries.joinToString(",") { "${it.key}:${it.value}" } },
    restore = { raw ->
        raw.split(",").mapNotNull { entry ->
            val parts = entry.split(":")
            val id = parts.getOrNull(0)?.toLongOrNull()
            val fraction = parts.getOrNull(1)?.toFloatOrNull()
            if (id != null && fraction != null) id to fraction else null
        }.toMap()
    },
)

internal val longMapSaver = Saver<Map<Long, Long>, String>(
    save = { map -> map.entries.joinToString(",") { "${it.key}:${it.value}" } },
    restore = { raw ->
        raw.split(",").mapNotNull { entry ->
            val parts = entry.split(":")
            val key = parts.getOrNull(0)?.toLongOrNull()
            val value = parts.getOrNull(1)?.toLongOrNull()
            if (key != null && value != null) key to value else null
        }.toMap()
    },
)

/**
 * The navigation of the subjects tab: the subjects, the parts of a subject, and then the topics level by
 * level down to the path of a topic. Its own back stack lives inside the tab.
 *
 * At least `breakpoint-expanded` wide, [LearningTwoPaneSceneStrategy] shows the subjects on the left and the top
 * route's screen on the right. The `Parts(subjectId)` route is the subject root ([SubjectRoot]): narrow it is the list
 * of parts, wide it is the part tabs with the topics of the selected part. The back stack is never rewritten on a
 * resize, so a change of width keeps every screen, its state and its place.
 */
@Composable
fun LearningNavigation(
    onOpenLesson: (Long) -> Unit,
    onOpenTest: (Long) -> Unit,
    onSignUp: () -> Unit = {},
    deepLink: LearningDeepLink? = null,
    onDeepLinkHandled: () -> Unit = {},
    chromeViewModel: SubjectPartsChromeViewModel = koinViewModel(),
) {
    // Seed initial back stack synchronously so opening via a deep link never flashes SubjectListScreen for one frame.
    val backStack = rememberNavBackStack(learningSavedState, *deepLinkRoutes(deepLink))
    // Saveable map of last shown fractions so returning to SubjectListScreen animates only actual progress gains.
    var subjectFractions by rememberSaveable(stateSaver = fractionMapSaver) { mutableStateOf(emptyMap()) }
    // The big part last chosen in each subject, so the part switcher opens a subject where the student left it.
    var lastPartBySubject by rememberSaveable(stateSaver = longMapSaver) { mutableStateOf(emptyMap()) }
    // The subjects with content, as the subject list last read them (the first one opens on a wide screen).
    var activeCards by remember { mutableStateOf(emptyList<SubjectCard>()) }

    val activeSubjectId = (backStack.getOrNull(1) as? Route.Main.Subject.Parts)?.subjectId
    // the big part on the back stack (index 2); a topic there is always a big part
    val stackPartId = (backStack.getOrNull(2) as? Route.Main.Subject.Topic)?.topicId
    val chromeState by chromeViewModel.state.collectAsState()
    val searchQuery by chromeViewModel.searchQuery.collectAsState()
    val searchHits by chromeViewModel.searchHits.collectAsState()

    fun pop() {
        if (backStack.size > 1) backStack.removeLastOrNull()
    }

    /** Keeps the first [size] routes of the back stack and adds [tail] after them. */
    fun replaceFrom(size: Int, tail: List<NavKey>) {
        while (backStack.size > size) backStack.removeAt(backStack.lastIndex)
        backStack.addAll(tail)
    }

    fun rememberPart(subjectId: Long, partId: Long) {
        lastPartBySubject = lastPartBySubject + (subjectId to partId)
    }

    /** The narrow chooser: a part opens as its own level. */
    fun openPart(subjectId: Long, partId: Long) {
        rememberPart(subjectId, partId)
        backStack.add(Route.Main.Subject.Topic(partId))
    }

    /**
     * The tabs of the wide subject root: the chosen part is only remembered. If the stack holds the shown part, that
     * route is dropped, so the root shows the chosen one; Back never walks through siblings.
     */
    fun switchPart(subjectId: Long, partId: Long) {
        rememberPart(subjectId, partId)
        if (backStack.size == 3 && backStack[2] is Route.Main.Subject.Topic) replaceFrom(2, emptyList())
    }

    /** A topic below the part of the wide root: the part goes on the stack too, so narrow has part grid and chooser. */
    fun openFromRoot(subjectId: Long, partId: Long, childId: Long) {
        rememberPart(subjectId, partId)
        replaceFrom(2, listOf(Route.Main.Subject.Topic(partId), Route.Main.Subject.Topic(childId)))
    }

    fun openSearchHit(hit: TopicSearchHit) {
        hit.topicIds.firstOrNull()?.let { rememberPart(hit.subjectId, it) }
        backStack.clear()
        backStack.addAll(deepLinkRoutes(LearningDeepLink(hit.subjectId, hit.topicIds)))
    }

    LaunchedEffect(deepLink) {
        if (deepLink == null) return@LaunchedEffect
        deepLink.topicIds.firstOrNull()?.let { rememberPart(deepLink.subjectId, it) }
        val target = deepLinkRoutes(deepLink).toList()
        if (backStack.toList() != target) {
            backStack.clear()
            backStack.addAll(target)
        }
        onDeepLinkHandled()
    }

    LaunchedEffect(activeSubjectId) { activeSubjectId?.let(chromeViewModel::show) }

    // A part that is gone after a content update (remembered or on the stack) gives way to the first part.
    val rememberedPartId = activeSubjectId?.let { lastPartBySubject[it] }
    LaunchedEffect(chromeState, activeSubjectId, stackPartId, rememberedPartId) {
        val subjectId = activeSubjectId ?: return@LaunchedEffect
        if (!chromeState.loaded || chromeState.subjectId != subjectId || chromeState.parts.isEmpty()) return@LaunchedEffect
        val ids = chromeState.parts.map { it.topic.id }
        val remembered = lastPartBySubject[subjectId]
        val rememberedGone = remembered != null && remembered !in ids
        val stackGone = stackPartId != null && stackPartId !in ids
        if (rememberedGone) lastPartBySubject = lastPartBySubject - subjectId
        if (stackGone) replaceFrom(2, emptyList())
    }

    val motion = remember { TwoPaneMotion() }
    val transitions = rememberNavTransitions()

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val twoPane = maxWidth >= MaterialTheme.layout.breakpointExpanded
        val strategy = remember(twoPane) { LearningTwoPaneSceneStrategy(twoPane, motion) }

        // On a wide screen the subjects sit on the left: the first subject opens on the right once it is known.
        val onlySubjects = backStack.size == 1
        LaunchedEffect(twoPane, onlySubjects, activeCards) {
            val first = activeCards.firstOrNull() ?: return@LaunchedEffect
            if (twoPane && backStack.size == 1) backStack.add(Route.Main.Subject.Parts(first.subject.id))
        }

        NavDisplay(
            backStack = backStack,
            onBack = ::pop,
            sceneStrategies = listOf(strategy),
            transitionSpec = learningTransition(motion, transitions.forward()),
            popTransitionSpec = learningTransition(motion, transitions.back()),
            predictivePopTransitionSpec = { edge ->
                learningTransition(motion) { transitions.predictiveBack<NavKey>()(this, edge) }(this)
            },
            entryDecorators = listOf(
                rememberSaveableStateHolderNavEntryDecorator(),
                rememberViewModelStoreNavEntryDecorator(),
            ),
            entryProvider = entryProvider {
                entry<Route.Main.Subject.Selection>(metadata = learningRouteMetadata(Route.Main.Subject.Selection)) {
                    val inTwoPane = LocalInTwoPane.current
                    SubjectListScreen(
                        onSubjectClick = { subject ->
                            when {
                                !twoPane -> backStack.add(Route.Main.Subject.Parts(subject.id))
                                // the open subject again: back up to its part
                                subject.id == activeSubjectId -> if (backStack.size > 3) replaceFrom(3, emptyList())
                                else -> replaceFrom(1, listOf(Route.Main.Subject.Parts(subject.id)))
                            }
                        },
                        sidebar = inTwoPane,
                        selectedSubjectId = if (inTwoPane) activeSubjectId else null,
                        onCardsLoaded = { cards -> activeCards = cards.filter { it.progress != null } },
                        previousFractions = subjectFractions,
                        onFractionsShown = { subjectFractions = it },
                    )
                }
                entry<Route.Main.Subject.Parts>(metadata = { learningRouteMetadata(it) }) { route ->
                    SubjectRoot(
                        subjectId = route.subjectId,
                        selectedPartId = selectedPartId(
                            subjectId = route.subjectId,
                            stackPart = stackPartId,
                            remembered = lastPartBySubject[route.subjectId],
                            chromeState = chromeState,
                            firstPartId = activeCards.firstOrNull { it.subject.id == route.subjectId }?.progress?.firstPartId,
                        ),
                        chromeState = chromeState,
                        searchQuery = searchQuery,
                        searchHits = searchHits,
                        onRefreshParts = chromeViewModel::refresh,
                        onSearchQueryChange = chromeViewModel::onSearchQueryChange,
                        onSwitchPart = { switchPart(route.subjectId, it) },
                        onOpenPart = { openPart(route.subjectId, it) },
                        onOpenChild = { part, child -> openFromRoot(route.subjectId, part, child) },
                        onSearchHitClick = ::openSearchHit,
                        onBack = ::pop,
                        onOpenLesson = onOpenLesson,
                        onOpenTest = onOpenTest,
                        onSignUp = onSignUp,
                    )
                }
                entry<Route.Main.Subject.Topic>(metadata = { learningRouteMetadata(it) }) { route ->
                    TopicScreen(
                        topicId = route.topicId,
                        subject = activeSubjectId?.let(CatalogSubject::byId),
                        onBack = ::pop,
                        onTopicClick = { backStack.add(Route.Main.Subject.Topic(it.topic.id)) },
                        onLessonClick = onOpenLesson,
                        onTestClick = onOpenTest,
                        onSignUp = onSignUp,
                        onSearchHitClick = ::openSearchHit,
                    )
                }
            },
        )
    }
}
