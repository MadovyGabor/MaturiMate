
> **Updated 2026-11-13:** Milestones 13 and 14 are merged into one: review, optimization and UI refinement are done slice by slice, in sixteen small slices ([review-slices.md](review-slices.md)), with a fixed order of nine steps ([review-procedure.md](review-procedure.md)). The old 14.1 to 14.5 are steps of every slice; the phone-test bugs (was 13.5) sit in the slices they belong to (S1 to S3); the former 13.1 to 13.4 are the closing round (S16).
>
> **Updated 2026-11-10:** Milestone 11 is the database review and freeze only (done); its steps are plain points 11.1 to 11.8 (were 11.1a to 11.1h). The open bugs from the phone tests (was 11.2) moved to 13.5, and 12.2 is gone from Milestone 12 because 11.8 did it. The "Was 11.x" notes on steps of Milestones 12 and 15 refer to the numbers of Milestone 11 before this change. The release key and Play Console, crash reports, the legal drafts and the Supabase operations (was 11.3 to 11.6) moved to the start of Milestone 15 (15.1 to 15.4), because they only matter when there is something to give to testers. The Play Console app is created already.
>
> **Updated 2026-11-06 (staged release):** the plan from Milestone 10 on is redrawn: Hungarian content first, then the groundwork (11), the sync and download (12), code review (13) and UI refinement (14), all before the alpha (15); then the closed beta (16), the other subjects as downloadable packs (17), the open beta (18) and the release in September 2027 (19). Steps of finished milestones keep their old numbers; each new step says "Was …". Reasons in [DECISIONS](../content/DECISIONS.md).
>
> **Updated 2026-11-03 (reordered):** the milestones after 7 are redrawn: 8 home screen and streak, 9 navigation, profile and settings, 9a practice, 10 Hungarian content, 11 sync and content download, 12 beta, polish and public release. The exam-style practice milestone is dropped. Old step numbers are noted in each step as "Was …". Reasons in [DECISIONS](../content/DECISIONS.md).
>
> **Updated 2026-11-03 (later):** Milestone 7 is done with steps 7.0 to 7.5. The content path with the starter pack (was 7.6) and the required sign-in after the first lesson (was 7.8) moved to Milestone 11 (11.4 and 11.5), because they only matter before the release. The reading passage view (was 7.7) is dropped for now: there are no reading comprehension tasks in the first material; it comes back with an extension of the content model when such tasks are added.
>
> **Updated 2026-11-03:** Milestone 7 is redrawn after the prototype of the learning screens: it starts with Hungarian only, works from sample content that goes through the real importer, and has more, smaller steps (7.1 to 7.5). Slovak, English and Mathematics follow in Milestone 17. The reasons are in [DECISIONS](../content/DECISIONS.md).
>
> **Updated 2026-11-01:** the toolchain update (AGP 9) becomes Milestone 6, before the unit engine; the milestones after it move up by one. The reasons are in [DECISIONS](../content/DECISIONS.md).
>
> **Updated 2026-10-30:** the design system comes first, and the onboarding comes together with accounts (Supabase). Milestones are split into small steps. The reasons are in [DECISIONS](../content/DECISIONS.md).
>
> **Updated 2026-10-22: change of plan.** The first version (V1) is a micro-learning app with content written for this project (short lessons and practice tasks). Digitising the official exam papers moved to V2 and depends on permission from the exam authority (NIVAM). The reasons are in the [README](../README.md). The milestones of the earlier plan are summarised at the end.

Legend: `[x]` = done; `[/]` = in progress; `[ ]` = planned, not started.

The order below is the working order: core first, then the design system, then onboarding with accounts, then the toolchain update, then the unit engine, the app around the lessons, the Hungarian content, the groundwork, the sync, the code review and UI refinement, and only then the staged release (alpha, closed beta, open beta, release). Each milestone runs on its own branch, and each step is reviewed before the next one starts. Subjects follow one after another: Hungarian first, then Slovak, English and Mathematics.

---

## 0. Baseline on `main`

* [x] **Project scaffolding:** Kotlin 2.2.20, Compose Multiplatform 1.9.1, Koin 4.1.1, Material 3.
* [x] **Adaptive frame (`MainFrame`):** bottom `NavigationBar` below 600 dp and side `NavigationRail` at 600 dp and above.
* [x] **User onboarding:** welcome screen, language selector (HU/SK), English level selector (B1/B2), date picker, and a VPUS/SNI toggle.
* [x] **Profile screen:** graduation countdown, settings saved in DataStore. The subject statistics on this screen are mock data.
* [x] **Initial shells:** subject tab list and multi-stack back stack navigation (static data).
* [x] **Decision:** the VPUS/SNI time extension is dropped. The toggle and its stored value are removed during the onboarding rework (Milestone 5, step 5.1–5.2).

---

## Data architecture (offline-first)

The app works fully offline. There are three databases with clear roles, and a content update never touches the user's progress. Details: [ARCHITECTURE](ARCHITECTURE.md#9-data-architecture).

| Database | Where | Content | Written by |
| :--- | :--- | :--- | :--- |
| Content database (SQLite) | Phone, read-only | Subjects, topics, lessons, tasks | Built from the content files; installed as a whole file |
| User database (SQLite) | Phone | Attempts, progress, streak, settings | The app only |
| Server database (PostgreSQL on Supabase) | Server (local Docker until then) | Accounts and synced progress, plus a copy of the content | Backend; the content importer |

How it works:

* **The content files are the source of truth.** Lessons and tasks are written as files (Markdown and JSON) in a private repository, checked by a validator, and exported into the content database file. The same files are imported into PostgreSQL, because the user tables there reference content rows.
* **Content reaches the phone as a whole file, in two stages.** The app ships only a small starter pack (the first lesson), so the first start and the guest work without a network. After sign-up the app downloads the full content file from private Supabase Storage (served through its CDN) with a short-lived signed link, checks it by version, size and hash, and installs it in place of the starter pack. Newer files arrive the same way, without an app release.
* **Ids never change, rows are never deleted.** All ids are written in the content files. Tasks, lessons and topics are switched off instead of removed, so old attempts never point to nothing. There is no foreign key between the two files on the phone.
* **Accounts arrive with the onboarding (Milestone 5)** through Supabase Auth. Before signing up, a guest's data stays on the phone only (local guest, see [DECISIONS](../content/DECISIONS.md) 2026-10-31). Sync of user data arrives with Milestone 12, before the alpha.
* **One design, two dialects.** The PostgreSQL schema lives in `../supabase/migrations`; changes are new migrations. The SQLite schemas (SQLDelight `.sq` files) repeat it with the same table and column names, only with SQLite types.
* **Passwords** are handled by Supabase Auth. The app holds only the public key; row level security decides which rows a user may read or write.
* **Hosting:** Supabase (PostgreSQL, Auth and Storage in one; check pricing and limits before signing up), with occasional `pg_dump` backups. The connection string stays in `DATABASE_URL`, outside the repository. Media (images, later audio) is stored separately in object storage and downloaded and cached by the app.

The schema is allowed to change freely until the first tester installs the app. From then on, changes to the user database need a migration.

---

## Milestone 1: Core and database

* [x] **1.1. Database design:** the final PostgreSQL schema with 30 tables (`../dbServer/postgres/01_ddl.sql`) and a local PostgreSQL in Docker.
* [x] **1.2. Local databases in the app:** SQLDelight content database (13 tables) and user database (8 tables) in a shared `:database` module, with drivers for Android and desktop. *The numbers were true then; today it is 15 and 10 (plus 2 phone-only state tables) on the phone and 28 on the server.*
* [x] **1.3. Content pipeline:** validator, exporter to the content database file, and importer into PostgreSQL (`../tools/content-pipeline`). The app installs the bundled content file on first start.
* [x] **1.4. Provenance on tasks:** every task and lesson records its source in the content files (own, teacher, AI reviewed by a human, public domain); the validator requires it.
* [x] **1.5. Review of the `database` branch:** its drivers and Gradle setup were reused; its exam-centred schema was replaced. The branch (it contained a digitised official paper) has been deleted.
* [x] **1.6. Repositories:** domain models and repository interfaces for content and progress, with SQLDelight implementations in the data layer.

