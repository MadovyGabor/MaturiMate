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

private val longMapSaver = Saver<Map<Long, Long>, String>(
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
 * route's screen on the right, with the part switcher above the topics of a big part. The back stack is the same in
 * both layouts, so a change of width keeps every screen, its state and its place.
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
    val chromeState by chromeViewModel.state.collectAsState()
    val leafPartIds = remember(chromeState, activeSubjectId) {
        if (chromeState.subjectId != activeSubjectId) emptySet()
        else chromeState.parts.filter { it.childTopics == 0 }.map { it.topic.id }.toSet()
    }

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

    /** Opens [subjectId] at its last chosen part (or its first one): the wide layout's way into a subject. */
    fun openSubjectAtPart(subjectId: Long) {
        val firstPartId = activeCards.firstOrNull { it.subject.id == subjectId }?.progress?.firstPartId
        val partId = lastPartBySubject[subjectId] ?: firstPartId
        replaceFrom(1, listOfNotNull(Route.Main.Subject.Parts(subjectId), partId?.let(Route.Main.Subject::Topic)))
    }

    fun openPart(subjectId: Long, partId: Long) {
        rememberPart(subjectId, partId)
        backStack.add(Route.Main.Subject.Topic(partId))
    }

    /** The part switcher: the chosen part takes the place of the shown one, so Back never walks through siblings. */
    fun switchPart(subjectId: Long, partId: Long) {
        rememberPart(subjectId, partId)
        replaceFrom(2, listOf(Route.Main.Subject.Topic(partId)))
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

    // A remembered part that is gone after a content update gives way to the first part of the subject.
    LaunchedEffect(chromeState, activeSubjectId) {
        val state = chromeState
        if (!state.loaded || state.subjectId != activeSubjectId || state.parts.isEmpty()) return@LaunchedEffect
        val shownPart = backStack.getOrNull(2) as? Route.Main.Subject.Topic ?: return@LaunchedEffect
        if (state.parts.none { it.topic.id == shownPart.topicId }) {
            lastPartBySubject = lastPartBySubject - (state.subjectId ?: return@LaunchedEffect)
            replaceFrom(2, listOf(Route.Main.Subject.Topic(state.parts.first().topic.id)))
        }
    }

    val chrome: @Composable (Long, Long) -> Unit = remember {
        { subjectId, partId ->
            LaunchedEffect(Unit) { chromeViewModel.refresh() }
            val state by chromeViewModel.state.collectAsState()
            val searchQuery by chromeViewModel.searchQuery.collectAsState()
            val searchHits by chromeViewModel.searchHits.collectAsState()
            SubjectPartChrome(
                subject = CatalogSubject.byId(subjectId),
                parts = if (state.subjectId == subjectId) state.parts else emptyList(),
                selectedPartId = partId,
                onSelectPart = { if (it != partId) switchPart(subjectId, it) },
                searchQuery = searchQuery,
                searchHits = searchHits,
                onSearchQueryChange = chromeViewModel::onSearchQueryChange,
                onSearchHitClick = ::openSearchHit,
            )
        }
    }
    val motion = remember { TwoPaneMotion() }
    val transitions = rememberNavTransitions()

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val twoPane = maxWidth >= MaterialTheme.layout.breakpointExpanded
        val strategy = remember(twoPane, leafPartIds) {
            LearningTwoPaneSceneStrategy(twoPane, leafPartIds, chrome, motion)
        }

        // On a wide screen the subjects sit on the left: the first subject opens on the right once it is known.
        val onlySubjects = backStack.size == 1
        LaunchedEffect(twoPane, onlySubjects, activeCards) {
            val first = activeCards.firstOrNull() ?: return@LaunchedEffect
            if (twoPane && backStack.size == 1) openSubjectAtPart(first.subject.id)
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
                                else -> openSubjectAtPart(subject.id)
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
                    SubjectPartsScreen(
                        subjectId = route.subjectId,
                        subject = CatalogSubject.byId(route.subjectId),
                        onBack = ::pop,
                        onPartClick = { openPart(route.subjectId, it.topic.id) },
                        showBackRow = !LocalInTwoPane.current,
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
                        embedded = LocalUnderPartChrome.current,
                    )
                }
            },
        )
    }
}
