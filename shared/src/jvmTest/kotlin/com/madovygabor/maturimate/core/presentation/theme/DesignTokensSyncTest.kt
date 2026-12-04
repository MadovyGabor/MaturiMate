package com.madovygabor.maturimate.core.presentation.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Density
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontListFontFamily
import androidx.compose.ui.text.font.FontWeight
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

/**
 * Checks that the theme colors, type styles, radii, spacing steps and layout values match docs/design-system/tokens.json, the source of the
 * design system. When this fails, a value was changed in only one of the two places.
 */
class DesignTokensSyncTest {

    // Token name to its (light, dark) value in the code.
    private val codeColors: Map<String, Pair<Color, Color>> = mapOf(
        "primary" to (primaryLight to primaryDark),
        "on-primary" to (onPrimaryLight to onPrimaryDark),
        "primary-container" to (primaryContainerLight to primaryContainerDark),
        "on-primary-container" to (onPrimaryContainerLight to onPrimaryContainerDark),
        "secondary" to (secondaryLight to secondaryDark),
        "on-secondary" to (onSecondaryLight to onSecondaryDark),
        "secondary-container" to (secondaryContainerLight to secondaryContainerDark),
        "on-secondary-container" to (onSecondaryContainerLight to onSecondaryContainerDark),
        "tertiary" to (tertiaryLight to tertiaryDark),
        "on-tertiary" to (onTertiaryLight to onTertiaryDark),
        "tertiary-container" to (tertiaryContainerLight to tertiaryContainerDark),
        "on-tertiary-container" to (onTertiaryContainerLight to onTertiaryContainerDark),
        "error" to (errorLight to errorDark),
        "on-error" to (onErrorLight to onErrorDark),
        "error-container" to (errorContainerLight to errorContainerDark),
        "on-error-container" to (onErrorContainerLight to onErrorContainerDark),
        "background" to (backgroundLight to backgroundDark),
        "on-background" to (onBackgroundLight to onBackgroundDark),
        "surface-container-lowest" to (surfaceContainerLowestLight to surfaceContainerLowestDark),
        "surface-container-low" to (surfaceContainerLowLight to surfaceContainerLowDark),
        "surface-container" to (surfaceContainerLight to surfaceContainerDark),
        "surface-container-high" to (surfaceContainerHighLight to surfaceContainerHighDark),
        "surface-container-highest" to (surfaceContainerHighestLight to surfaceContainerHighestDark),
        "surface-dim" to (surfaceDimLight to surfaceDimDark),
        "surface-bright" to (surfaceBrightLight to surfaceBrightDark),
        "scrim" to (scrimLight to scrimDark),
        "surface-variant" to (surfaceVariantLight to surfaceVariantDark),
        "on-surface-variant" to (onSurfaceVariantLight to onSurfaceVariantDark),
        "outline" to (outlineLight to outlineDark),
        "outline-variant" to (outlineVariantLight to outlineVariantDark),
        "inverse-surface" to (inverseSurfaceLight to inverseSurfaceDark),
        "inverse-on-surface" to (inverseOnSurfaceLight to inverseOnSurfaceDark),
        "inverse-primary" to (inversePrimaryLight to inversePrimaryDark),
        "brand-gold" to (extendedColorsLight.brandGold to extendedColorsDark.brandGold),
        "on-brand-gold" to (extendedColorsLight.onBrandGold to extendedColorsDark.onBrandGold),
        "success" to (extendedColorsLight.success to extendedColorsDark.success),
        "on-success" to (extendedColorsLight.onSuccess to extendedColorsDark.onSuccess),
        "success-container" to (extendedColorsLight.successContainer to extendedColorsDark.successContainer),
        "on-success-container" to (extendedColorsLight.onSuccessContainer to extendedColorsDark.onSuccessContainer),
        "focus-ring" to (extendedColorsLight.focusRing to extendedColorsDark.focusRing),
        "google-button-container" to (extendedColorsLight.googleButtonContainer to extendedColorsDark.googleButtonContainer),
        "google-button-content" to (extendedColorsLight.googleButtonContent to extendedColorsDark.googleButtonContent),
        "google-button-outline" to (extendedColorsLight.googleButtonOutline to extendedColorsDark.googleButtonOutline),
        "google-blue" to (extendedColorsLight.googleBlue to extendedColorsDark.googleBlue),
        "google-green" to (extendedColorsLight.googleGreen to extendedColorsDark.googleGreen),
        "google-yellow" to (extendedColorsLight.googleYellow to extendedColorsDark.googleYellow),
        "google-red" to (extendedColorsLight.googleRed to extendedColorsDark.googleRed),
    )

    @Test
    fun everyColorTokenMatchesTheCode() {
        val tokens = tokens().getValue("color").jsonObject.getValue("tokens").jsonArray
            .associate { token ->
                val value = token.jsonObject.getValue("value").jsonObject
                token.jsonObject.getValue("name").jsonPrimitive.content to
                    (value.getValue("light").jsonPrimitive.content to value.getValue("dark").jsonPrimitive.content)
            }

        assertEquals(tokens.keys, codeColors.keys, "Token names in tokens.json and in the code differ")
        for ((name, hex) in tokens) {
            val (light, dark) = codeColors.getValue(name)
            assertEquals(hex.first.lowercase(), light.toHex(), "$name (light)")
            assertEquals(hex.second.lowercase(), dark.toHex(), "$name (dark)")
        }
    }

