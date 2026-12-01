# GapField

A gap in a sentence that is filled by typing: a small text field in the line of text.

- **The caller provides:** the value, the change handler, a description for screen readers ("2. hézag") and, after checking, the state.
- `surface-container-lowest` with a `border-thin` `outline` border while writing; after checking `success-container` with a `success` border and check icon (right) or `error-container` with an `error` border and X icon (wrong), a localized `stateDescription`, and the field is read-only.
- `radius-sm` corners, at least `gap-field-width` (128 dp) wide and `gap-slot-height` (48 dp) tall, `body-large` text, and a keyboard `focusRing`. The keyboard's action defaults to `ImeAction.Next` (configurable with `imeAction` / `onImeAction`, e.g. `Done` on the last gap).
- Compose: `AppGapField` in `core/presentation/uiComponents/AppGapField.kt` (a `BasicTextField`).
