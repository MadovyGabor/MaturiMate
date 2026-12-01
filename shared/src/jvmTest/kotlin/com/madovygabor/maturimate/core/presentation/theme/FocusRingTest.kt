package com.madovygabor.maturimate.core.presentation.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import java.awt.image.BufferedImage
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class FocusRingTest {

    @Test
    fun drawsRingOutsideElementOnlyWhenFocused() = runComposeUiTest {
        val requester = FocusRequester()
        lateinit var density: Density

        setContent {
            density = LocalDensity.current
            AppTheme(darkTheme = false) {
                Box(
                    modifier = Modifier.size(100.dp).background(MaterialTheme.colorScheme.background),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .testTag("target")
                            .size(40.dp)
                            .focusRing(MaterialTheme.shapes.medium)
                            .focusRequester(requester)
                            .focusable(),
                    )
                }
            }
        }
        waitForIdle()

        val bounds = onNodeWithTag("target").fetchSemanticsNode().boundsInRoot
        val ringArgb = extendedColorsLight.focusRing.toArgb()
        val gapPx = with(density) { Layout().borderThick.toPx() }
        val strokePx = with(density) { Layout().borderThick.toPx() }

        val unfocused = onRoot().captureToImage().toAwtImage()
        assertFalse(hasRingOutsideAllEdges(unfocused, bounds, gapPx, strokePx, ringArgb))

        runOnIdle { requester.requestFocus() }
        waitForIdle()

        val focused = onRoot().captureToImage().toAwtImage()
        assertTrue(hasRingOutsideAllEdges(focused, bounds, gapPx, strokePx, ringArgb))
        assertFalse(hasRingInsideGap(focused, bounds, gapPx, ringArgb))
    }

    @Test
    fun darkThemeUsesDarkFocusRingColorAndTracksDescendantFocus() = runComposeUiTest {
        val requester = FocusRequester()
        lateinit var density: Density

        setContent {
            density = LocalDensity.current
            AppTheme(darkTheme = true) {
                Box(
                    modifier = Modifier.size(100.dp).background(MaterialTheme.colorScheme.background),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .testTag("target")
                            .size(40.dp)
                            .focusRing(RectangleShape),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .focusRequester(requester)
                                .focusable(),
                        )
                    }
                }
            }
        }
        waitForIdle()

        runOnIdle { requester.requestFocus() }
        waitForIdle()

        val bounds = onNodeWithTag("target").fetchSemanticsNode().boundsInRoot
        val gapPx = with(density) { Layout().borderThick.toPx() }
        val strokePx = with(density) { Layout().borderThick.toPx() }
        val image = onRoot().captureToImage().toAwtImage()
        assertTrue(hasRingOutsideAllEdges(image, bounds, gapPx, strokePx, extendedColorsDark.focusRing.toArgb()))
    }

    @Test
    fun asymmetricCornerShapeDrawsRingWhenFocusedInBothLayoutDirections() = runComposeUiTest {
        val requester = FocusRequester()
        lateinit var density: Density

        setContent {
            density = LocalDensity.current
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                AppTheme(darkTheme = false) {
                    Box(
                        modifier = Modifier.size(100.dp).background(MaterialTheme.colorScheme.background),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .testTag("target")
                                .size(40.dp)
                                .focusRing(
                                    RoundedCornerShape(
                                        topStart = 12.dp,
                                        topEnd = 0.dp,
                                        bottomEnd = 12.dp,
                                        bottomStart = 0.dp,
                                    )
                                )
                                .focusRequester(requester)
                                .focusable(),
                        )
                    }
                }
            }
        }
        waitForIdle()

        runOnIdle { requester.requestFocus() }
        waitForIdle()

        val bounds = onNodeWithTag("target").fetchSemanticsNode().boundsInRoot
        val gapPx = with(density) { Layout().borderThick.toPx() }
        val strokePx = with(density) { Layout().borderThick.toPx() }
        val image = onRoot().captureToImage().toAwtImage()
        assertTrue(hasRingOutsideAllEdges(image, bounds, gapPx, strokePx, extendedColorsLight.focusRing.toArgb()))
    }

    private fun hasRingOutsideAllEdges(
        image: BufferedImage,
        bounds: androidx.compose.ui.geometry.Rect,
        gapPx: Float,
        strokePx: Float,
        ringArgb: Int,
    ): Boolean {
        val midX = ((bounds.left + bounds.right) / 2f).roundToInt()
        val midY = ((bounds.top + bounds.bottom) / 2f).roundToInt()
        val minOffset = floor(gapPx).toInt().coerceAtLeast(1)
        val maxOffset = ceil(gapPx + strokePx).toInt()

        val topHit = (minOffset..maxOffset).any { dy ->
            val y = bounds.top.roundToInt() - dy
            y in 0 until image.height && image.getRGB(midX, y) == ringArgb
        }
        val bottomHit = (minOffset..maxOffset).any { dy ->
            val y = bounds.bottom.roundToInt() + dy
            y in 0 until image.height && image.getRGB(midX, y) == ringArgb
        }
        val leftHit = (minOffset..maxOffset).any { dx ->
            val x = bounds.left.roundToInt() - dx
            x in 0 until image.width && image.getRGB(x, midY) == ringArgb
        }
        val rightHit = (minOffset..maxOffset).any { dx ->
            val x = bounds.right.roundToInt() + dx
            x in 0 until image.width && image.getRGB(x, midY) == ringArgb
        }
        return topHit && bottomHit && leftHit && rightHit
    }

    private fun hasRingInsideGap(
        image: BufferedImage,
        bounds: androidx.compose.ui.geometry.Rect,
        gapPx: Float,
        ringArgb: Int,
    ): Boolean {
        val midX = ((bounds.left + bounds.right) / 2f).roundToInt()
        val gapProbe = (gapPx * 0.5f).roundToInt().coerceAtLeast(1)
        val yTop = (bounds.top - gapProbe).roundToInt().coerceAtLeast(0)
        return image.getRGB(midX, yTop) == ringArgb
    }
}
