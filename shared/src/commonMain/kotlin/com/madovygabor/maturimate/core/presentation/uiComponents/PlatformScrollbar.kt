package com.madovygabor.maturimate.core.presentation.uiComponents

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/** Platform vertical scrollbar shown alongside scrollable content on desktop; no-op on touch platforms. */
@Composable
expect fun PlatformVerticalScrollbar(
    scrollState: ScrollState,
    modifier: Modifier = Modifier,
)

/** Platform vertical scrollbar for a [LazyListState]; no-op on touch platforms. */
@Composable
expect fun PlatformVerticalScrollbar(
    listState: LazyListState,
    modifier: Modifier = Modifier,
)
