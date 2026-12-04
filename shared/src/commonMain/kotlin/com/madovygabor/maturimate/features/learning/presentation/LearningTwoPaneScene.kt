package com.madovygabor.maturimate.features.learning.presentation

import androidx.compose.animation.EnterExitState
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.NavMetadataKey
import androidx.navigation3.runtime.get
import androidx.navigation3.runtime.metadata
import androidx.navigation3.scene.Scene
import androidx.navigation3.scene.SceneStrategy
import androidx.navigation3.scene.SceneStrategyScope
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import com.madovygabor.maturimate.core.presentation.navigation.NavTransition
import com.madovygabor.maturimate.core.presentation.navigation.Route
import com.madovygabor.maturimate.core.presentation.theme.layout
import com.madovygabor.maturimate.core.presentation.theme.motion

/** True inside the two-pane scene of the subjects tab: a screen there leaves out what the scene already shows. */
internal val LocalInTwoPane = staticCompositionLocalOf { false }

/** True for the topics of a big part shown under the part switcher of the two-pane scene. */
internal val LocalUnderPartChrome = staticCompositionLocalOf { false }

/** The route of a subjects-tab entry, put in its metadata so the scene strategy can read it. */
internal object LearningRouteKey : NavMetadataKey<NavKey>

internal fun learningRouteMetadata(route: NavKey): Map<String, Any> = metadata { put(LearningRouteKey, route) }

/**
 * Carries the scene a two-pane change starts from, so the right pane of the new scene knows how to come in. The
 * `NavDisplay` transition (see [learningTransition]) writes it before the new scene is composed.
 */
internal class TwoPaneMotion {
    var from: LearningTwoPaneScene? = null
}

/** How the right pane comes in after a change inside the two-pane layout. */
internal enum class RightPaneMotion { NONE, CROSSFADE, FORWARD, BACK }

internal fun rightPaneMotion(from: LearningTwoPaneScene?, to: LearningTwoPaneScene): RightPaneMotion = when {
    from == null -> RightPaneMotion.NONE
    from.subjectId != to.subjectId -> RightPaneMotion.CROSSFADE
    to.depth > from.depth -> RightPaneMotion.FORWARD
    to.depth < from.depth -> RightPaneMotion.BACK
    // a sibling part chosen in the part switcher, or a refresh of the same level
    else -> RightPaneMotion.CROSSFADE
}

/**
 * The wide subjects tab: the subjects on the left ([listEntry], the `Selection` route) and the top route's screen on
 * the right ([detailEntry]). At the level of a big part, [chrome] (the part switcher) sits above the topics.
 * The left pane never moves; only the right pane animates.
 */
internal class LearningTwoPaneScene(
    val listEntry: NavEntry<NavKey>,
    val detailEntry: NavEntry<NavKey>,
    override val previousEntries: List<NavEntry<NavKey>>,
    val subjectId: Long,
    /** The number of routes on the back stack: deeper is larger. */
    val depth: Int,
    /** The big part whose part switcher shows above the topics; null when there is none. */
    val chromePartId: Long?,
    private val chrome: @Composable (subjectId: Long, partId: Long) -> Unit,
    private val motion: TwoPaneMotion,
) : Scene<NavKey> {

    override val key: Any = "learning-two-pane:${detailEntry.contentKey}"

    override val entries: List<NavEntry<NavKey>> = listOf(listEntry, detailEntry)

    override val content: @Composable () -> Unit = { Content() }

    @Composable
    private fun Content() {
        val layout = MaterialTheme.layout
        val themeMotion = MaterialTheme.motion
        val offsetPx = with(LocalDensity.current) { themeMotion.slideOffset.roundToPx() }
        val animatedScope = LocalNavAnimatedContentScope.current
        val enter = remember {
            when (rightPaneMotion(motion.from, this)) {
                RightPaneMotion.NONE -> EnterTransition.None
                RightPaneMotion.CROSSFADE -> fadeIn(themeMotion.spec(themeMotion.durationMedium))
                RightPaneMotion.FORWARD -> fadeIn(themeMotion.spec(themeMotion.durationMedium)) +
                    slideInHorizontally(themeMotion.spec(themeMotion.durationMedium)) { offsetPx }
                RightPaneMotion.BACK -> fadeIn(themeMotion.spec(themeMotion.durationMedium)) +
                    slideInHorizontally(themeMotion.spec(themeMotion.durationMedium)) { -offsetPx }
            }
        }
        // While this scene leaves, its chrome is hidden: the chrome of the new scene shows in the same place.
        val leaving = animatedScope.transition.targetState != EnterExitState.Visible

        CompositionLocalProvider(LocalInTwoPane provides true) {
            Row(Modifier.fillMaxSize()) {
                Box(Modifier.width(layout.sidePanelWidth).fillMaxHeight()) {
                    listEntry.Content()
                }
                Column(Modifier.weight(1f).fillMaxHeight()) {
                    if (chromePartId != null) {
                        Box(Modifier.graphicsLayer { alpha = if (leaving) 0f else 1f }) {
                            chrome(subjectId, chromePartId)
                        }
                    }
                    Box(
                        Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .then(
                                with(animatedScope) {
                                    Modifier.animateEnterExit(
                                        enter = enter,
                                        exit = fadeOut(themeMotion.spec(themeMotion.durationShort)),
                                    )
                                }
                            ),
                    ) {
                        CompositionLocalProvider(LocalUnderPartChrome provides (chromePartId != null)) {
                            detailEntry.Content()
                        }
                    }
                }
            }
        }
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is LearningTwoPaneScene) return false
        return key == other.key &&
            entries == other.entries &&
            previousEntries == other.previousEntries &&
            chromePartId == other.chromePartId
    }

    override fun hashCode(): Int =
        ((key.hashCode() * 31 + entries.hashCode()) * 31 + previousEntries.hashCode()) * 31 + chromePartId.hashCode()

    override fun toString(): String =
        "LearningTwoPaneScene(key=$key, depth=$depth, chromePartId=$chromePartId, previousEntries=${previousEntries.size})"
}

