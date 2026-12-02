# LoadError

Centered error message with a retry action (`AppLoadError`), paired with `AppDelayedSpinner` for loading states.

- **The caller provides:** `onRetry` callback and optional `buttonVariant` (`AppButtonVariant.OUTLINED` by default for inline tab errors, `AppButtonVariant.FILLED` on full-screen modal flows like lessons or tests).
- **Layout:** full-width centered column with `space-6` vertical padding and `space-3` spacing between the `bodyLarge` message (`learning_load_error`) and the `AppButton` (`learning_retry`).
- **Delayed spinner:** `AppDelayedSpinner` waits 150 ms before showing `CircularProgressIndicator` so instant local SQLite reads do not flash a spinner.
- **Compose:** `AppLoadError` and `AppDelayedSpinner` in `core/presentation/uiComponents/AppLoadError.kt`.
