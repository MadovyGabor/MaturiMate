package com.madovygabor.maturimate.core.presentation.uiComponents

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import com.madovygabor.maturimate.core.presentation.theme.spacing
import kotlinx.coroutines.delay
import maturimate.shared.generated.resources.Res
import maturimate.shared.generated.resources.learning_load_error
import maturimate.shared.generated.resources.learning_retry
import org.jetbrains.compose.resources.stringResource

/**
 * Centered error message with a retry button shown when loading a screen's local data fails
 * (docs/design-system/components/LoadError.md).
 */
@Composable
fun AppLoadError(
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    buttonVariant: AppButtonVariant = AppButtonVariant.OUTLINED,
) {
    val spacing = MaterialTheme.spacing
    Column(
        modifier = modifier.fillMaxWidth().padding(vertical = spacing.space6),
        verticalArrangement = Arrangement.spacedBy(spacing.space3),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            stringResource(Res.string.learning_load_error),
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
        )
        AppButton(stringResource(Res.string.learning_retry), onRetry, variant = buttonVariant)
    }
}

/**
 * Centered progress spinner that appears only when loading takes longer than an instant local read
 * (150 ms), avoiding flicker on fast local queries.
 */
@Composable
fun AppDelayedSpinner(modifier: Modifier = Modifier) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(150)
        visible = true
    }
    Box(modifier, contentAlignment = Alignment.Center) {
        if (visible) CircularProgressIndicator()
    }
}
