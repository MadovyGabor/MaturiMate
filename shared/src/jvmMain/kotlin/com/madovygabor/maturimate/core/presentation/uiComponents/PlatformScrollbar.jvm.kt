package com.madovygabor.maturimate.core.presentation.uiComponents

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.ScrollbarStyle
import androidx.compose.foundation.VerticalScrollbar
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.rememberScrollbarAdapter
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.madovygabor.maturimate.core.presentation.theme.layout
import com.madovygabor.maturimate.core.presentation.theme.motion
import com.madovygabor.maturimate.core.presentation.theme.spacing

@Composable
actual fun PlatformVerticalScrollbar(scrollState: ScrollState, modifier: Modifier) {
    VerticalScrollbar(
        adapter = rememberScrollbarAdapter(scrollState),
        modifier = modifier,
        style = appScrollbarStyle(),
    )
}

@Composable
actual fun PlatformVerticalScrollbar(listState: LazyListState, modifier: Modifier) {
    VerticalScrollbar(
        adapter = rememberScrollbarAdapter(listState),
        modifier = modifier,
        style = appScrollbarStyle(),
    )
}

@Composable
private fun appScrollbarStyle(): ScrollbarStyle {
    val colors = MaterialTheme.colorScheme
    val motion = MaterialTheme.motion
    return ScrollbarStyle(
        minimalHeight = MaterialTheme.layout.touchTarget,
        thickness = MaterialTheme.spacing.space2,
        shape = MaterialTheme.shapes.small,
        hoverDurationMillis = motion.duration(motion.durationShort),
        unhoverColor = colors.outlineVariant,
        hoverColor = colors.outline,
    )
}
