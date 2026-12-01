package com.madovygabor.maturimate.core.presentation.navigation

import androidx.navigation3.runtime.NavKey
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class NavigationRootPopTest {

    @Test
    fun popRouteRemovesMatchingTopRouteAndPreventsDoublePop() {
        val stack = mutableListOf<NavKey>(Route.Main, Route.Lesson(50L))

        assertTrue(popRoute(stack, Route.Lesson(50L)))
        assertEquals(listOf<NavKey>(Route.Main), stack)

        assertFalse(popRoute(stack, Route.Lesson(50L)))
        assertEquals(listOf<NavKey>(Route.Main), stack)
    }

    @Test
    fun popRouteRejectsMismatchedTopRoute() {
        val stack = mutableListOf<NavKey>(Route.Main, Route.Lesson(50L), Route.Test(51L))

        assertFalse(popRoute(stack, Route.Lesson(50L)))
        assertEquals(listOf<NavKey>(Route.Main, Route.Lesson(50L), Route.Test(51L)), stack)
    }

    @Test
    fun popRouteNeverStripsOnlyRemainingEntry() {
        val stack = mutableListOf<NavKey>(Route.Lesson(50L))

        assertFalse(popRoute(stack, Route.Lesson(50L)))
        assertEquals(listOf<NavKey>(Route.Lesson(50L)), stack)
    }
}
