package com.madovygabor.maturimate.core.presentation.uiComponents

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import com.madovygabor.maturimate.core.presentation.theme.spacing
import com.madovygabor.maturimate.core.presentation.utils.TextBlock
import com.madovygabor.maturimate.core.presentation.utils.richText
import com.madovygabor.maturimate.core.presentation.utils.textBlocks

/**
 * Text of the content in the given [style]: paragraphs (blank line) and lists one under the other, `**bold**` and
 * `*italic*` styled (docs/design-system/components/RichText.md).
 */
@Composable
fun AppRichText(
    text: String,
    style: TextStyle,
    modifier: Modifier = Modifier,
    color: Color = LocalContentColor.current,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.space3)) {
        textBlocks(text).forEach { block ->
            when (block) {
                is TextBlock.Paragraph -> Text(richText(block.text), style = style, color = color)
                is TextBlock.Bullets -> ListItems(block.items, style, color) { "•" }
                is TextBlock.Numbered -> ListItems(block.items, style, color) { "${it + 1}." }
            }
        }
    }
}

@Composable
private fun ListItems(items: List<String>, style: TextStyle, color: Color, marker: (Int) -> String) {
    Column(verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.space1)) {
        items.forEachIndexed { index, item ->
            Row(
                modifier = Modifier.semantics(mergeDescendants = true) {},
                horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.space2),
            ) {
                Text(marker(index), style = style, color = color)
                Text(richText(item), style = style, color = color, modifier = Modifier.weight(1f))
            }
        }
    }
}
