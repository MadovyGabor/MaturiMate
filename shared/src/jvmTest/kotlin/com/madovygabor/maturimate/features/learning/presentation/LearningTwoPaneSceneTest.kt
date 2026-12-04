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
    ): Scene<NavKey>? = with(LearningTwoPaneSceneStrategy(twoPane, motion)) {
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
        // Back leaves the tab: the subjects are already on the left
        assertEquals(emptyList(), partsScene.previousEntries)
    }

    @Test
    fun theRootDrawsBothThePartsRouteAndAPartRoute() {
        val onlyParts = assertIs<LearningTwoPaneScene>(scene(listOf(selection, parts)))
        val withPart = assertIs<LearningTwoPaneScene>(scene(listOf(selection, parts, part)))
        assertSame(parts, withPart.detailEntry)
        assertEquals(emptyList(), withPart.previousEntries)
        // the part route is folded into the root: it is not drawn as a level of its own
        assertEquals(listOf(selection, parts), withPart.entries)
        assertEquals(onlyParts.key, withPart.key)
        assertEquals(2, onlyParts.depth)
        assertEquals(2, withPart.depth)
        assertEquals(onlyParts, withPart)
    }

    @Test
    fun aDeeperTopicHasNoSwitcherAndGoesBackOneLevel() {
        val leafScene = assertIs<LearningTwoPaneScene>(scene(listOf(selection, parts, part, leaf)))
        assertSame(leaf, leafScene.detailEntry)
        assertEquals(listOf(selection, parts, part), leafScene.previousEntries)
        assertEquals(3, leafScene.depth)

        val deeperScene = assertIs<LearningTwoPaneScene>(scene(listOf(selection, parts, part, leaf, deeper)))
        assertEquals(listOf(selection, parts, part, leaf), deeperScene.previousEntries)
        assertEquals(4, deeperScene.depth)
    }

    @Test
    fun aLeafPartIsFoldedIntoTheRootLikeAnyPart() {
        // a part that is a path is also the root: it needs no special case in the scene
        val leafPart = assertIs<LearningTwoPaneScene>(scene(listOf(selection, parts, leaf)))
        assertSame(parts, leafPart.detailEntry)
        assertEquals(emptyList(), leafPart.previousEntries)
    }

    @Test
    fun scenesAreEqualByTheirEntriesNotTheirLambdas() {
        val first = scene(listOf(selection, parts, part, leaf))
        val again = with(LearningTwoPaneSceneStrategy(true, TwoPaneMotion())) {
            SceneStrategyScope<NavKey>().calculateScene(listOf(selection, parts, part, leaf))
        }
        assertEquals(first, again)
        assertEquals(first.hashCode(), again.hashCode())
        assertNotEquals(first, scene(listOf(selection, parts, part, leaf, deeper)))
        assertNotEquals(first, scene(listOf(selection, parts)))
    }

    @Test
    fun theRightPaneMotionFollowsTheChange() {
        val rootScene = scene(listOf(selection, parts, part)) as LearningTwoPaneScene
        val childScene = scene(listOf(selection, parts, part, leaf)) as LearningTwoPaneScene
        val otherSubject = scene(listOf(selection, entry(Route.Main.Subject.Parts(2L)), entry(Route.Main.Subject.Topic(30L))))
            as LearningTwoPaneScene

        assertEquals(RightPaneMotion.NONE, rightPaneMotion(null, rootScene))
        assertEquals(RightPaneMotion.FORWARD, rightPaneMotion(rootScene, childScene))
        assertEquals(RightPaneMotion.BACK, rightPaneMotion(childScene, rootScene))
        assertEquals(RightPaneMotion.CROSSFADE, rightPaneMotion(childScene, otherSubject))
        assertEquals(RightPaneMotion.CROSSFADE, rightPaneMotion(rootScene, otherSubject))
    }
}
