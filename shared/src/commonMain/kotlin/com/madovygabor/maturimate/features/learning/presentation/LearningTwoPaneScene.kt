package com.madovygabor.maturimate.features.learning.presentation

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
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
    // another part chosen in the tabs, or a refresh of the same level
    else -> RightPaneMotion.CROSSFADE
}

/**
 * The wide subjects tab: the subjects on the left ([listEntry], the `Selection` route) and [detailEntry] on the right.
 * At the root of a subject the detail is the `Parts` route, which in the wide layout draws the part tabs and the topics
 * of the selected part itself (see `SubjectRoot`); deeper, it is the top topic route. The left pane never moves; only
 * the right pane animates.
 */
internal class LearningTwoPaneScene(
    val listEntry: NavEntry<NavKey>,
    val detailEntry: NavEntry<NavKey>,
    override val previousEntries: List<NavEntry<NavKey>>,
    val subjectId: Long,
    /** How deep the right pane is: 2 for the subject root, deeper for a topic below the part. */
    val depth: Int,
    private val motion: TwoPaneMotion,
) : Scene<NavKey> {

    override val key: Any = "learning-two-pane:${detailEntry.contentKey}"

    // the part route folded into the root is left out: nothing draws it, it only stays on the back stack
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

        CompositionLocalProvider(LocalInTwoPane provides true) {
            Row(Modifier.fillMaxSize()) {
                Box(Modifier.width(layout.sidePanelWidth).fillMaxHeight()) {
                    listEntry.Content()
                }
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .then(
                            with(animatedScope) {
                                Modifier.animateEnterExit(
                                    enter = enter,
                                    exit = fadeOut(themeMotion.spec(themeMotion.durationShort)),
                                )
                            }
                        ),
                ) {
                    detailEntry.Content()
                }
            }
        }
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is LearningTwoPaneScene) return false
        return key == other.key && entries == other.entries && previousEntries == other.previousEntries
    }

    override fun hashCode(): Int = (key.hashCode() * 31 + entries.hashCode()) * 31 + previousEntries.hashCode()

    override fun toString(): String =
        "LearningTwoPaneScene(key=$key, depth=$depth, previousEntries=${previousEntries.size})"
}

/**
 * Puts the subjects tab in two panes when [twoPane] is true (the tab is at least `breakpoint-expanded` wide) and a
 * subject is open: `[Selection, Parts(s), …]`. Anything else (a narrow tab, or only `Selection`) falls back to a
 * single pane. One screen is one route on one back stack; only the layout changes with the width.
 *
 * `[Selection, Parts]` and `[Selection, Parts, Topic(part)]` both draw the subject root (the `Parts` entry), which
 * shows the part itself; Back there leaves the tab (the subjects are already on the left). A deeper stack draws its
 * top route and Back goes one level up, so a topic below a part returns to the root at that part.
 */
internal class LearningTwoPaneSceneStrategy(
    private val twoPane: Boolean,
    private val motion: TwoPaneMotion,
) : SceneStrategy<NavKey> {

    override fun SceneStrategyScope<NavKey>.calculateScene(entries: List<NavEntry<NavKey>>): Scene<NavKey>? {
        if (!twoPane || entries.size < 2) return null
        if (entries[0].metadata[LearningRouteKey] !is Route.Main.Subject.Selection) return null
        val parts = entries[1].metadata[LearningRouteKey] as? Route.Main.Subject.Parts ?: return null
        val atRoot = entries.size <= 3
        return LearningTwoPaneScene(
            listEntry = entries[0],
            detailEntry = if (atRoot) entries[1] else entries.last(),
            previousEntries = if (atRoot) emptyList() else entries.dropLast(1),
            subjectId = parts.subjectId,
            depth = if (atRoot) 2 else entries.size - 1,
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
