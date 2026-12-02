# AnswerOption

One option of a multiple-choice task, with a letter key. After checking it shows a correct or wrong state.

- **The caller provides:** the letter (empty string `""` renders an outlined empty square badge for an unpicked step of an ordering task; `null` hides the badge), the answer text, the state (`DEFAULT`, `SELECTED`, `CORRECT`, `WRONG`, `DIMMED`) and the click handler.
- `DEFAULT`: `surface-container-lowest` background (subtle `surface-container-low` on hover), `outline` border.
- `SELECTED`: 2 dp `primary` border, `primary-container` background.
- `CORRECT`: 2 dp `success` border, calm blended `success-container` (32% over `surface-container-lowest`) background, `on-background` text, `success-container` badge, `success`-tinted check icon.
- `WRONG`: 2 dp `error` border, calm blended `error-container` (32% over `surface-container-lowest`) background, `on-background` text, `error-container` badge, `error`-tinted X icon.
- `DIMMED`: the default look at reduced opacity, for the options that are neither the chosen nor the right one after checking.
- The state is never shown by color alone: `CORRECT` and `WRONG` add a check/X icon and a localized TalkBack `stateDescription`. After a wrong choice the right option is also shown as `CORRECT`. Colors animate over `duration-short` (`MaterialTheme.motion`) and presses use `pressScale`.
- `radius-md` corners, at least `answer-option-min-height` (56 dp) tall, `body-large` text, and a keyboard `focusRing`. Options are `space-3` apart.
- Compose: `AppAnswerOption` in `core/presentation/uiComponents/AppAnswerOption.kt` (with `AnswerState`, shared with the true-or-false card); a radio button for accessibility.