    @Test
    fun everyTypeStyleMatchesTheCode() {
        val serif = FontFamily.Serif
        val sans = FontFamily.SansSerif
        val families = mapOf("serif" to serif, "sans" to sans, "mono" to FontFamily.Monospace)
        val typography = appTypography(serif, sans)
        val codeStyles: Map<String, TextStyle> = mapOf(
            "display-large" to typography.displayLarge,
            "display-medium" to typography.displayMedium,
            "display-small" to typography.displaySmall,
            "headline-large" to typography.headlineLarge,
            "headline-medium" to typography.headlineMedium,
            "headline-small" to typography.headlineSmall,
            "title-large" to typography.titleLarge,
            "title-medium" to typography.titleMedium,
            "title-small" to typography.titleSmall,
            "body-large" to typography.bodyLarge,
            "body-medium" to typography.bodyMedium,
            "body-small" to typography.bodySmall,
            "label-large" to typography.labelLarge,
            "label-medium" to typography.labelMedium,
            "label-small" to typography.labelSmall,
            "reading" to appExtendedTypography(serif).reading,
            "code" to appExtendedTypography(serif).code,
        )

        val groups = tokens().getValue("type").jsonObject.getValue("groups").jsonArray
        val tokenStyles = groups.flatMap { group ->
            val groupFamily = group.jsonObject.getValue("family").jsonPrimitive.content
            group.jsonObject.getValue("styles").jsonArray.map { it.jsonObject to groupFamily }
        }.associateBy { (style, _) -> style.getValue("name").jsonPrimitive.content }

        assertEquals(tokenStyles.keys, codeStyles.keys, "Type style names in tokens.json and in the code differ")
        for ((name, entry) in tokenStyles) {
            val (token, groupFamily) = entry
            val code = codeStyles.getValue(name)
            val family = token["family"]?.jsonPrimitive?.content ?: groupFamily
            assertEquals(families.getValue(family), code.fontFamily, "$name font family")
            assertEquals(token.px("fontSize"), code.fontSize.value, "$name font size")
            assertEquals(token.px("lineHeight"), code.lineHeight.value, "$name line height")
            assertEquals(token.getValue("fontWeight").jsonPrimitive.int, code.fontWeight?.weight, "$name font weight")
            assertEquals(token["letterSpacing"]?.let { token.px("letterSpacing") } ?: 0f, code.letterSpacing.value, "$name letter spacing")
        }
    }

    @Test
    fun everyRadiusAndSpacingStepMatchesTheCode() {
        fun CornerBasedShape.radius() = topStart.toPx(Size(1000f, 1000f), Density(1f))
        val codeRadii = mapOf(
            "radius-xs" to AppShapes.extraSmall.radius(),
            "radius-sm" to AppShapes.small.radius(),
            "radius-md" to AppShapes.medium.radius(),
            "radius-lg" to AppShapes.large.radius(),
            "radius-xl" to AppShapes.extraLarge.radius(),
        )
        val spacing = Spacing()
        val codeSpacing = mapOf(
            "space-1" to spacing.space1.value,
            "space-2" to spacing.space2.value,
            "space-3" to spacing.space3.value,
            "space-4" to spacing.space4.value,
            "space-6" to spacing.space6.value,
            "space-8" to spacing.space8.value,
        )

        // radius-full (pill) has no Material 3 role; the components set it.
        val radii = tokenList("radius").filterKeys { it != "radius-full" }
        assertEquals(radii.keys, codeRadii.keys, "Radius names in tokens.json and in the code differ")
        radii.forEach { (name, token) -> assertEquals(token.px("value"), codeRadii.getValue(name), name) }

        val steps = tokenList("spacing")
        assertEquals(steps.keys, codeSpacing.keys, "Spacing names in tokens.json and in the code differ")
        steps.forEach { (name, token) -> assertEquals(token.px("value"), codeSpacing.getValue(name), name) }
    }

