package com.madovygabor.maturimate.features.learning.presentation

import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.scene.Scene
import androidx.navigation3.scene.SceneStrategyScope
import com.madovygabor.maturimate.core.presentation.navigation.Route
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertSame

class LearningTwoPaneSceneTest {

    private val motion = TwoPaneMotion()

    private fun entry(route: NavKey) = NavEntry(route, metadata = learningRouteMetadata(route)) {}

    private val selection = entry(Route.Main.Subject.Selection)
    private val parts = entry(Route.Main.Subject.Parts(1L))
    private val part = entry(Route.Main.Subject.Topic(10L))
    private val leaf = entry(Route.Main.Subject.Topic(11L))
    private val deeper = entry(Route.Main.Subject.Topic(12L))

    private fun scene(
        entries: List<NavEntry<NavKey>>,
        twoPane: Boolean = true,
        leafPartIds: Set<Long> = emptySet(),
    ): Scene<NavKey>? = with(LearningTwoPaneSceneStrategy(twoPane, leafPartIds, { _, _ -> }, motion)) {
        SceneStrategyScope<NavKey>().calculateScene(entries)
    }

    @Test
    fun narrowOrOnlyTheSubjectsFallBackToASinglePane() {
        assertNull(scene(listOf(selection, parts, part), twoPane = false))
        assertNull(scene(listOf(selection)))
        // a stack that does not start with the subjects is not ours
        assertNull(scene(listOf(parts, part)))
        assertNull(scene(listOf(selection, part)))
    }

    @Test
    fun theSubjectsSitLeftAndTheTopRouteRight() {
        val partsScene = assertIs<LearningTwoPaneScene>(scene(listOf(selection, parts)))
        assertSame(selection, partsScene.listEntry)
        assertSame(parts, partsScene.detailEntry)
        assertEquals(1L, partsScene.subjectId)
        assertNull(partsScene.chromePartId)
        // Back leaves the tab: the subjects are already on the left
        assertEquals(emptyList(), partsScene.previousEntries)

        val partScene = assertIs<LearningTwoPaneScene>(scene(listOf(selection, parts, part)))
        assertSame(part, partScene.detailEntry)
        assertEquals(10L, partScene.chromePartId)
        assertEquals(emptyList(), partScene.previousEntries)
    }

    @Test
    fun aDeeperTopicHasNoSwitcherAndGoesBackOneLevel() {
        val leafScene = assertIs<LearningTwoPaneScene>(scene(listOf(selection, parts, part, leaf)))
        assertSame(leaf, leafScene.detailEntry)
        assertNull(leafScene.chromePartId)
        assertEquals(listOf(selection, parts, part), leafScene.previousEntries)
        assertEquals(4, leafScene.depth)

        val deeperScene = assertIs<LearningTwoPaneScene>(scene(listOf(selection, parts, part, leaf, deeper)))
        assertEquals(listOf(selection, parts, part, leaf), deeperScene.previousEntries)
    }

    @Test
    fun aBigPartThatIsAPathHasNoSwitcherAndGoesBackToTheParts() {
        val leafPart = assertIs<LearningTwoPaneScene>(scene(listOf(selection, parts, part), leafPartIds = setOf(10L)))
        assertNull(leafPart.chromePartId)
        assertEquals(listOf(selection, parts), leafPart.previousEntries)
    }

    @Test
    fun scenesAreEqualByTheirEntriesNotTheirLambdas() {
        val first = scene(listOf(selection, parts, part))
        val again = with(LearningTwoPaneSceneStrategy(true, emptySet(), { _, _ -> }, TwoPaneMotion())) {
            SceneStrategyScope<NavKey>().calculateScene(listOf(selection, parts, part))
        }
        assertEquals(first, again)
        assertEquals(first.hashCode(), again.hashCode())
        assertNotEquals(first, scene(listOf(selection, parts, part, leaf)))
        assertNotEquals(first, scene(listOf(selection, parts, part), leafPartIds = setOf(10L)))
    }

    @Test
    fun theRightPaneMotionFollowsTheChange() {
        val partScene = scene(listOf(selection, parts, part)) as LearningTwoPaneScene
        val leafScene = scene(listOf(selection, parts, part, leaf)) as LearningTwoPaneScene
        val siblingScene = scene(listOf(selection, parts, entry(Route.Main.Subject.Topic(20L)))) as LearningTwoPaneScene
        val otherSubject = scene(listOf(selection, entry(Route.Main.Subject.Parts(2L)), entry(Route.Main.Subject.Topic(30L))))
            as LearningTwoPaneScene

        assertEquals(RightPaneMotion.NONE, rightPaneMotion(null, partScene))
        assertEquals(RightPaneMotion.FORWARD, rightPaneMotion(partScene, leafScene))
        assertEquals(RightPaneMotion.BACK, rightPaneMotion(leafScene, partScene))
        assertEquals(RightPaneMotion.CROSSFADE, rightPaneMotion(partScene, siblingScene))
        assertEquals(RightPaneMotion.CROSSFADE, rightPaneMotion(leafScene, otherSubject))
    }
}
