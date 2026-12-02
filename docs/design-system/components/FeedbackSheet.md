# FeedbackSheet

The sheet at the bottom of a task after the answer is checked.

- **The caller provides:** whether the answer is right, the title ("Helyes!", "Nem egészen."), the lines (an optional bold label and a text: the right answer, "Miért nem ez?", the explanation), the button ("Tovább", "Eredmény") with its handler, and optional `floating` mode for wide desktop cards.
- Calm `surface-container` background with `on-background` text, a `4 dp` top semantic accent bar (`success` or `error`), a circular `success-container` / `error-container` Check or X badge beside the title, and the standard primary gold `AppButton` CTA.
- `radius-xl` on the top corners and no radius at the bottom when docked (`floating = false`), or `radius-lg` with a thin `outline-variant` border when `floating = true`. `space-4` padding, `space-3` between sections. The explanation lines scroll inside a weighted `verticalScroll` column so the bottom button stays reachable on small screens or at large font sizes. Lines are `body-medium` in `on-surface-variant`; the texts are the text format of the content (`**bold**`, `*italic*`).
- Compose: `AppFeedbackSheet` in `core/presentation/uiComponents/AppFeedbackSheet.kt`.
