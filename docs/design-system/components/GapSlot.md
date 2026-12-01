# GapSlot

A gap in a sentence that is filled from a word list. Empty it shows its number; a tap on a word chip under the sentence fills the first empty gap, and a tap on a filled gap empties it again.

- **The caller provides:** the number of the gap, the word in it (null while empty), an optional screen-reader `description` ("2. hézag"), the state, `enabled`, and the click handler.
- Empty: `surface-container-lowest`, `border-thin` `outline`, the number in `on-surface-variant`, and an empty `stateDescription`. Filled: `primary-container` with a `primary` border and the word. After checking: `success-container` with a `success` border and check icon (right) or `error-container` with an `error` border and X icon (wrong), plus a localized `stateDescription`.
- `radius-sm` corners, at least `gap-slot-height` (48 dp) tall and `gap-slot-min-width` (96 dp) wide, `label-large` text, and a keyboard `focusRing`.
- Compose: `AppGapSlot` in `core/presentation/uiComponents/AppGapSlot.kt`; the gaps and the words of the sentence are laid out by the screen in a flowing row.
