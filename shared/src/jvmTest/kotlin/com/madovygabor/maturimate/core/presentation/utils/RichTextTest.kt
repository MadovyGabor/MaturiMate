package com.madovygabor.maturimate.core.presentation.utils

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.runDesktopComposeUiTest
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import com.madovygabor.maturimate.core.presentation.theme.AppTheme
import com.madovygabor.maturimate.core.presentation.uiComponents.AppRichText
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class RichTextTest {

    @Test
    fun plainTextIsUnchanged() {
        val text = richText("Egy mondat.")
        assertEquals("Egy mondat.", text.text)
        assertEquals(emptyList(), text.spanStyles)
    }

    @Test
    fun boldAndItalicBecomeSpansAndTheMarkersDisappear() {
        val text = richText("A **szókép** egy *átvitt* használat.")

        assertEquals("A szókép egy átvitt használat.", text.text)
        val (bold, italic) = text.spanStyles
        assertEquals("szókép", text.text.substring(bold.start, bold.end))
        assertEquals(FontWeight.Bold, bold.item.fontWeight)
        assertEquals("átvitt", text.text.substring(italic.start, italic.end))
        assertEquals(FontStyle.Italic, italic.item.fontStyle)
    }

    @Test
    fun multilineNestedBoldItalicAndUnbalancedMarkersWorkSafely() {
        val multiline = richText("Első **két\nsor** és *másik\nsor*.")
        assertEquals("Első két\nsor és másik\nsor.", multiline.text)
        assertEquals(2, multiline.spanStyles.size)

        val boldItalic = richText("***mindkettő***")
        assertEquals("mindkettő", boldItalic.text)
        assertTrue(boldItalic.spanStyles.any { it.item.fontWeight == FontWeight.Bold })
        assertTrue(boldItalic.spanStyles.any { it.item.fontStyle == FontStyle.Italic })

        val nested = richText("**félkövér *dőlt* vége**")
        assertEquals("félkövér dőlt vége", nested.text)
        assertTrue(nested.spanStyles.any { it.item.fontWeight == FontWeight.Bold && nested.text.substring(it.start, it.end) == "félkövér dőlt vége" })
        assertTrue(nested.spanStyles.any { it.item.fontStyle == FontStyle.Italic && nested.text.substring(it.start, it.end) == "dőlt" })

        assertEquals("**b*", richText("**b*").text)
        assertEquals("a *b", richText("a *b").text)
    }

    @Test
    fun anUnclosedMarkerStaysAsWritten() {
        assertEquals("a *b", richText("a *b").text)
    }

    @Test
    fun gapsSplitTheTextAndIgnoreOverflowNumbers() {
        assertEquals(
            listOf(
                TextPart.Text("A metafora két dolgot "), TextPart.Gap(1), TextPart.Text(", a hasonlat "), TextPart.Gap(2), TextPart.Text("."),
            ),
            splitGaps("A metafora két dolgot [[1]], a hasonlat [[2]]."),
        )
        assertEquals(listOf(TextPart.Gap(1), TextPart.Gap(2)), splitGaps("[[1]][[2]]"))
        assertEquals(listOf(TextPart.Text("Nincs hézag.")), splitGaps("Nincs hézag."))
        assertEquals(listOf(TextPart.Text("Túl nagy [[999999999999]] szám")), splitGaps("Túl nagy [[999999999999]] szám"))
        assertEquals(
            listOf(TextPart.Text("Előbb [[999999999999]] majd "), TextPart.Gap(1)),
            splitGaps("Előbb [[999999999999]] majd [[1]]"),
        )
    }

    @Test
    fun wordsAreCountedWithoutTheMarkers() {
        assertEquals(4, wordCount("A **szókép** egy *átvitt*"))
        assertEquals(0, wordCount("  "))
        assertEquals(4, wordCount("- egy két\r\n- három négy"))
    }

    @Test
    fun listsAreRecognisedByTheirLinesIncludingCrlfAndProseTransitions() {
        assertEquals(
            listOf(
                TextBlock.Paragraph("Bevezető."),
                TextBlock.Bullets(listOf("egy", "**kettő**")),
                TextBlock.Numbered(listOf("első", "második")),
                TextBlock.Paragraph("- egy\n1. vegyes"),
            ),
            textBlocks("Bevezető.\r\n\r\n- egy\r\n- **kettő**\r\n\r\n1. első\r\n2. második\r\n\r\n- egy\r\n1. vegyes"),
        )
        assertEquals(
            listOf(TextBlock.Paragraph("Bevezető:"), TextBlock.Bullets(listOf("első", "második"))),
            textBlocks("Bevezető:\n- első\n- második"),
        )
    }

    @Test
    fun aNumberedLineIsAnItemOnlyInARunThatCountsUpFromOne() {
        // a year or an ordinal at the start of a paragraph is normal text
        assertEquals(listOf(TextBlock.Paragraph("1848. március 15-én kitört a forradalom.")), textBlocks("1848. március 15-én kitört a forradalom."))
        assertEquals(listOf(TextBlock.Paragraph("19. ének\n20. ének")), textBlocks("19. ének\n20. ének"))
        // a run must start at 1 and count up by one
        assertEquals(listOf(TextBlock.Paragraph("2. második\n3. harmadik")), textBlocks("2. második\n3. harmadik"))
        assertEquals(
            listOf(TextBlock.Numbered(listOf("első", "második")), TextBlock.Paragraph("4. negyedik")),
            textBlocks("1. első\n2. második\n4. negyedik"),
        )
        assertEquals(
            listOf(TextBlock.Paragraph("Bevezető:"), TextBlock.Numbered(listOf("első", "második", "harmadik"))),
            textBlocks("Bevezető:\n1. első\n2. második\n3. harmadik"),
        )
        // the list markers are not cut off a year in the plain text
        assertEquals("1848. március", plainText("1848. március"))
        assertEquals("első második", plainText("1. első\n2. második"))
    }

    @Test
    fun aDashWithoutSpaceIsNotAListMarker() {
        assertEquals(listOf(TextBlock.Paragraph("-5 fok")), textBlocks("-5 fok"))
        assertEquals("egy kettő", plainText("- egy\r\n- kettő"))
    }

    @Test
    fun listItemMergesBulletAndTextSemantics() = runDesktopComposeUiTest {
        setContent {
            AppTheme {
                AppRichText("- első elem\n- második", MaterialTheme.typography.bodyLarge)
            }
        }
        val text = onNodeWithText("első elem", substring = true).fetchSemanticsNode().config.getOrNull(SemanticsProperties.Text)
        assertEquals(listOf("•", "első elem"), text?.map { it.text })
    }
}