---

## Milestone 2: Design system in the code

Branch: `feat/theme`. The source is [docs/design-system](design-system/README.md); the Compose theme follows `tokens.json`.

* [x] **2.1.** `Color.kt` and `Theme.kt`: the new light and dark palette on the Material 3 roles; the old teal and the unused contrast variants are removed.
* [x] **2.2.** Extended colors (`brand-gold`, the `success` family, `focus-ring`) in an `ExtendedColors` class provided through a `CompositionLocal`.
* [x] **2.3.** Fonts: Literata and Manrope bundled as resources; `Type.kt` with the type scale and the `reading` style.
* [x] **2.4.** `Shapes` with the radius scale (adds `radius-xs`) and the spacing steps (`MaterialTheme.spacing`). A test checks the theme against `tokens.json`.

Components are not built in advance. Each screen builds the components it needs in `core/presentation/uiComponents/` from theme values, documented in `docs/design-system/components/`, so later screens reuse them. A component catalogue screen comes later, once there are enough components.

---

## Milestone 3: Onboarding design (prototype, no code)

Branch: `feat/onboarding-rework` (Milestones 3 to 5).

* [x] **3.1.** Inspiration: onboarding and sign-up screens of well-known apps, summarised in a few points.
* [x] **3.2.** The order of the screens and where a step can be skipped.
* [x] **3.3.** A clickable prototype in the design system.
* [x] **3.4.** Final Hungarian and Slovak texts.

---

## Milestone 4: Supabase setup

See [DECISIONS](../content/DECISIONS.md) (2026-10-30) for why Supabase.

* [x] **4.1.** Check pricing and free-tier limits; the owner creates the project.
* [x] **4.2a.** Server schema as a Supabase migration (`supabase/migrations`), replacing `dbServer/postgres/01_ddl.sql`: the changes below, row level security enabled on every table (no policies yet), the role catalogue seeded.
* [x] **4.2b.** The same changes in the phone databases (SQLDelight): `user_id` as text, `user_role`, optional birth date, names optional on the phone for guests, and the phone-only `local_user` with the guest id (`LocalUserProvider`). Roles have fixed ids (1 STUDENT … 5 ADMIN) on both sides.
* **4.2 in short.** Schema change: `user_id` becomes a UUID, user tables reference `auth.users`, the own user and password tables are removed (PostgreSQL DDL and SQLDelight). `user_consent` (already in the design) records which terms and privacy version was accepted and when, and the marketing consent; it gets an `AGE_16` type for the age confirmation. `date_of_birth` becomes nullable; the user role is added to the phone database.
* [x] **4.3.** Apply the schema to Supabase; keep the local Docker database in line. Applied through the Supabase connector; the migration file names match the versions Supabase recorded. A second migration fixes the database advisors' findings (fixed `search_path` on the trigger functions, `rls_auto_enable()` not callable through the API, indexes on five foreign keys).
* [x] **4.4.** Row level security policies, with tests (`supabase/tests/rls_test.sql`, run in CI). Signed-in users read and write only their own rows; they can give themselves only the student, learner or teacher role; consents can be added and withdrawn, not rewritten; content reports are resolved by curators and admins; the leaderboard is read-only. Content tables have no policy, so the API does not expose them. Not signed in: no access.
* [x] **4.5.** Enable e-mail and Google sign-in. Anonymous sign-ins stay off. Settings: [supabase-setup.md](../llm/supabase-setup.md).
* [x] **4.7.** E-mail sending through Resend with the `maturimate.madovygabor.com` subdomain (custom SMTP); then "Confirm email" back on with templates that carry the 6-digit code (sign-up confirmation, password reset). Needed before the account screen of Milestone 5 can be tested.
* [x] **4.6.** Key handling: only the public key in the app, secrets outside the repository. `core/config/SupabaseConfig.kt` holds the project URL, the publishable key and the Google web client id; secrets stay in Supabase, Resend, Google Cloud and `.env` files (gitignored).

---

## Milestone 5: Onboarding rework

Each screen step also builds the components it needs (buttons, chips, progress bar, text field), as described under Milestone 2.

* [x] **5.0.** Schema: `user_subject.level` (English level) and `user_profile.onboarding_completed_at`, in a new Supabase migration and in the local user database.
* [x] **5.1–5.2.** Profile and settings move to the user database; DataStore is removed, and with it the VPUS/SNI toggle and its stored value. *Merged into one step on 2026-10-31: the old onboarding is rebuilt anyway, so the toggle is not removed from it separately.*
* [x] **5.3.** `supabase-kt` in the app for sign-up and sign-in; a local guest profile with a temporary local id until the user signs up.
* [x] **5.4.** Welcome screen: "Kezdjük" and "Már van fiókom", with the shared onboarding frame (`OnboardingScaffold`) and `AppButton`. "Már van fiókom" opens the sign-in since 5.12.
* [x] **5.5.** Teaching language (HU/SK); also sets the app language. With `AppChoiceCard`, `AppProgressBar`, the step header and the step list.
* [x] **5.6.** Role: student, learner or teacher, saved in `user_role`; the number of steps follows the role (8, 7 or 6). *For now learners and teachers finish the onboarding after the role, and students go on to the old setup screen; steps 5.7 to 5.12 fill the gap.*
* [x] **5.7.** Subjects: compulsory ones preselected by the teaching language, the English level (B1 / B2 / "Még nem tudom") in `user_subject.level`. With `AppChoiceChip`; the next step now follows the role (`nextRoute`), and the onboarding ends after the last step built so far.
* [x] **5.8.** Graduation date (students only): the next two spring exams as cards and "Más dátum" with a calendar limited to the next three years (`AppDatePickerDialog`). The old setup screen and its `OnboardingViewModel` are removed.
* [x] **5.9.** Daily goal (students and learners): 5, 10, 15 or 20 minutes as chips, 10 preselected, with the hours in a year. The goal stays empty in the database until it is answered.
* [x] **5.10.** Reminder: time picker, then the notification permission; "Most nem" skips it. Only the setting is saved (`reminder_enabled`, `reminder_time`); sending the daily notification comes with the streak (9.1).
* [x] **5.11.** "A te terved" summary: days until the exam with the hours of practice (students), the daily goal and its hours in a year (learners), the subjects with the English level, and the reminder.
* [x] **5.12.** Account screen: Google and e-mail (with the 6-digit code), plus a small "Körülnézek" button that continues as a local guest. The same step adds the sign-in screen with the forgotten password, and shows the "Már van fiókom" button on the welcome screen. After sign-up the guest's rows become the account's and the profile and consents go to Supabase; after sign-in the account's profile comes to the phone.
* [x] **5.13.** The start screen is chosen from the user database, and an unfinished onboarding resumes where it stopped: `App` picks the start screen and the language from the profile; `onboardingBackStack` rebuilds the steps up to the first unanswered one (the reminder, the plan and the account are always shown again). An end-to-end test (`OnboardingFlowTest`) goes from the welcome screen to the home screen.
* [x] **5.14.** Profile screen update and tests.
* [x] **5.15. Fixes after the first phone test:** tab navigation, fewer labels and larger text on the onboarding, Google sign-in at the end of the onboarding (Google first, then the name and the consents in the app, and only then the rows on the server), the sign-up e-mail with the 6-digit code instead of a link, and the exam subjects on the live server, with `HU_SJSL` for Hungarian schools, English as `ANJ_B1` and `ANJ_B2`, and every subject for teachers.

