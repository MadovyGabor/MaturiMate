package com.madovygabor.maturimate.core.presentation.uiComponents

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

@Composable
actual fun PlatformVerticalScrollbar(scrollState: ScrollState, modifier: Modifier) = Unit

@Composable
actual fun PlatformVerticalScrollbar(listState: LazyListState, modifier: Modifier) = Unit
