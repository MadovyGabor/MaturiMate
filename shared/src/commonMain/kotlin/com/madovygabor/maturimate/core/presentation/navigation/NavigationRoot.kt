package com.madovygabor.maturimate.core.presentation.navigation

import com.madovygabor.maturimate.features.userProfile.domain.TeachingLanguage
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import com.madovygabor.maturimate.core.presentation.systemBottomPadding
import androidx.compose.runtime.MutableState
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import androidx.savedstate.serialization.SavedStateConfiguration
import com.madovygabor.maturimate.core.presentation.navigation.MainFrame.MainFrameNavigation
import com.madovygabor.maturimate.features.appOnboarding.presentation.AppOnboardingNavigation
import com.madovygabor.maturimate.features.appOnboarding.presentation.OnboardingNavState
import com.madovygabor.maturimate.features.learning.presentation.LessonScreen
import com.madovygabor.maturimate.features.learning.presentation.test.TestScreen
import com.madovygabor.maturimate.features.practice.presentation.PracticePickerScreen
import com.madovygabor.maturimate.features.practice.presentation.PracticeRoundScreen
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic
import com.madovygabor.maturimate.features.practice.domain.PracticeMode

// Root navigation composable that manages top-level navigation routes.
@Composable
fun NavigationRoute(
    modifier: Modifier,
    startRoute: Route,
    /** The tab the main screen opens on; it follows the user's choice. */
    mainTab: MutableState<NavKey>,
    /** The page the profile tab opens on; it follows the user too. */
    profilePage: MutableState<NavKey>,
    /** The back stack of the onboarding, held above the rebuild after a new language. */
    onboardingState: OnboardingNavState,
    /** The language the app is built with (`AppState.language`). */
    appLanguage: TeachingLanguage?,
    /** True while a lesson, a test or a practice round is open: the content file is not swapped under it. */
    onReadingChanged: (Boolean) -> Unit = {},
    /** The first screen (home, or the onboarding with its saved answers) is built: the splash screen can go. */
    onStartReady: () -> Unit = {},
){

    val rootBackStack = rememberNavBackStack(
        configuration = SavedStateConfiguration{
            serializersModule = SerializersModule {
                polymorphic(NavKey::class) {
                    // Root level routes
                    subclass(Route.Main::class, Route.Main.serializer())
                    subclass(Route.AppOnboarding::class, Route.AppOnboarding.serializer())
                    subclass(Route.Lesson::class, Route.Lesson.serializer())
                    subclass(Route.Test::class, Route.Test.serializer())
                    subclass(Route.PracticeRound::class, Route.PracticeRound.serializer())
                    subclass(Route.PracticePicker::class, Route.PracticePicker.serializer())
                }
            }
        },

        startRoute,
    )

    // a downloaded content pack is swapped in only while no lesson, test or practice round is open
    val reading = rootBackStack.any { it is Route.Lesson || it is Route.Test || it is Route.PracticeRound }
    LaunchedEffect(reading) { onReadingChanged(reading) }

    val transitions = rememberNavTransitions()
    NavDisplay(
        transitionSpec = transitions.forward(),
        popTransitionSpec = transitions.back(),
        predictivePopTransitionSpec = transitions.predictiveBack(),
        modifier = modifier,
        backStack = rootBackStack,
        entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(),
            rememberViewModelStoreNavEntryDecorator()
        ),
        entryProvider = entryProvider {
            //The main application content with bottom navigation
            entry<Route.Main> {
                LaunchedEffect(Unit) { onStartReady() }
                MainFrameNavigation(mainTab = mainTab, profilePage = profilePage, onOpenLesson = { rootBackStack.add(Route.Lesson(it)) },
                    onOpenTest = { rootBackStack.add(Route.Test(it)) },
                    onOpenPracticePicker = { mistakes -> rootBackStack.add(Route.PracticePicker(mistakes)) },
                    onStartMistakes = { count -> rootBackStack.add(Route.PracticeRound(emptyList(), count, PracticeMode.MISTAKES)) },
                    onPracticeTopic = { topicId, count -> rootBackStack.add(Route.PracticeRound(listOf(topicId), count, PracticeMode.TOPIC)) },
                    onReviewTopic = { topicId, count -> rootBackStack.add(Route.PracticeRound(listOf(topicId), count, PracticeMode.REVIEW)) },
                )
            }

            //Initial Setup Screen for first-time users
            entry<Route.AppOnboarding> {
                // finishing it saves the onboarding end; App then starts on Main
                BottomInsetBox { AppOnboardingNavigation(appLanguage = appLanguage, navState = onboardingState, onReady = onStartReady) }
            }
            // A test, one task at a time, without the navigation bar
            entry<Route.Test> { route ->
                BottomInsetBox { TestScreen(unitId = route.unitId, onClose = { popRoute(rootBackStack, route) }) }
            }
            // The practice picker; the round takes its place, so the end of the round goes back to the practice tab
            entry<Route.PracticePicker> { route ->
                BottomInsetBox {
                    PracticePickerScreen(
                        mistakes = route.mistakes,
                        onBack = { popRoute(rootBackStack, route) },
                        onStart = { start ->
                            if (popRoute(rootBackStack, route)) {
                                rootBackStack.add(Route.PracticeRound(start.topicIds, start.count, if (route.mistakes) PracticeMode.MISTAKES else PracticeMode.FREE))
                            }
                        },
                    )
                }
            }
            // A free practice round of the chosen topics, without the navigation bar
            entry<Route.PracticeRound> { route ->
                BottomInsetBox {
                    PracticeRoundScreen(topicIds = route.topicIds, count = route.count, mode = route.mode, onClose = { popRoute(rootBackStack, route) })
                }
            }
            // A lesson, one page at a time, without the navigation bar
            entry<Route.Lesson> { route ->
                BottomInsetBox {
                    LessonScreen(
                        unitId = route.unitId,
                        onClose = { popRoute(rootBackStack, route) },
                        onOpenTest = { rootBackStack.add(Route.Test(it)) },
                    )
                }
            }
        }
    )
}

/**
 * Pops [route] only when it sits at the top of [backStack] above at least one remaining entry, so
 * repeated close callbacks (such as a double tap or an async save completing twice) cannot strip the root route.
 */
internal fun popRoute(backStack: MutableList<NavKey>, route: Route): Boolean =
    if (backStack.size > 1 && backStack.lastOrNull() == route) {
        backStack.removeLastOrNull()
        true
    } else {
        false
    }

/** A screen without a bottom bar: it keeps clear of the system navigation bar, and its background reaches behind it. */
@Composable
private fun BottomInsetBox(content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).systemBottomPadding()) { content() }
}