    @Test
    fun everyLayoutValueMatchesTheCode() {
        val layout = Layout()
        val codeLayout = mapOf(
            "breakpoint-medium" to layout.breakpointMedium.value,
            "breakpoint-three-columns" to layout.breakpointThreeColumns.value,
            "breakpoint-expanded" to layout.breakpointExpanded.value,
            "content-max-width" to layout.contentMaxWidth.value,
            "dialog-max-width" to layout.dialogMaxWidth.value,
            "side-panel-width" to layout.sidePanelWidth.value,
            "rail-width" to layout.railWidth.value,
            "touch-target" to layout.touchTarget.value,
            "icon" to layout.icon.value,
            "icon-small" to layout.iconSmall.value,
            "badge" to layout.badge.value,
            "choice-card-min-height" to layout.choiceCardMinHeight.value,
            "button-compact-height" to layout.buttonCompactHeight.value,
            "button-min-width" to layout.buttonMinWidth.value,
            "progress-bar-height" to layout.progressBarHeight.value,
            "step-dot" to layout.stepDot.value,
            "border-thin" to layout.borderThin.value,
            "border-thick" to layout.borderThick.value,
            "logo-large" to layout.logoLarge.value,
            "logo-small" to layout.logoSmall.value,
            "path-line" to layout.pathLine.value,
            "path-node" to layout.pathNode.value,
            "path-node-block" to layout.pathNodeBlock.value,
            "path-node-final" to layout.pathNodeFinal.value,
            "path-group-marker" to layout.pathGroupMarker.value,
            "path-lock-badge" to layout.pathLockBadge.value,
            "path-node-small" to layout.pathNodeSmall.value,
            "progress-ring" to layout.progressRing.value,
            "progress-ring-large" to layout.progressRingLarge.value,
            "topic-card-min-height" to layout.topicCardMinHeight.value,
            "progress-ring-stroke" to layout.progressRingStroke.value,
            "goal-ring" to layout.goalRing.value,
            "goal-ring-stroke" to layout.goalRingStroke.value,
            "week-dot" to layout.weekDot.value,
            "accent-bar" to layout.accentBar.value,
            "answer-option-min-height" to layout.answerOptionMinHeight.value,
            "true-false-card-min-height" to layout.trueFalseCardMinHeight.value,
            "gap-slot-min-width" to layout.gapSlotMinWidth.value,
            "gap-field-width" to layout.gapFieldWidth.value,
            "gap-slot-height" to layout.gapSlotHeight.value,
            "code-box-height" to layout.codeBoxHeight.value,
            "code-box-max-width" to layout.codeBoxMaxWidth.value,
        )

        val values = tokenList("layout")
        assertEquals(values.keys, codeLayout.keys, "Layout names in tokens.json and in the code differ")
        values.forEach { (name, token) -> assertEquals(token.px("value"), codeLayout.getValue(name), name) }
    }

    @Test
    fun everyMotionValueMatchesTheCode() {
        val motion = Motion()
        val codeMotion = mapOf(
            "duration-short" to motion.durationShort.toFloat(),
            "duration-medium" to motion.durationMedium.toFloat(),
            "stagger-step" to motion.staggerStep.toFloat(),
            "slide-offset" to motion.slideOffset.value,
            "press-scale" to motion.pressScale,
        )
        val values = tokenList("motion")
        assertEquals(values.keys - "easing-standard", codeMotion.keys, "Motion names in tokens.json and in the code differ")
        values.filterKeys { it != "easing-standard" }.forEach { (name, token) ->
            val raw = token.getValue("value").jsonPrimitive.content.removeSuffix("ms").removeSuffix("px")
            assertEquals(raw.toFloat(), codeMotion.getValue(name), name)
        }

        // the one easing curve: cubic-bezier(a, b, c, d) of the token is the curve of the code
        val (a, b, c, d) = Regex("cubic-bezier\\(([^)]*)\\)")
            .find(values.getValue("easing-standard").getValue("value").jsonPrimitive.content)!!.groupValues[1]
            .split(",").map { it.trim().toFloat() }
        val expected = CubicBezierEasing(a, b, c, d)
        for (t in listOf(0f, 0.1f, 0.25f, 0.5f, 0.75f, 0.9f, 1f)) {
            assertEquals(expected.transform(t), motion.easing.transform(t), 0.0001f, "easing at $t")
        }
    }

    @Test
    fun theReducedMotionRuleOfTheTokensIsWhatTheCodeDoes() {
        val rule = tokens().getValue("motion").jsonObject.getValue("reducedMotion").jsonObject
        assertEquals(0, rule.getValue("durationScale").jsonPrimitive.int)
        val reduced = Motion(reduced = true)
        assertEquals(0, reduced.duration(reduced.durationShort))
        assertEquals(0, reduced.duration(reduced.durationMedium))
    }

    @Test
    fun gapSlotHeightMeetsTouchTarget() {
        val layout = Layout()
        assertTrue(layout.gapSlotHeight >= layout.touchTarget)
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun serifFontFamilyRegistersBoldWeight() = runComposeUiTest {
        lateinit var family: FontFamily
        setContent { family = serifFontFamily() }
        waitForIdle()

        val listFamily = assertIs<FontListFontFamily>(family)
        val weights = listFamily.fonts.map { it.weight }.toSet()
        assertTrue(FontWeight.Normal in weights)
        assertTrue(FontWeight.SemiBold in weights)
        assertTrue(FontWeight.Bold in weights)
    }

    private fun tokenList(family: String): Map<String, JsonObject> =
        tokens().getValue(family).jsonObject.getValue("tokens").jsonArray
            .associate { it.jsonObject.getValue("name").jsonPrimitive.content to it.jsonObject }

    private fun tokens() = Json.parseToJsonElement(File("../docs/design-system/tokens.json").readText()).jsonObject

    private fun JsonObject.px(key: String): Float = getValue(key).jsonPrimitive.content.removeSuffix("px").toFloat()

    private fun Color.toHex(): String = "#%06x".format(toArgb() and 0xFFFFFF)
}
