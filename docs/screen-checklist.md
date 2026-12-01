# Screen checklist

One row per screen, filled in when a slice closes ([review-procedure.md](review-procedure.md) step 9, roadmap 13.1). A cell is ticked only when it was seen: on a device or emulator, or by a screen test that checks it. An empty cell is not checked yet, not "fine".

**Columns:** *Works*: the normal path. *Empty*: the empty state. *Error*: a failure (offline, a refused save, a wrong code) is shown in words. *Phone / Tablet / Desktop*: the layout at that size (tablet = a phone in landscape or a window between the breakpoints). *Dark*: the dark theme. *A11y*: screen-reader labels, roles, 48 dp targets, the largest font. *Motion*: the animations, and instant with reduced motion.

**Sources:** E = seen on the Android emulator (`emulator-5554`, phone 1080x2400, hu-HU phone) in the final review or its fixes (2026-11-29); S = screenshots of the UI rounds (`llm/outputs/screenshots/S1-S5-ui/after/`, `S5-settings/after/`); T = a screen test in `shared/src/jvmTest`. "n/a" = the screen has no such state.

## S1 to S5: frame, onboarding, account, reminder, settings

| Screen | Works | Empty | Error | Phone | Tablet | Desktop | Dark | A11y | Motion | Notes |
| :--- | :-: | :-: | :-: | :-: | :-: | :-: | :-: | :-: | :-: | :--- |
| App start, splash, load error (S1) | E | n/a | T | E | | | | | | `AppLoadErrorScreen` covered by `AppViewModelTest`; the splash waits for the start screen |
| Main frame: tabs, rail (S1) | E, T | n/a | n/a | E | E | T | | | | the content keeps its state across the narrow and wide layout (F1, `MainFrameScreenTest`) |
| Welcome (S2) | S, T | n/a | n/a | S | | | S | | | |
| Language (S2) | S, T | n/a | | S | | | | | | `language_sk` wording waits for a native speaker |
| Role (S2) | S, T | n/a | | S | | | | | | |
| Subjects (S2) | T | | | | | | | | | the teacher's text in the onboarding: `subjects_why_teacher` |
| Exam date (S2) | S, T | n/a | | S | | | S | | | |
| Daily goal (S2) | T | n/a | | | | | | | | |
| Reminder step (S4) | T | n/a | | | | | | | | not shown on the desktop |
| Plan (S2) | S, T | n/a | n/a | S | | | | | | Slovak at the largest font: not checked |
| Account form (S3) | S, T | n/a | S, T | S | | | S | | | Google button in both themes (S) |
| 6-digit code step (S3) | S, T | n/a | S, T | S | | | S | T | | code field semantics in `AppCodeFieldTest` |
| Sign-in, password reset (S3) | S, T | n/a | T | S | | | | | | |
| Settings list (S5) | E, S, T | n/a | | E, S | E | | S | | | language switch in place keeps the scroll position (E) |
| Settings: role page (S5) | E, T | n/a | | E | E | | | | | the role is saved with the subjects; Back keeps the old role (F5) |
| Settings: school language page (S5) | T | n/a | T | | | | | | | |
| Settings: subjects page (S5) | E, S, T | | | E, S | | | | | | teacher text (F9) |
| Settings: exam date page (S5) | T | n/a | | | | | | | | |
| Settings: daily goal page (S5) | E, T | n/a | | E | E | | | | | rotation keeps the open page and the choice (F1, E) |
| Settings: reminder page (S5) | T | n/a | | | | | | | | |
| Settings: password page (S5) | S, T | n/a | T | S | | | | | | code step only when the server asks; no real account on the emulator |
| Settings: delete page (S5) | T | n/a | T | | | | | | | |
| Settings: dialogs (name, app language, reset, sign-out, export) (S5) | E, S, T | n/a | T | E, S | | | S | | | sign-out dialog in dark (S) |
| Snackbar (all) | S, T | n/a | S | S | | | S | T | | no message after an app-language change (F6) |
| Test screen chips (outside the slice, changed by it) | T | n/a | n/a | T | | | | T | | a long answer option wraps at 200 % font (F3, `TestScreenTest`) |

## Not checked yet (for the close of S1 to S5)

- Desktop: every screen (only the frame by a test).
- Tablet sizes other than a phone in landscape.
- Dark theme of the onboarding questions not listed above, and of the settings edit pages.
- Screen reader walk (TalkBack) and the largest font on a device.
- Reduced motion on a device (`animator_duration_scale 0`) after the fixes.
- A fresh onboarding on a cleared phone, and every flow that needs a real account (sign-up, password change, deletion, sign-out, Google).
