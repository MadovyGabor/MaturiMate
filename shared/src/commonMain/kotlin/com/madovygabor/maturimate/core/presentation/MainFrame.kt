package com.madovygabor.maturimate.core.presentation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.madovygabor.maturimate.core.presentation.utils.snackbar.LocalBottomBarHeight
import androidx.navigation3.runtime.NavKey
import com.madovygabor.maturimate.core.presentation.theme.AppTheme
import com.madovygabor.maturimate.core.presentation.navigation.Route
import com.madovygabor.maturimate.core.presentation.navigation.MainFrame.TOP_LEVEL_NAVBAR_DESTINATIONS
import com.madovygabor.maturimate.core.presentation.theme.layout
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.tooling.preview.Preview


// MainFrame composable that provides responsive bottom or side navigation based on screen size.
/**
 * The frame of the main screens: a side rail on a wide window, a bottom bar on a narrow one. The [content] always sits
 * at the same place of the tree and only the rail or the bar is swapped around it, so a rotation or a window resized
 * across the breakpoint keeps every saved state inside it (the tabs' stacks, the settings' open page, scroll positions).
 */
@Composable
fun MainFrame(
    selectedKey: NavKey,// The currently selected navigation key
    onSelectedKey: (NavKey) -> Unit,// Callback when a navigation item is selected
    content: @Composable () -> Unit
) {
    BoxWithConstraints {
        // Determine if the device is considered a desktop based on maxWidth
        val isDesktop = maxWidth > MaterialTheme.layout.breakpointMedium
        // a tablet keeps the tabs in the middle of the rail; a wide window starts them at the top
        val railAtTop = maxWidth >= MaterialTheme.layout.breakpointExpanded
        // the height of the bottom bar: the content ends above it and the snackbar sits on it
        var barHeight by remember { mutableStateOf(0.dp) }

        Row(Modifier.fillMaxSize().then(if (isDesktop) Modifier.systemBottomPadding() else Modifier)) {
            if (isDesktop) {
                SideRail(selectedKey, onSelectedKey, railAtTop)
            }
            Column(Modifier.weight(1f).fillMaxHeight()) {
                // The main content area: the same slot in both layouts
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .consumeWindowInsets(PaddingValues(bottom = if (isDesktop) 0.dp else barHeight)),
                ) {
                    content()
                }
                if (!isDesktop) {
                    BottomBar(selectedKey, onSelectedKey, onHeight = { barHeight = it })
                }
            }
        }
    }
}

/** The side rail of a wide window. */
@Composable
private fun SideRail(selectedKey: NavKey, onSelectedKey: (NavKey) -> Unit, railAtTop: Boolean) {
    NavigationRail(
        modifier = Modifier.width(MaterialTheme.layout.railWidth),
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        header = { /* Application logo */ }
    ) {
        // centered on a tablet, from the top on a wide window
        if (!railAtTop) Spacer(Modifier.weight(1f))

        // Dynamically create navigation items from the TOP_LEVEL_NAV_ITEMS map
        TOP_LEVEL_NAVBAR_DESTINATIONS.forEach { (topLevelDestination, data) ->

            // Determine if the current item is selected
            val isSelected = selectedKey == topLevelDestination
            val iconToShow = if (isSelected) data.selectedIcon else data.icon

            NavigationRailItem(
                selected = selectedKey == topLevelDestination,
                onClick = { onSelectedKey(topLevelDestination) },
                icon = { Icon(iconToShow, contentDescription = null) },
                label = { Text(stringResource(data.title)) },
                colors = NavigationRailItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    selectedTextColor = MaterialTheme.colorScheme.onBackground,
                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                ),
            )
        }
        if (!railAtTop) Spacer(Modifier.weight(1f))
    }
}

/** The bottom bar of a narrow window; [onHeight] gets its measured height. */
@Composable
private fun BottomBar(selectedKey: NavKey, onSelectedKey: (NavKey) -> Unit, onHeight: (Dp) -> Unit) {
    // the snackbar of the app sits above the bar: it reads the bar's height, and the bar is gone when this layout is
    val bottomBarHeight = LocalBottomBarHeight.current
    val density = LocalDensity.current
    DisposableEffect(bottomBarHeight) {
        onDispose {
            bottomBarHeight.value = 0.dp
            onHeight(0.dp)
        }
    }

    NavigationBar(
        modifier = Modifier.onSizeChanged {
            val height = with(density) { it.height.toDp() }
            bottomBarHeight.value = height
            onHeight(height)
        },
        containerColor = MaterialTheme.colorScheme.surfaceContainer
    ) {
        // Dynamically create navigation items from the TOP_LEVEL_NAVBAR_DESTINATIONS map
        TOP_LEVEL_NAVBAR_DESTINATIONS.forEach { (topLevelDestination, data) ->
            // Determine if the current item is selected
            val isSelected = selectedKey == topLevelDestination
            val iconToShow = if (isSelected) data.selectedIcon else data.icon

            NavigationBarItem(
                selected = selectedKey == topLevelDestination,
                onClick = { onSelectedKey(topLevelDestination) },
                icon = { Icon(iconToShow, contentDescription = null) },
                label = { Text(stringResource(data.title)) },
                // the gold pill of the design system, not the brown of the Material default
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    selectedTextColor = MaterialTheme.colorScheme.onBackground,
                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                ),
            )
        }
    }
}

@Preview(showBackground = true)
@Preview(showBackground = true, widthDp = 1920, heightDp = 1080)
@Composable
fun AppPreview() {
    AppTheme(darkTheme = true) {
        MainFrame (
            selectedKey = Route.Main.Subject,
            onSelectedKey = {},
            content = {}
        )
    }
}