# ProgressCard

A big card of a list the student picks from: a subject, a part, a topic. It shows what it is and how far the student has got, so the list tells where to go on.

- **The caller provides:** the name, an optional line about it (what the part is about), a line about what is in it ("2 téma · 8 lépés", "2 lecke · 3 teszt"), either linear progress (`CardProgress`, the bar and its value as text, "2 / 8") or circular `RingProgress` (`AppProgressRing`), and the click handler. A card that cannot be opened (a subject without content) gets a tag ("Hamarosan") instead of the arrow and no click handler.
- `surface-container-low` (animating to `surface-container` with `outline` border and `4 dp` chevron nudge on desktop hover, and `pressScale` on press) with a `border-thin` `outline-variant` border, `radius-lg` corners, `space-4` padding (`space-3` when `compact`), at least `choice-card-min-height` (64 dp; `56 dp` when `compact`) tall. The name is `title-large` (`title-medium` when `compact`), the lines under it `body-medium` in `on-surface-variant`.
- The bar is `brand-gold` (with optional `initialFraction` for delta animation and `description` for screen readers) and always has its value as text beside it (`label-large`), because gold on the light track has low contrast.
- A card without a click handler sits flat on `background` with `on-surface-variant` text and `outline-variant` border; clickable cards draw a keyboard `focusRing` around their outer `radius-lg` shape.
- When `selected` is true (active selection in a two-pane list), the card uses `primary-container` with `on-primary-container` text and a `border-thick` `primary` border.
- Compose: `AppProgressCard` in `core/presentation/uiComponents/AppProgressCard.kt`.
