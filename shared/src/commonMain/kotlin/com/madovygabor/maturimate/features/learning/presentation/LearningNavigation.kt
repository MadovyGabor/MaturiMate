package com.madovygabor.maturimate.features.learning.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import androidx.savedstate.serialization.SavedStateConfiguration
import com.madovygabor.maturimate.core.presentation.navigation.Route
import com.madovygabor.maturimate.core.presentation.navigation.rememberNavTransitions
import com.madovygabor.maturimate.features.learning.domain.TopicSearchHit
import com.madovygabor.maturimate.features.userProfile.domain.CatalogSubject
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic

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

/**
 * The navigation of the subjects tab: the subjects, the parts of a subject, and then the topics level by
 * level down to the path of a topic. Its own back stack lives inside the tab.
 */
@Composable
fun LearningNavigation(
    onOpenLesson: (Long) -> Unit,
    onOpenTest: (Long) -> Unit,
    onSignUp: () -> Unit = {},
    deepLink: LearningDeepLink? = null,
    onDeepLinkHandled: () -> Unit = {},
) {
    // Seed initial back stack synchronously so opening via a deep link never flashes SubjectListScreen for one frame.
    val backStack = rememberNavBackStack(learningSavedState, *deepLinkRoutes(deepLink))
    // Saveable id of the opened subject so tab switches and process recreation preserve the top label.
    var openedSubjectId by rememberSaveable { mutableStateOf(deepLink?.subjectId) }

    fun pop() {
        if (backStack.size > 1) backStack.removeLastOrNull()
    }

    fun openSearchHit(hit: TopicSearchHit) {
        openedSubjectId = hit.subjectId
        backStack.clear()
        backStack.addAll(deepLinkRoutes(LearningDeepLink(hit.subjectId, hit.topicIds)))
    }

    LaunchedEffect(deepLink) {
        if (deepLink == null) return@LaunchedEffect
        openedSubjectId = deepLink.subjectId
        val target = deepLinkRoutes(deepLink).toList()
        if (backStack.toList() != target) {
            backStack.clear()
            backStack.addAll(target)
        }
        onDeepLinkHandled()
    }

    val transitions = rememberNavTransitions()
    NavDisplay(
        backStack = backStack,
        onBack = ::pop,
        transitionSpec = transitions.forward(),
        popTransitionSpec = transitions.back(),
        predictivePopTransitionSpec = transitions.predictiveBack(),
        entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(),
            rememberViewModelStoreNavEntryDecorator(),
        ),
        entryProvider = entryProvider {
            entry<Route.Main.Subject.Selection> {
                SubjectListScreen(
                    onSubjectClick = { subject ->
                        openedSubjectId = subject.id
                        backStack.add(Route.Main.Subject.Parts(subject.id))
                    },
                    onSearchHitClick = ::openSearchHit,
                )
            }
            entry<Route.Main.Subject.Parts> { route ->
                TopicScreen(
                    target = TopicTarget.SubjectParts(route.subjectId),
                    subject = openedSubjectId?.let(CatalogSubject::byId) ?: CatalogSubject.byId(route.subjectId),
                    onBack = ::pop,
                    onTopicClick = { backStack.add(Route.Main.Subject.Topic(it.topic.id)) },
                    onLessonClick = onOpenLesson,
                    onTestClick = onOpenTest,
                    onSignUp = onSignUp,
                    onSearchHitClick = ::openSearchHit,
                )
            }
            entry<Route.Main.Subject.Topic> { route ->
                TopicScreen(
                    target = TopicTarget.Topic(route.topicId),
                    subject = openedSubjectId?.let(CatalogSubject::byId),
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