/**
 * Puts the subjects tab in two panes when [twoPane] is true (the tab is at least `breakpoint-expanded` wide) and a
 * subject is open: `[Selection, Parts(s), …]`. Anything else (a narrow tab, or only `Selection`) falls back to a
 * single pane. One screen is one route on one back stack; only the layout changes with the width.
 *
 * Back inside the two panes: from the parts of a subject, or from a big part under the part switcher, Back leaves
 * the tab (the subjects are already on the left); from a deeper topic it goes one level up.
 *
 * [leafPartIds] are the big parts without topics below them: they show their path, without the part switcher.
 */
internal class LearningTwoPaneSceneStrategy(
    private val twoPane: Boolean,
    private val leafPartIds: Set<Long>,
    private val chrome: @Composable (subjectId: Long, partId: Long) -> Unit,
    private val motion: TwoPaneMotion,
) : SceneStrategy<NavKey> {

    override fun SceneStrategyScope<NavKey>.calculateScene(entries: List<NavEntry<NavKey>>): Scene<NavKey>? {
        if (!twoPane || entries.size < 2) return null
        if (entries[0].metadata[LearningRouteKey] !is Route.Main.Subject.Selection) return null
        val parts = entries[1].metadata[LearningRouteKey] as? Route.Main.Subject.Parts ?: return null
        val partId = (entries.getOrNull(2)?.metadata?.get(LearningRouteKey) as? Route.Main.Subject.Topic)?.topicId
        val chromePartId = partId?.takeIf { entries.size == 3 && it !in leafPartIds }
        val previousEntries = if (entries.size == 2 || chromePartId != null) emptyList() else entries.dropLast(1)
        return LearningTwoPaneScene(
            listEntry = entries[0],
            detailEntry = entries.last(),
            previousEntries = previousEntries,
            subjectId = parts.subjectId,
            depth = entries.size,
            chromePartId = chromePartId,
            chrome = chrome,
            motion = motion,
        )
    }
}

/**
 * Wraps a transition of the subjects tab: a change that involves the two-pane scene keeps the left pane still (no
 * transition of the whole scene) and records where it started, so the right pane alone can animate. A change of
 * width (single pane to two panes or back) is instant.
 */
internal fun learningTransition(motion: TwoPaneMotion, base: NavTransition<NavKey>): NavTransition<NavKey> = {
    val from = initialState
    val to = targetState
    if (from is LearningTwoPaneScene || to is LearningTwoPaneScene) {
        motion.from = if (from is LearningTwoPaneScene && to is LearningTwoPaneScene) from else null
        EnterTransition.None togetherWith ExitTransition.None
    } else {
        base()
    }
}
