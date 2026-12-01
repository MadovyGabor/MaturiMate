# ChoiceChip

A short option from a small set, for example the daily goal, the English level or the language.

- **The caller provides:** the label, whether it is selected, `enabled`, and the click handler.
- Default: `outline` border, `on-background` text. Disabled: dimmed and non-clickable in semantics.
- Selected: `primary-container` background, `on-primary-container` text, check icon.
- Choosing a chip fades its colors over `duration-short`; a press shrinks it to `press-scale`. With reduced motion both are instant.
- `radius-sm` corners, at least `touch-target` (48 dp) tall, with a keyboard `focusRing`. Chips are `space-2` apart.
- A long label (an answer option of a test) wraps onto more lines instead of being cut, with `space-2` above and below it; a short label looks as before (one line, centered).
- Compose: `AppChoiceChip` in `core/presentation/uiComponents/AppChoiceChip.kt` (a radio-button chip at least `touch-target` tall, with draw-phase color/border animations).