*Steps 5.4 to 5.14 renumbered on 2026-10-31 to follow the nine screens of [the onboarding flow](onboarding/README.md#5-flow-32); role, subjects, reminder and plan were missing.*

---

## Milestone 6: Toolchain update (AGP 9)

Branch: `chore/toolchain-agp9`. Moved here from the polish milestone on 2026-11-01, so the unit engine is built on the new module layout and versions (see [DECISIONS](../content/DECISIONS.md) 2026-11-01). The plan, the versions and what changes: [toolchain-agp9.md](../llm/toolchain-agp9.md). The build tooling changes; the app's behaviour does not. Every tool and library goes to its newest stable version (no alpha, beta or release candidate).

* [x] **6.1.** Plan: target versions, what AGP 9 changes, the new module layout (`shared`, `androidApp`, `desktopApp`), the order of the steps.
* [x] **6.2.** `:database` moves to the Android-KMP library plugin (`com.android.kotlin.multiplatform.library`), still on AGP 8.13.
* [x] **6.3.** `composeApp` is renamed to `shared` (paths, Compose resources imports, CI, docs); nothing else changes.
* [x] **6.4.** New `:androidApp` module (activity, application class, manifest, launcher icons, splash); `:shared` becomes a Kotlin Multiplatform library with the Android-KMP library plugin. The application id stays `com.madovygabor.maturimate`.
* [x] **6.5.** New `:desktopApp` module (`main.kt`, window, desktop packaging, hot reload).
* [x] **6.6.** AGP 9.5 and Gradle 9.8, compileSdk and targetSdk 37, built-in Kotlin; obsolete Gradle properties removed.
* [x] **6.7.** Compose Multiplatform 1.12, Navigation3 1.2, Lifecycle 2.11, Ktor 3.6; the deprecated `compose.*` dependency aliases, `uiTooling` and the old `@Preview` import are replaced; unused catalog entries removed.
* [x] **6.8.** CI (new action versions, JDK 21), run commands and documentation follow the new layout; test on a phone (update over the installed app, Google sign-in, content, reminder) and on desktop. *Tested by the owner on 2026-11-01 (Android with Google sign-in, desktop with hot reload, Android Studio). The first CI run on the new setup comes with the next push.*

---

## Milestone 6a: Code review fixes

Branch: `chore/toolchain-agp9`, one commit per step. The bugs, their causes and the fixes: [review-2026-11-01.md](../llm/review-2026-11-01.md). *Added and done on 2026-11-01; the phone test of the backup and the first CI runs are done (2026-11-03).*

* [x] **6a.1.** Error handling: crash on unexpected server data, the profile read error that ends in the onboarding (and the flaky `AppViewModelTest`), the onboarding that went back to the welcome screen after the language, dropped errors and cancellations, one user database call at a time.
* [x] **6a.2.** Account flow: password reset after a refused password, resuming the onboarding after sign-in, two accounts on one phone, the snackbar that blocks buttons.
* [x] **6a.3.** Server consistency: the end of a sign-up in one transaction (`save_sign_up`), consents once. *Applied to the live project on 2026-11-01 (version 20261101214731).*
* [x] **6a.4.** Android release: backup without the session, R8 shrinking (APK from 28.5 MB to 4.9 MB). *Tested on a phone by the owner (2026-11-03).*
* [x] **6a.5.** Tests and coverage: Kover with an 80 % minimum in CI (`shared` 89.8 %, `database` 86.4 %), the missing tests. *The shared profile flow is left out (see the review notes, 5.2); Android device tests wait for an emulator in CI.*
* [x] **6a.6.** Cleanup of dead code.
* [x] **6a.7.** Faster CI: one run per commit (no separate `pull_request` run), no run for documentation-only changes, the Android build as its own job beside the tests, parallel Gradle builds and parallel test JVMs. *Added on 2026-11-01; running since the merge of the toolchain branch (PR #12).*

---

## Milestone 7: Unit engine with one small unit *(done on 2026-11-03)*

Goal: lessons and tests that work end to end, for Hungarian first: subjects, parts, topics, the path, lesson pages, the seven task formats, tests and results. After that, new units are mostly new data. The screens follow the prototype of 7.0; every step also covers the tablet and desktop layout. Until the real lessons arrive, the screens run on the sample content of 7.0a ("[PRÓBA]" titles, ids from 900000), which goes through the real exporter and never to Supabase.

* [x] **7.0. Design of the learning screens:** a clickable prototype ([docs/learning/prototype.html](learning/prototype.html)): subjects, big parts, topic list, the path with the line that fills, lesson pages with a table of contents (a side list on tablet and desktop), the seven task formats with feedback, the result. Reviewed by the owner on 2026-11-03.
* [x] **7.0a. Content model for the lessons:** pages and boxes in the lesson file (`unit_page`), `practice_kind` (`MINI`, `TOPIC`, `FINAL`; `FINAL` on a parent topic), `task_option.explanation` (`why`); the loader, validator, exporter and importer, and a Supabase migration. The sample content (private repository, `content/`) is rewritten like the prototype: Nyelvtan with Szóképek, Alakzatok, Szófajok and a final test, Irodalom with Az ember tragédiája. *Done on 2026-11-03; the Supabase migration `20261103120000_lesson_pages.sql` and `PostgresWriterTest` are checked by CI (no local Docker), the migration is not applied to the live project yet.* Format: [content-pipeline README](../tools/content-pipeline/README.md#lesson-files-pages-and-boxes), decisions of 2026-11-03.
* [x] **7.1. Navigation and the path:** the "Tantárgyak" tab shows the user's subjects; then the big parts (Nyelvtan, Irodalom), the topic list with progress rings, and the path of a topic with the line that fills (progress from `user_unit_progress`). The app text format (`**bold**`, `*italic*`, `[[n]]`) is rendered by one shared component. *Done on 2026-11-03 except the shared text component, which the first lesson and task screens (7.2, 7.3) need and build: `LearningCourse`, two ViewModels, `AppPathStep` and `AppProgressRing`; a tap on a step says "coming soon". The old static subject and exam list screens are removed. To see the sample content in the app: `./gradlew :tools:content-pipeline:bundleContent -PcontentDir=content -PcontentVersion=2026110301`.*
* [x] **7.2. Lesson screen:** pages with titles, paragraphs and boxes (the labels are app strings), one page per screen, "Tovább" and swipe, the table of contents (a sheet on the phone, a side list on tablet and desktop), estimated reading time. The first Hungarian text only; the bilingual text model comes with Mathematics (12.3). *Done on 2026-11-03: `LessonViewModel`, `LessonScreen`, `AppLessonBox`, `AppSegmentedProgress` and `AppRichText`; finishing a lesson saves it as done, so the path shows the progress. The side list of the table of contents starts at 840 dp (`breakpoint-expanded`); a tablet in portrait uses the sheet.*
* [x] **7.3. Tasks, first formats:** multiple choice, true or false and short answer; `AnswerChecker` (tested per format, accepted variants), instant feedback with the explanation and the `why` of the chosen option, the hint of the short answer. *Done on 2026-11-03: `AnswerChecker` works for all seven formats (tested), the screens for three; `TestSessionViewModel` and `TestScreen` run a test (no result and no saved progress yet, that is 7.5); the other formats are skipped in a round until 7.4. New components: `AppAnswerOption`, `AppTrueFalseCard`, `AppFeedbackSheet`.*
* [x] **7.4. The other formats:** matching, ordering, gaps from a word list and typed gaps. *Done on 2026-11-03: the answer is kept per slot; new components `AppMatchPair`, `AppGapSlot` and `AppGapField`; the round no longer skips any format.*
* [x] **7.5. Tests and results:** the `MINI`, `TOPIC` and `FINAL` tests (rounds of `round_size` tasks), the result screen, review of the wrong answers, saving the attempt and the unit progress in the user database, the next step of the path opens. *Done on 2026-11-03, with changes agreed on the way: a round is the required tasks plus random ones to fill `round_size`, in random order; a test is done, and the next step opens, only when a round is passed (every task right; otherwise the result offers another try); the steps of a path are walked in order (the ones ahead are locked, the final test of a parent topic too); a lesson goes on to the test after it; and every answer is recorded in the new `attempt_answer` table (phone migration `2.sqm`, Supabase migration `20261103130000_attempt_answer.sql`, not applied to the live project yet) for the mistake practice (9.3) and the statistics (9.4).*

---

## Milestone 8: Home screen and motivation

Reordered on 2026-11-03: the app around the lessons (home, streak, profile, settings, sync) comes before the Hungarian content, which is written last (see [DECISIONS](../content/DECISIONS.md) 2026-11-03). The exam-style practice milestone (passage mode, points, exam result, history) is dropped: the result, the review and the progress of 7.5 are enough for now.

**The four tabs** (see [DECISIONS](../content/DECISIONS.md) 2026-11-03): the home screen says what to do today, the subjects are the lessons, the practice tab says what to practise, the profile says where the student stands. Each screen is designed as a clickable prototype first, without code, like the learning screens (7.0), and only approved screens go into the app.

* [x] **8.1. Daily goal and streak (data):** the streak and the progress of the daily goal, stored locally (the unit progress itself is saved from 7.5); a "last activities" query (the last lessons and tests, three of them on the home screen). *Was 9.1.* *Done on 2026-11-04: `StudyTracker` (study seconds per day against the goal in minutes, the streak, no grace day), `StudyClock` (time between moves, a gap counts at most two minutes) and `RecentActivities`; lessons and test answers feed the tracker. The column `activity_log.minutes_studied` became `seconds_studied` (phone migration `3.sqm`, Supabase migration `20261104120000_activity_seconds.sql`, not applied to the live project yet). The "continue" target of the home screen comes with the prototype (8.3).*
* [x] **8.2. Reminder:** the daily reminder notification at the time saved in the onboarding (5.10), switched off for a day that is already done. *Done on 2026-11-04 for Android: `ReminderSync` keeps one inexact alarm (`AlarmManager`) in line with the profile; `ReminderReceiver` shows the notification in the app language, with the streak when there is one, unless the day's goal is reached, and plans the next day; planned again after a restart. No reminder on the desktop (no background service): `NoReminderScheduler`.*
* [x] **8.3. Home screen design:** a clickable prototype of the new first tab: days until the exam, the streak and the daily goal, a big "continue" button (the last lesson or test), a suggestion for today, the last three activities, a short motivating line. *Done on 2026-11-04: [docs/home/prototype.html](home/prototype.html), approved by the owner: greeting with the first name and a motto that follows the situation, the streak and the days until the exam side by side, the daily goal ring (with the days of the week on tablet and desktop), a big "Folytatás" card, a suggestion card (from 9a), the last three activities. The streak is shown as in danger all day until the goal is reached.*
* [x] **8.4. Home screen:** the screen from the approved prototype. *With 8.3's prototype, the "Főoldal" tab name of the subject list becomes "Tantárgyak".* *Done on 2026-11-04: `HomeOverview` (one call for the whole screen), `HomeViewModel`, `HomeScreen`, new components `AppGoalRing`, `AppWeekStrip` and `AppInfoChip`; a new first tab "Kezdőlap", the old "Főoldal" tab is now "Tantárgyak" (the tab labels are still written in the code, in Hungarian only: both languages come with 9.5). "Folytatás" opens the subjects tab with the way to the step in its back stack and starts nothing; the suggestion card (mistake practice) is there with a "Hamarosan" tag until 9a. The first name comes from the profile.*

---

## Milestone 9: Navigation, profile and settings *(done on 2026-11-04)*

The four tabs are built here; the practice tab is only a "Hamarosan" screen until Milestone 9a.

* [x] **9.1. Navigation design:** the four tabs (Kezdőlap, Tantárgyak, Gyakorlás, Profil) and their icons, as a prototype; the old "Előzmények" tab goes away, its content moves to the profile. The labels follow the app language (they are Hungarian in both languages now). *Done on 2026-11-04: [docs/navigation/prototype.html](navigation/prototype.html), approved by the owner: Slovak Domov, Predmety, Cvičenie, Profil; a light bulb for the practice tab; the side rail centred on a tablet and at the top on the desktop.*
* [x] **9.2. Profile, design:** a prototype: name, a short description of the student, the progress in every subject (percent of lessons and tests done), the streak and the total learning so far, the full history of finished attempts, and a gear icon for the settings. The profile shows the facts; the practice tab shows what to work on, so the same numbers are not shown twice. *Done on 2026-11-04: [docs/profile/prototype.html](profile/prototype.html), approved by the owner: a small initial and the name instead of a description; one card with the streak, the study time and the solved tasks; the progress per subject opens into its big parts; the last three activities, and the full history grouped by day with a filter. Open for 9.3: what the full history shows for activities older than a week.*
* [x] **9.3. Profile:** the screen from the approved prototype, with real data. It replaces the hard-coded subject statistics. *Was 9.4 and 8.3.* *Done on 2026-11-04: `ProfileOverview` (streak, total study time and tasks, lessons and tests per subject and per big part, the last three activities), `ActivityHistory` with the day groups (Ma, Tegnap, 2 to 6 days, 1 to 3 weeks, then the month), `ProfileOverviewScreen`, `HistoryScreen` with the filter, and the profile tab's own navigation. New components `AppActivityCard` (also used by the home screen now), `AppStatCard` and `AppSubjectProgressCard`. Until 9.4 the gear opens the onboarding answers (the old profile screen). A guest sees a "Hozz létre fiókot" card right under the name, with "Fiók létrehozása" and "Már van fiókom": the account and sign-in screens of the onboarding open inside the profile tab (the account screen without its steps and "Körülnézek", `inApp`), and go back to the profile when done. The guest's rows move to the account (`adoptAccount`, since 5.12); a sign-up of a guest no longer overwrites the day the onboarding ended.*
* [x] **9.4a. Settings, the screen:** *Done on 2026-11-04 from the approved prototype ([docs/settings/prototype.html](settings/prototype.html)): `SettingsScreen` (it replaces the list of answers behind the gear), the groups Fiók, Tanulás, Értesítések, App, Adatok and the red rows; the school language and the app language are set apart (`saveSchoolLanguage`, `saveUiLanguage`; a new school language asks for the subjects again); the reminder switch; a guest's account rows. The rows of later steps show "Hamarosan": the password change, the reset and the sign-out (9.4b), the sync (11.2), the content update (11.3), the account deletion (11.6). New components `AppSettingsGroup` and `AppSettingsRow`.*
* [x] **9.4b. Settings, the actions:** the password change (not for a Google account), the sign-out (a warning, then the local data go and the welcome screen comes), the reset of the progress (the finished lessons and tests, the answers and the mistakes; the streak, the study time and the settings stay), and editing the name (it needs a call to the server). *Done on 2026-11-04: `AccountSettings` (the name on the server first, then on the phone; the old password checked by a sign-in with it; the sign-out removes every local row and a new guest starts, `removeUser`), `ProgressRepository.resetProgress`, and the dialogs of the settings (`SettingsDialogs.kt`). A Google account is recognised by its identities (`AccountUser.hasPassword`). The family name is now part of the local profile. No migration: only queries changed.*
* *9.4 as first planned (split on 2026-11-04 into 9.4a and 9.4b):* a separate screen opened from the profile (not a tab): the name and the account, "Fiók létrehozása" for guests, the language, the reminder, the daily goal, the exam date, change and delete of the password, sign out, and a reset that starts over. Account deletion itself is 10.6. *Was 10.5.*
* [x] **9.5. Navigation:** the four tabs built with the labels in both languages; the practice tab shows "Hamarosan" until 9a. *Done on 2026-11-04: the labels are app strings (Kezdőlap, Tantárgyak, Gyakorlás, Profil; Domov, Predmety, Cvičenie, Profil), the practice tab has a light bulb and `PracticeSoonScreen`, the "Előzmények" tab and its route are gone (its content is the profile's history), and the rail starts at the top from 840 dp and stays centred below.*

---

## Milestone 9a: Practice *(done on 2026-11-05)*

Added on 2026-11-03, split from Milestone 9. It comes before the sync (Milestone 12), because the "last seen" column of 9a.5 had to be in the user database before it is reviewed (11.1). *(9a.5 needed no column in the end: "last seen" is derived from what is already stored.)* The detailed analytics may become paid later; the screen is laid out so they can be locked without a redesign, and no paywall is built now.

*Updated 2026-11-05: nothing is locked in the beta; plain practice (9a.2) is new and stays free for good, see [DECISIONS](../content/DECISIONS.md). The old 9a.2 to 9a.5 are now 9a.3 to 9a.6.*

* [x] **9a.1. Practice tab, design:** a prototype (`docs/practice/prototype.html`) of: the plain practice (pick finished units, number of questions), the weakest and the strongest subjects and topics, the mistake practice, the review of what was not seen for a long time. No lock is shown in the beta.
* [x] **9a.2. Plain practice:** the student picks from the **finished** units (a subject, a big part, a topic or several linked topics) and the number of questions; random tasks from them, no statistics. Answers are recorded as in every round. *Done on 2026-11-05: the attempt types `FREE_PRACTICE` and `MISTAKE_PRACTICE` (the phone's database migrated, the Supabase migration written for the sync), `PracticeCatalog` and `PracticePlanner`, one round engine for tests and practice (`RoundSource`), the practice tab with the free practice card, the picker (finished topics, tri-state ticks, 10 / 20 / 50 / custom length), the practice result, and the practice rounds in the history, the home screen and the profile with a "Gyakorlás" filter.*
* [x] **9a.3. Mistake practice:** a separate feature in which the student practices the tasks they got wrong: all of them, those of one subject or those of one topic. It is built on the `attempt_answer` rows that every test round records from step 7.5 on and on the `REVIEW` attempts (a subject level may need a small addition to the attempt scope). *Replaces the earlier "error vault" line (2026-11-03).* *Done on 2026-11-05: a mistake is a task whose latest answer is wrong (read from the task progress); the "Hibagyakorlás" card of the practice tab ("Összes hiba", at most 20 at once, and "Tantárgy vagy téma", the picker in mistake mode), mistakes of unfinished topics included, "Nincs több hibád" when none is left, and the home card, which opens the practice tab.*
* [x] **9a.4. Weak and strong topics:** from `attempt_answer`, which subjects and topics go best and which worst, and a button that starts practice on a weak topic. *Was 9.4 (statistics).* *Done on 2026-11-05: the "Erős és gyenge témák" card of the practice tab, topics only (each card names its subject), at most three weak (below 80%) and three strong; a topic gets a score from 5 tasks seen (for now, see 12.7); "Gyakorlás" on a weak topic asks all its mistakes and fills the round with its other tasks, up to 30.*
* [x] **9a.5. Review of old material:** lessons and topics that the student has not looked at for a long time, with a short review test; the oldest first, per subject. It needs a "last seen" date on the unit progress (a small migration in the user database). *Done on 2026-11-05 with no migration: "last seen" is the newest of what is already stored (a unit finished, a lesson read to the end again, any answer to the topic's tasks); the "Régen látott anyag" card (the oldest first, at most 5, each with its subject) and "Átismétlés", a round of 5 tasks of the topic recorded as `REVIEW`; due after 1 day for the beta (see 12.7).*
* [x] **9a.6. Practice tab:** the screen from the approved prototype with 9a.2 to 9a.5 in it, replacing the "Hamarosan" screen. *Done on 2026-11-05: the four cards (free practice, mistakes, weak and strong topics, old material); on a tablet and a desktop in two columns as in the prototype (the free practice and the mistakes on the left, the scores and the old material on the right); the prototype's notes brought in line with what was decided during 9a.*

---

## Milestone 10: Hungarian content

The lessons and tests of the Hungarian subject, written in the private content repository on the finished engine. It is written in parallel with Milestones 11 to 16. Only Hungarian first: the other subjects follow in Milestone 17, once the app is stable (see [DECISIONS](../content/DECISIONS.md) 2026-11-06).

* [x] **10.1.** Decide what the planned "30 main topics" means: 30 topics or 30 lessons. *Was 10.1 (open question).* *Done on 2026-11-06 (the details are in the private content repository).*
* [x] **10.2. Content viewer** *(done on 2026-11-06)*: a small read-only tool (Go, `tools/content-viewer`) that shows the lessons, tasks and tests of `content/` in the browser, so a written topic can be reviewed quickly. It reads the files on every page load and is not a validator (the pipeline's export is).
  * [x] **10.2a. The viewer:** the topic tree, lessons (pages and boxes), all seven task formats with the right answers, the tests, the report (mix of formats against the target, missing explanations, long pages, tests that do not fit) and the overview of all topics.
  * [x] **10.2b. Documentation and workflow:** the viewer's README, the link in `AGENTS.md`, and the viewer step in the content guide.
* [ ] **10.3.** Hungarian units, written in the private content repository, as parts, topics (a work, an author, a language area), lessons and tests. If reading tasks need a passage, the passage model and its view are added here. *Was 10.2 (and 10.1 before).*
* [ ] **10.4.** Enough content for the alpha: the testers should be able to study for a few weeks. The owner decides how many topics that is.

---

## Milestone 11: Database review and freeze *(done on 2026-11-10)*

The user database is shaped for the sync once, while the server's progress tables were still empty. From here every change to it is a migration pair (a phone `.sqm` and a Supabase migration). The audit is `llm/outputs/audit-11-1-report.md`; the plan and the decisions of 2026-11-10 are in `content/DECISIONS.md`. One phone migration (`5.sqm`) and one Supabase migration (`20261110120000_user_schema_freeze.sql`) carry the schema steps.

* [x] **11.1. Round ids made by the device:** `attempt.attempt_id` is a UUID (text on the phone, `uuid` on the server). *Was 11.1a.*
* [x] **11.2. Change times, reset marker, device id:** `updated_at` on five tables, `progress_reset_at` on the profile, `activity_log` per device (`local_device`). *Was 11.1b.*
* [x] **11.3. Clean-up:** the unused columns, the attempt type `EXTRA_PRACTICE`, four unused indexes and the server table `user_task_progress` are removed; a unit is `IN_PROGRESS` when opened. *Was 11.1c.*
* [x] **11.4. Server types and policies:** `timestamptz` for the user tables, DELETE policies for the progress tables, `rls_test.sql` extended. *Tested on a local PostgreSQL 16 with all migrations.* *Was 11.1d.*
* [x] **11.5. Migration safety:** `SchemaMigrationTest` compares a schema migrated from version 1 with a fresh one (the version-1 DDL is a test resource). **The schema is frozen from here: every change is a migration pair.** *Was 11.1e.*
* [x] **11.6. One time zone:** the device's, written to `user_settings.timezone` at every start (`refreshTimeZone`, called by `AppViewModel`); `StudyTracker.timeZone()` is the one zone, and the home and profile screens, `ReviewList` and `ActivityHistory` take the day from it; a streak is not cut when the last done day is ahead of today (a flight west). *Was 11.1f.*
* [x] **11.7. Atomic writes and open rounds:** `recordTaskAnswer` counts an answer in SQL (nothing read first), `unitProgressOf` reads one unit, `updateStreak` keeps the read and the write of the streak in one transaction (the rule stays in `StudyTracker`), a round left `IN_PROGRESS` is closed as `ABANDONED` when the next round starts, the streak settles a day whose goal was lowered afterwards, and `ContentRepository.units()` comes without the lesson text (audit P2). *Was 11.1g.*
* [x] **11.8. Supabase:** the five migrations that were not live (the four older ones and the new one) are applied to the live project with `supabase db push --remote`, without a branch (nobody uses the database yet); the advisors are clean except the leaked-password protection (see 15.4). *Done on 2026-11-10, moved here from 12.2.* *Was 11.1h.*

* [x] **11.9. Proof of consent after deletion:** server table `consent_archive` and the function `delete_my_account()` (migration `20261111120000_consent_archive.sql`), table closed to the app, tests in `rls_test.sql` (also the stand-in for the Vault and pgcrypto in `dbServer/postgres/00_auth_stub.sql`). Found in the comparison with the older design (`llm/outputs/database-comparison-report.md`, F1); the rest of that report is worked through in the steps below. The function that fills it comes with 12.6. *Applied to the live project.*
* [x] **11.10. Leaderboard tables dropped:** `season` and `season_score` (migration `20261111130000_drop_leaderboard_tables.sql`): empty, used by nothing, points were dropped on 2026-11-03. A leaderboard, if built, comes with its own design.
* [x] **11.11. `updated_at` on the take-over of a guest:** `adoptAccount` (`Profile.sq`) sets `updated_at` on the five synced tables, and `UpdatedAtGuardTest` fails for any UPDATE of a synced table that does not set it. Found in the comparison with the older course design (F5).

---

## Milestone 12: Sync and content download

All of it before the alpha, so the testers use the real flow: sign-up, sync, download. One branch (`feat/sync-and-content`); the plan is `llm/outputs/plan-12.md` (steps 12.1a to 12.8). *Code done on 2026-11-12; what is left is the owner's: apply the migrations to the live project, the Cloudflare account and the Worker, the backup secrets and the restore test, the Vault secret, and the manual two-device test of plan section 10.3.* *12.1 is the plan and the decisions of 2026-11-12.* (The open Supabase migrations were done in 11.8.)

* [x] **12.1. Sync design (plan first, no code before approval):** which tables travel and in which direction, conflicts when one account is used on several devices, checks on the server instead of trusting the phone, the time zone and the streak day, how a guest's progress merges with an existing account (see 12.5). **The merge rule is per table so no data is lost:** answers and units are added, not replaced; the streak keeps the longest value; the reset marker keeps the newest; daily minutes add up per device. A guest row with a fresh `updated_at` must not simply overwrite newer account data.
* [ ] **12.2. Backups of the user data** *(workflow and runbooks written; the secrets, the first run and the restore test are the owner's)* (before the sync goes live, because real data starts with the sync): a daily, automatic, encrypted backup. GitHub Actions on a schedule runs `pg_dump --format=custom` through the Supabase pooler (session mode) for the user tables and `auth.users` (the content tables are left out: the private Git repository and the importer restore them), encrypts the file with `age` (private key only with the owner), and uploads it to Cloudflare R2 (EU), keeping 30 days. Keys and the connection string are GitHub Secrets. The secrets that cannot be rebuilt (the Vault key `consent_hmac_key`, the `age` private key) are kept in a password manager. A restore test into an empty database (schema, then content, then user data) once before the alpha and every six months. If the project moves to Supabase Pro (daily backups), this stays as a second copy. *Moved here from 15.4 on 2026-11-11.*
* [x] **12.3.** Sync of user data between the phone and Supabase. *Done on 2026-11-12 (code and tests; migrations applied to the live project): `sync_user_data` and `reset_progress` on the server (`supabase/tests/sync_test.sql`), `SyncStoreImpl`, `SyncEngine`, `SyncTriggers`, the settings row, the profile badge, the sign-out with the upload first and the pending revocation of an offline sign-out, the name through the sync. Plan: `llm/outputs/plan-12.md`.* With it: the reset of the progress (9.4b) removes the same rows on the server, the sign-out no longer has to remove the local data without a copy, the settings' "Szinkronizálás" row comes alive, and the name edited in the settings goes to the server. *Was 11.2.*
* [x] **12.4. Content path and download:** *Done on 2026-11-12 (code and tests): exporter packs and starter (`--kind`), the installer that merges packs, `register_content_download`, the Cloudflare Worker (`workers/content-link`), `publish`, `ContentUpdater` with the mobile-data rule and the settings row. Before it runs for real: deploy the Worker and set `ContentConfig.LINK_URL`, publish the first release ([runbook](runbooks/cloudflare.md)); check the download on a phone and on the desktop. Not built: the "Letöltés folyamatban…" hint on the subjects tab.* the exporter builds the starter pack (the first lesson of each subject, with the topics above it) bundled in the app and the full content, one pack per subject, downloaded after sign-up and for later updates: a private Storage bucket readable only by signed-in users, signed links, download to a temporary file, hash check, then swap in one step; on failure the current file stays. The manifest gets a `kind` (`FULL` or `STARTER`) and an explicit schema number; a full file of the same version replaces a starter, never the other way round. Large downloads ask before using mobile data. `bundleContent -PcontentKind=full|starter` (development builds use the full file). *Was 11.3 and 11.4.*
* [x] **12.5. Required sign-in after the first lesson:** *Done on 2026-11-12: after a guest's first finished lesson the next step of the path is the sign-up card (`StepState.SIGN_UP`), which opens the account screen of the profile; a sign-in adopts the guest's rows and runs one guest-merge sync (the account's profile wins, the learning data is added). The "next test" button at the end of the first lesson still opens its test.* no "later" button. The guest's rows are merged with the account's by the per-table rule of 12.1, never by letting the guest's fresh `updated_at` overwrite newer account data. The local move of the guest's rows exists since 5.12 (`LocalUserProvider.adoptAccount`). Signing in to an existing account keeps that account's data and adds the guest's progress where the account has none. *Was 11.5.*
* [x] **12.6. Account deletion** *Done on 2026-11-12 (code and tests): the settings row and dialog call `delete_my_account()`; "Adataim letöltése" calls `export_my_data()` (share sheet on Android, the home folder on the desktop); `clean_up_logs()` scheduled with `pg_cron` (migration `20261125120000_account_data.sql`). Still the owner's: the Vault secret `consent_hmac_key` and `pg_cron` on the live project; the web link for the stores comes with 15.3.* (required by GDPR and the app stores), with a web link for the stores. The deletion is immediate and final and runs on the server (`delete_my_account()`, made in 11.9: it copies the consents to `consent_archive` with the e-mail as an HMAC, then deletes the user and all their rows); here the app button that calls it, and the Vault secret `consent_hmac_key` created on the live project. With it `export_my_data()`, a function that gives a user a JSON copy of their own rows (GDPR access and portability), and a clean-up of archive rows past `delete_after`. *Was 11.6.*
* [x] **12.7. Exam dates:** *Done on 2026-11-12: the server table `exam_date` travels with every sync; `ExamCalendar` replaces the rule's date with the official one, offers it once on the home screen for a date picked by hand (the answer is remembered on the phone per publication), and the countdown and the reminder follow without a restart. Not built: the "(hivatalos)" tag in the settings and official dates in the date question.* the app computes the date of the written exams from the rule of the second Monday of March (`ExamDates.secondWeekWeekday`); here it takes the official date when it is published, through the same sync as the content and the settings. *Was 11.7.*
* [ ] **12.9. Content schema changes and old app versions** *(added 2026-12-04; not needed while no app is released, needed before the alpha 15 reaches testers)*: a content-schema bump (the one in the step-group change adds `learning_unit.group_title`, `task_option.is_true` and a leaf-level FINAL test) must not break phones that hold older packs or older apps. To do:
  * **Installer and provider fix** (found in the review of 2026-12-04, confirmed in the code): `ContentInstaller.hasPendingParts()` counts parts of every schema while `rebuild()` uses only the current one, so a stale pack of an older schema leaves it pending forever and the content database is rebuilt on every sync (`contentEpoch` bumps); `ContentDatabaseProvider.MetadataSnapshot.availableSubject()` and `ContentInstaller.savePack()` ignore the schema version (a stale full pack counts as "held", a new pack of the same version is reported "up to date"); `openLocked()` opens an installed file of another schema, so queries fail with "no such column". Fix: count, save and open only parts of the app's schema, delete parts of another schema, and extend `oldSchemaPartsAreIgnoredWhenRebuilding` and the provider tests.
  * **Release order for a schema change** (runbook `cloudflare.md`): apply the Supabase migration, import, publish the packs under the new schema path with a `content_version` higher than any older release, and only then roll out the app. An old app ignores packs of a newer schema (`ContentUpdater.plan` filters by schema), so it keeps its content but gets no fixes.
  * **A minimum app version / a forced update** for apps that are too old to read the current packs or sync: decide how the app learns it (a value on the server or in the manifest) and what the student sees.
  * **Check on a phone** with an old pack on it: no rebuild loop, the new pack downloads.

---

## Milestone 13: Review and refinement by feature slice

Branch: `chore/review-and-refinement`, one branch for the whole milestone; every slice is one or a few small commits with the slice in the scope (`fix(S3): …`, `refactor(S2): …`). Replaces the former Milestones 13 (code review and optimization) and 14 (UI refinement and animations), merged on 2026-11-13: the work is done slice by slice, so a screen and the code under it are opened once, not twice (see [DECISIONS](../content/DECISIONS.md) 2026-11-13). Before the alpha. **13.n is slice Sn** of the list below.

**The three documents of this milestone:**

| Document | What it is |
| :--- | :--- |
| [review-slices.md](review-slices.md) | the owner's checklist: the slices in order, what each holds, ticked when done |
| [review-procedure.md](review-procedure.md) | the nine steps of a slice, in two versions (A for screens, B for the backend) |
| [review-checklist.md](review-checklist.md) | what to check and what good looks like: 15 groups (layers, smells, correctness, errors, concurrency, security, privacy, database, performance, UI, accessibility, texts, tests, file structure and tests layout, CI) and Part B, the security list of this app |

**The nine steps of every slice:** 1 manual walkthrough (the owner), 2 AI code review, 3 fixes, 4 the owner reads the code, 5 UI design review, 6 UI polish and animations, 7 optimization, 8 final review, 9 close. The owner does 1 and 4 and picks what counts in 5; Claude does 2, 3, 5 to 8. As everywhere, the list of fixes and every move or split of files is agreed first (plan first, code second).

**How it goes, in order:**

1. Take the next slice of the list (the order is fixed: the frame and first use, the learning path, what is built on the learning data, the backend, the closing round).
2. Run its nine steps; the notes of the slice go in `llm/outputs/refine-<slice>.md` (local).
3. Close the slice: tests and CI green, coverage still at 80 %, the slice ticked in `review-slices.md` and below, committed.
4. After each part, a **checkpoint**: the full test run and CI green, one walk through the whole app on a phone and on the desktop, `docs/ARCHITECTURE.md` and the roadmap brought up to date.

**Preparation**

* [ ] **13.0.** The owner decides what happens to Milestone 12's branch (`feat/sync-and-content`): merged into `main` first, so the pull request of this branch holds only the review work (this branch starts from it). The open steps of Milestone 12 (12.2 backup secrets and restore test, the migrations on the live project, the Vault secret, the manual two-device test) are needed before 13.13, not before.

**Part 1: the frame and the first use**

* [ ] **13.1. S1 App frame and start-up:** theme, navigation frame, start decision, app language, config; the Slovak-instead-of-Hungarian bug; the dead `ExamWriteScreen`. The screen checklist `docs/screen-checklist.md` (one row per screen: works, empty state, error state, phone and tablet and desktop, dark mode, accessibility, animation) is made here.
* [ ] **13.2. S2 Onboarding questions:** welcome, language, role, subjects, date, goal, plan, resume; the bug "subjects not asked again after a language change".
* [ ] **13.3. S3 Account:** sign-up, sign-in, forgotten password, the guest; Google sign-in on desktop.
* [ ] **13.4. S4 Reminder:** the step, the notification, the permission, the Android receivers.
* [ ] **13.5. S5 Settings:** the screen and its account actions.
* [ ] **Checkpoint 1.**

**Part 2: learning**

* [ ] **13.6. S6 Subjects and the path.** *Open: re-check the topic-path screen on a phone and finish remaining polish; reorganize the folders at the end in a no-logic `refactor:` commit.*
* [ ] **13.6a. Subjects tab on Navigation 3 scenes:** replace the screen-level responsive branching (`TwoPaneSubjectList`, `SubjectDetailPane`, the side panel of `TopicPathScreen`) with a custom `LearningTwoPaneSceneStrategy` and the scene's `SubjectPartChrome` in `LearningNavigation`, keeping the three routes (`Selection`, `Parts`, `Topic`) and moving the selection out of `SubjectListViewModel`, so a change of width across `breakpoint-expanded` (840 dp) keeps the state and never leaves a stretched phone screen. Code and tests done (2026-12-03); open: the manual check on desktop (drag across 840 dp, 840 × 600, font scale 2, dark mode, reduced motion) and on an Android tablet. Plan: `llm/outputs/nav3-scenes-plan.md`. Fix (2026-12-04): the wide right pane could show the phone parts page for `[Selection, Parts(s)]`; `Parts(s)` is now the width-aware subject root (`SubjectRoot`), the part route is folded into it, a tab switch only remembers the part (see `content/DECISIONS.md`, 2026-12-04). Manual check: drag the desktop window across 840 dp on every stack shape (subjects only, chooser, part grid, a topic, a leaf part, a topic opened from the wide root, then Back); Android tablet Back and predictive back; font scale 2; dark mode.
* [x] **13.6b. Step structure as data (content schema v4):** the group of a step, the leaf final test (`practice_kind` FINAL) and `task_option.is_true` become structured data instead of display text. **Part A (done, on this branch):** `3.sqm` and the `.sq` files, the Supabase migration `20261204120000_step_group_true_false.sql` (applied to the live project), the pipeline (loader, validator rules, exporter, importer), fixtures and tests, the one-time `migrate-steps` tool, the domain (`LearningUnit.group`, `TaskOption.isTrue`, `LearningUnit.stepKind()`; the positional final-test guess is deleted), and the documents. **Open:** review and commit the `content/` changes (the repo is on `main`, branch decision open) and re-export the bundle. **Part B (done on 2026-12-04):** the UI switched to the data and the shims were deleted: the UI reads the fields (`TopicPathScreen`: remove `splitStepTitle`, `stepCardTitle`, `TYPE_PREFIXES`; `TestTaskBody`: `isTrue` instead of the label; the lesson list rule in the parser and `RichText`), then delete `migrate-steps`. Decision: `content/DECISIONS.md`, 2026-12-04.
* [ ] **13.7. S7 The lesson.**
* [ ] **13.8. S8 The task formats.**
* [ ] **13.9. S9 Test rounds and results** (S8 and S9 may be taken together).
* [ ] **Checkpoint 2.**

**Part 3: what is built on the learning data**

* [ ] **13.10. S10 Practice.**
* [ ] **13.11. S11 Home and the daily goal.**
* [ ] **13.12. S12 Profile and history.**
* [ ] **Checkpoint 3.**

**Part 4: the backend (version B)**

* [ ] **13.13. S13 Content download** (needs 13.0's open steps of Milestone 12).
* [ ] **13.14. S14 Sync of the user data.** Check in it: signing in to a set-up account must replace the guest's answers with the account's, not merge them. `signInWithSync` adopts the account id and then syncs (`AFTER_SIGN_IN`); how the sync treats guest rows and account rows (by `updated_at`?) is not verified. The fallback `AccountSetupImpl.write` keeps the guest's subjects when the account has none (`profile.subjects.isNotEmpty()`); a set-up account always has subjects, so it is a rare edge, to be made a plain replace. Also: `saveRole` removes the subjects on a real role change, like the language change does (added 2026-11-26).
* [ ] **13.15. S15 Server security and account data.**
* [ ] **Checkpoint 4.**

**Closing**

* [ ] **13.16. S16 Closing round:** what no slice owns (`database/`, `androidApp/`, `desktopApp/`, the tools, CI layout, dependencies, dead code, documentation); Android device tests in CI, the phone database upgrade test, the shared profile flow in the coverage, start-up on a weak phone. The 26 test files that still run their repositories on `Dispatchers.Unconfined` move to one single-thread database dispatcher, ideally in a shared test helper (found when `PracticePickerViewModelTest` timed out on CI on 2026-11-16; that file is fixed already).
* [ ] **13.17. Milestone close:** every slice ticked, the screen checklist complete, the CI map up to date, coverage at 80 %, the documents match the code, `content/DECISIONS.md` has what was decided on the way; the pull request to `main`. Next: Milestone 15 (the alpha).

---

## Milestone 14: *(merged into Milestone 13 on 2026-11-13)*

UI refinement, animations, accessibility checks and the review of the texts (the former 14.1 to 14.5) are steps 5 and 6 of every slice of Milestone 13; the screen checklist is made in 13.1. The number stays so the later milestones keep theirs.

---

## Milestone 15: Alpha

About 20 acquaintances, several devices, the Hungarian subject, with sync and download, through a Play Console testing track. Target: early spring 2027 (the content of 10.3 decides).

* [ ] **15.1. Release key and Play Console:** an own upload key instead of the debug key (6a.4) and Play App Signing; the SHA-1 fingerprints of both keys added to the Google OAuth client, so Google sign-in works in builds from the Play Store; find out what Google asks for the testing tracks (number of testers and days, privacy policy address, data safety form). *Was 11.3; moved here on 2026-11-10: it only matters when there is something to hand to testers.*
* [ ] **15.2. Crash reports:** Sentry (Android and desktop) and a "report a problem" button in the settings. No personal data in the reports. No separate analytics tool: the learning data comes from the sync (12.3). *Was 11.4; moved here on 2026-11-10: it only matters when there is something to hand to testers.*
* [ ] **15.3. Drafts of the terms of use and the privacy notice,** covering accounts, Supabase, the Azure e-mail service, Google sign-in and crash reports, published on `maturimate.madovygabor.com` and linked from the consent text on the account step. It also says that the proof of consent is kept after an account is deleted (`consent_archive`, 3 years, to be confirmed in 16.1) and that deleted accounts stay in the backups for up to 30 days. The legal review comes in 16.1. *Was part of 12.6.* *Was 11.5; moved here on 2026-11-10: it only matters when there is something to hand to testers.*
* [ ] **15.4. Supabase and e-mail operations:** check the plan before the alpha (whether an inactive free project is paused; the backups are step 12.2) and the e-mail limits (the Azure e-mail service and Supabase Auth) for the number of testers. *Was 11.6; moved here on 2026-11-10: it only matters when there is something to hand to testers.*
* [ ] **15.4a. E-mail sending moves to the Azure e-mail service** (Azure Communication Services Email) in place of Resend, so the alpha already tests the real chain: new sender domain records (DKIM, SPF, DMARC) on `maturimate.madovygabor.com`, new SMTP settings in Supabase Auth, the e-mail templates re-tried (sign-up confirmation, password reset), the sending limits checked for the number of testers, and the privacy notice (processors) updated. Decided 2026-11-11.
* [ ] **15.5.** Alpha release. Test the reminder on phones of several makers (battery savers often stop alarms). Upload a first build to the internal testing track early, to try the whole chain (signing, install from Play, Google sign-in) before the testers come.
* [ ] **15.6.** Crash reports and feedback, fixes during the alpha.
* [ ] **15.7. Exit to the closed beta:** every row of the screen checklist done, no open severe bug, about 99% crash-free sessions, the feedback processed.

---

## Milestone 16: Closed beta

* [ ] **16.1.** Legal review of the terms of use and the privacy notice, with real document versions instead of "1.0". The account form's consent text ("súhlasím s podmienkami … a so zásadami …") is plain text until the documents have an address: then the two phrases become links (the onboarding design asks for links; found in the UI review of 2026-11-26). The terms (EULA) must also say that the **record of the user's consents is kept, as the law requires, after an account deletion** (the consent archive); the deletion page of the app does not repeat it (decided 2026-11-29). *Was part of 12.6.*
* [ ] **16.2.** Closed beta of the Hungarian subject: more people, the full flow. *Was 12.4.*
* [ ] **16.3.** Fixes from the beta and a second manual pass.

---

## Milestone 17: More subjects

Each subject is a downloadable pack (12.4), so adding one changes the content, not the app. The two exceptions need engine work. Runs in parallel with Milestone 18.

* [ ] **17.1. Slovak:** new content and the grammar task types. *Was 13.1.*
* [ ] **17.2. English (B1/B2):** level filtering, cloze tasks; listening tasks with own recordings or transcripts (engine work). B1 and B2 are two subjects (`ANJ_B1`, `ANJ_B2`, DECISIONS 2026-11-01). *Was 13.2.*
* [ ] **17.3. Mathematics:** formula rendering, the bilingual text model (one id, a Hungarian and a Slovak text; DECISIONS 2026-11-03), numeric answers with comma and dot normalisation (engine work). *Was 13.3 and 12.3 of the older plan.*

---

## Milestone 18: Open beta

* [ ] **18.1. Abuse protection for sign-up:** invisible CAPTCHA (hCaptcha or Cloudflare Turnstile) on sign-up and password reset, a review of the auth rate limits, a cleanup of unconfirmed e-mail sign-ups in Supabase Auth. Synced progress is checked on the server, not trusted as sent. Optional, if abuse is seen: Play Integrity before a content download. *Was 12.5 and 11.3a.*
* [ ] **18.2.** Gradual opening: by invitation first, then open; the finished subject packs join as they are ready.

---

## Milestone 19: Release

Target: September 2027, for the school year of the next graduates. (The students of the school year 2026/27 are not a target: the app should not be released half-ready.)

* [ ] **19.1. Pre-release checklist:** set the days before a finished topic is offered for review back to 14 (`ReviewList.DUE_AFTER_DAYS`, 1 for the beta so it can be tried the next day) and check the length of a review round (`ReviewList.ROUND`); raise the number of tasks seen before a topic gets a score (`TopicScores.MIN_SEEN`, 5 for the beta; the plan was 20) to fit the real size of the topics; decide whether the extra analytics are paid (DECISIONS 2026-11-05). The beta values move behind a build flag so they cannot be forgotten. *Was 12.7.*
* [ ] **19.2.** Public release. *Was 12.7.*

---

## Milestone 20: Other platforms

* [ ] **20.1. Platforms:** desktop (a target already exists), then iOS, then web. *Was 13.4.*
* [ ] **20.2. Known bugs on other platforms:** the list per platform is in [known-platform-issues.md](known-platform-issues.md). The first one to fix is **D1: desktop session tokens in plain text** (use the operating system's credential store). The Android and cross-platform entries are checked again before the alpha (Milestone 15).

---

## Milestone 21 (V2): Official exam content

Only after NIVAM gives permission. The request is planned for when the app works and there are real usage numbers to show. If it is refused, the app continues on its own content.

* [ ] **21.1.** Written permission covering papers, answer keys, audio, offline caching, attribution and free or paid use. *Was 14.1.*
* [ ] **21.2.** Official papers and listening tasks with audio, loaded as new rows. The exam table returns as a database migration. *Was 14.2.*

## Later ideas

* **Search and "weak topics" on tags.** The tag tables are filled by the content but no screen reads them yet. When a search or a weak-topics function is built: accent-insensitive search (`unaccent` and an index on `lower(unaccent(name))` on the server, an own normalising function in `:shared` for the phone, because SQLite has no `unaccent`).
* **Sign out on every device** (revoking all sessions of an account), when there are more platforms (Milestone 20). The offline sign-out of 12.3 already revokes its own session later.
* **Cold standby Supabase project:** the second free project of the restore test (12.2) kept in sync by migrations and a settings checklist, kept awake by the backup workflow, with a runbook.
* **Structured lists in lessons.** The pipeline flattens a lesson's lists into `- ` / `1. ` text (`LessonParser`) and the app parses it again (`RichText`); a lesson line that starts with an ordinal ("1848. március…") would silently become a list item. Decided 2026-12-04: a small guard first (a numbered line is a list item only when the list starts at "1." and counts up; the validator rejects a lesson line starting with a number of two or more digits and a dot), real list blocks (`page_block` type, its CHECK constraint, a server migration, a renderer) later.
* **Tag name space.** Tags are shared across subjects and languages (one `tags.json`, `uq_tag_name`): the same spelling is the same tag, and search reaches tags through each subject's tasks, so nothing leaks. Decided 2026-12-04 to keep it and write it into the content guide; the validator should warn when one tag is used by two subjects. Per-subject tags (`tag.subject_id`) only if that proves wrong.
* **A leaderboard** would need its own design (XP source, display name, who appears in it); the old tables were dropped in 11.10.

---

## Milestones of the earlier plan

The earlier plan digitised the official papers first: database core with a JSON seeder, vertical slices per exam subject (`HU_MJL`, `SK_SJL`, `AJ_B1`, `AJ_B2`, mathematics), an exam runner with timer, grading and exam history. The work for the first step was on the `database` branch, now deleted. These milestones are not part of V1; what survives is reused above (the subject order, the exam-style practice mode, grading and history).
