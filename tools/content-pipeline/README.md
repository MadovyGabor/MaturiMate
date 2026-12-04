# Content pipeline

Turns the lesson and task files (the source of truth, kept in Git) into:

* **`content.db` + `content-manifest.json`** for the app (`export`). No database server is needed.
* **the server's copy of the content** in PostgreSQL (`import`). Only needed once the backend exists; the user tables there reference content rows by foreign key.

Both commands use the same loader and validator. Nothing is written if any check fails; every problem is listed.

## Export (for the app)

From the repository root:

```bash
./gradlew :tools:content-pipeline:run --args="export content build/content --version=2026102801 --previous=releases/content.db"
```

* `--version` is `yyyyMMddNN` and must be higher than the previous release; the app only installs a higher version.
* `--previous` is the `content.db` of the last release. The export fails if any subject, topic, learning unit or task of it is missing from the files: switch rows off (`"is_active": false`, `"is_published": false`) instead of removing them, because users' progress refers to them.
* The schema comes from the shared `:database` module, the same code the app uses. The same files and version give a byte-identical file (same `sha256`).
* `--kind=full` (the default) also writes **one pack per subject** into `packs/<subject_id>/` (the same two files, one subject each, the catalogue tables `task_format` and `tag` repeated in every pack). `--kind=starter` writes only the first published lesson of each subject (down the first published topic of every level) with the topics above it: no tasks, no practice units. The manifest carries `kind` (`FULL` or `STARTER`) and `subject_ids`; an old manifest without them reads as `FULL`.

## Bundle into the app

```bash
./gradlew :tools:content-pipeline:bundleContent -PcontentVersion=2026102801 -PcontentDir=content
```

`-PcontentKind=full|starter` (default `full`: development builds keep every lesson; CI and the release build use `starter`). Exports into `shared/src/commonMain/composeResources/files/` (gitignored). The app installs this file on first start, and on later starts only when its `content_version` is higher than the installed one. A build without bundled content runs, but has no lessons.

## Import (server copy)

Start the local database (`docker compose -f dbServer/docker-compose.yml up -d`, settings in `dbServer/.env`; see [dbServer/README.md](../../dbServer/README.md)), then:

```bash
./gradlew :tools:content-pipeline:run --args="import content --dry-run"
```

`--dry-run` only validates. Without it, the content is written in one transaction.

## Publish (the packs the app downloads)

```bash
./gradlew :tools:content-pipeline:run --args="publish content --version=2026120101"
```

Runs the full export, uploads every pack to the private R2 bucket at `packs/<schema>/<subject>/<version>/content.db` and writes the `content_release` rows (the older release of the same subject and schema stops being current). It refuses to run before `import` wrote the same files to the server. Needs `DATABASE_URL`, `R2_ACCOUNT_ID`, `R2_CONTENT_ACCESS_KEY_ID` and `R2_CONTENT_SECRET_ACCESS_KEY` (environment or `dbServer/.env`). Details: [docs/runbooks/cloudflare.md](../../docs/runbooks/cloudflare.md).

## Content folder

```
content/
  task_formats.json                 task_format rows (the 7 formats of the design)
  tags.json                         tag rows
  HU_MJL/
    subject.json                    subject row
    01-stilisztika/
      topic.json                    topic row (parent and subject come from the folders)
      01-szokepek/                  leaf topic
        topic.json
        tasks.json                  tasks of this topic
        10-summary.md               SUMMARY unit (a lesson): front matter + pages and boxes
        20-practice.json            PRACTICE unit (a test) and its task list
```

A complete example is the test fixture `src/test/resources/content-valid/`.

* All ids (`subject_id`, `topic_id`, `learning_unit_id`, `task_id`, …) are written in the files and never change, because the app's user database refers to them.
* The exam subjects have fixed ids and codes, because the app's onboarding offers them before any content is installed (`CatalogSubject`): 1 `HU_MJL` (Hungarian, Hungarian schools), 2 `SK_SJL` (Slovak, Slovak schools), 3 `ANJ_B1` (English B1), 4 `MAT` (Mathematics), 5 `HU_SJSL` (Slovak language and Slovak literature, Hungarian schools), 6 `ANJ_B2` (English B2). One subject is one exam. A subject's folder uses these.
* In a gap task (`GAP_CHOICE`, `GAP_FILL`) the `*italic*` and `**bold**` markers must stay inside one piece of text between the gaps; they cannot span a gap.
* The options of a task keep the order of the file, and the app shows them in it. In a `TRUE_FALSE` task the **meaning** of an option is its `"is_true"` (`true` or `false`), not its label or its position: see "True/false options" below.
* In `tasks.json`, options are referenced by their label (`"key": [{"option": "B"}]`); matching keys also name the prompt label. Ids of options, accepted answers and attachments are derived as `task_id * 100 + position`, so a task has at most 99 of each.
* Every task and unit has `source_type` (`OWN`, `TEACHER`, `AI_REVIEWED`, `PUBLIC_DOMAIN`). `AI_REVIEWED` needs `reviewed_at`; `TEACHER` and `PUBLIC_DOMAIN` need `source_note`. Provenance is checked, not imported.
* Texts use only `**bold**`, `*italic*` and `[[n]]` gap markers. Only the text of a lesson (pages and boxes) may also have lists, see below; a list in a task is an error.
* Files named `*_private.json` are never read.

## Steps: title, group and kind (content schema v4)

A lesson or a test is a *step*. What a step is, is data: nothing is read out of its title.

| Field | In a lesson (front matter) | In a test (JSON) | Meaning |
| :--- | :--- | :--- | :--- |
| `title` | `title: Hozzárendelő szószerkezet` (required) | `"title": "…"` (required) | the real text every screen shows for the step. No type word, no ` · ` |
| `group` | `group: Szintagmák` (optional) | `"group": "Szintagmák"` (optional) | the sub-topic or block the step belongs to; one language, like the title. Stored as `learning_unit.group_title` (`group` is an SQL keyword). There is no group table |
| `practice_kind` | (a lesson has none) | `MINI`, `TOPIC` or `FINAL` (required) | the kind of the test, see below |

What the title is, by kind of step:

* **Lesson** and **mini test**: its own subject ("A kommunikáció folyamata"). Never "Mini teszt: …".
* **Block test** (`TOPIC`): its own title if it has one, otherwise the name of its group.
* **Final test** (`FINAL`): the name of the topic, or a short variant of it.

The kinds (`practice_kind`) and where they sit:

| Kind | Meaning | Group | Tasks come from |
| :--- | :--- | :--- | :--- |
| `MINI` | a short test after one lesson or part of it | the group of the step | the topic's `tasks.json` |
| `TOPIC` | the **block test**: it closes the group it belongs to | **the group it closes** (the same group as the step before it) | the tasks of the topic |
| `FINAL` | the **closing test of its topic** | **none** | on a leaf topic the tasks of the leaf; on a parent topic the tasks of the topics below it. In both cases they lie in the topic's own subtree (a leaf counts itself) |

The rules, checked by the validator (an error stops the export and the import, and names the unit id and the file):

| Rule | Error text (the start of the message) |
| :--- | :--- |
| a step title does not contain ` · ` | `step title "…" contains " · "; the group … is its own field` |
| a group is not empty and does not contain ` · ` | `group is empty` / `a group is one plain name` |
| a `FINAL` test has no group | `a FINAL test has no group` |
| at most one `FINAL` test per topic | `topic N has 2 FINAL tests` |
| on a leaf, the `FINAL` test has the highest `sort_order` of the published units | `the FINAL test of a leaf topic must have the highest sort_order` |
| `FINAL` tasks lie in the topic's own subtree | `FINAL test: task N is not in this topic or a topic below it` |
| in a leaf, every published step except the final test has a group, or none has | `this step has no group, but other steps of topic N have one` |
| the steps of a group follow each other (a contiguous run) | `group "…" comes back after another group` |
| a block test has the group of the step before it | `a block test belongs to the group it closes` |
| the step after a block test starts another group or is the `FINAL` test | `the step after the block test (unit N) must start another group or be the FINAL test` |

Unpublished steps are not checked by the structure rules (they are being written).

A leaf path looks like this (see the fixture `content-valid/HU_MJL/01-stilisztika/02-alakzatok`):

```
Az ismétlés            lesson   group "Ismétlő alakzatok"
Ismétlés gyakorlása    MINI     group "Ismétlő alakzatok"
Ismétlő alakzatok      TOPIC    group "Ismétlő alakzatok"   (closes the group)
A fokozás              lesson   group "Fokozó alakzatok"
Fokozó alakzatok       TOPIC    group "Fokozó alakzatok"
Alakzatok              FINAL    no group
```

A leaf with no groups at all (no step has `group`) is valid too: then it has no group headers in the app.

## True/false options

A `TRUE_FALSE` task has exactly two `ANSWER` options, and **each carries `"is_true"`**: exactly one `true` and one `false`. The labels are free (`I`/`H`, `P`/`N`, …) and do not decide the meaning; the app takes the check and the X from `is_true`. The key still names the correct option by label. Old synced answers (`attempt_answer`) stay valid because the labels do not change.

```json
"options": [
  { "label": "I", "text": "igaz", "is_true": true },
  { "label": "H", "text": "hamis", "is_true": false }
],
"key": [{ "option": "I" }]
```

* Errors: `TRUE_FALSE option(s) '…' have no is_true`, `TRUE_FALSE needs exactly one option with is_true true and one with false`, and `is_true is only allowed on the options of a TRUE_FALSE task` (any other format must not have it).
* The column is `task_option.is_true` (null for every other format).

## Warnings

Warnings are printed as `Warning: …` and never stop an export or an import:

* A topic `description` longer than 80 characters, or starting with an ordinal ("1. tétel").
* A step `title` that starts with its type word (`Mini teszt`, `Blokk-teszt`, `Záró teszt`, `Mini test`, `Blokkový test`, `Záverečný test`, case-insensitive, followed by `:`, `-` or the end): an author lint, because the app shows the type as a chip. See `content/AGENTS.md`, "Step titles and where text is shown".
* A tag used by tasks of more than one subject (`tag 'x' … more than one subject`). A tag is a concept key and the same spelling means the same tag in every subject, so check that it means the same thing, or name them differently.

## The step migration (one time, schema v3 to v4)

`migrate-steps` moves content written in the old style (group in the title as "Group · Title", type in the title, the final test guessed from its position, the true/false meaning read from the label) to the fields above:

```bash
./gradlew :tools:content-pipeline:run --args="migrate-steps content --report=<file outside the repository>"            # dry run (the default)
./gradlew :tools:content-pipeline:run --args="migrate-steps content --write --overrides=<overrides.json>"                # apply
```

* It changes the files by **text patches** (the `title` line, a new `group` line after it, one word of `practice_kind`, an `is_true` line inside each option), so the hand formatting stays. Without `--write` nothing is written.
* `--report=<file>` writes a markdown report (a `.csv` name writes CSV): per step the unit id, file, old title, new group, new title, kind change, rule and flag, and the validator errors that would remain. Keep it outside the repository.
* `--overrides=<json>` holds decisions for the steps the rules cannot settle: `{"2010011": {"group": "Az eposz", "title": "Az eposz és Homérosz"}}` (either key may be left out; `"group": null` removes the group).
* The rules: a lesson "G · T" gives group G and title T; a mini test "G · Mini teszt: t" gives group G and title t with a capital first letter; "X · Gyakorlás" gives the group of the lesson before it and title X; a block test "X · Blokk-teszt" (or "Blokk teszt", "Összefoglaló teszt", with or without "(…)") gets the group of the step before it and title X; "X · Záró teszt" becomes `FINAL` without a group and title X, cross-checked with the old position rule; a TRUE_FALSE option gets `is_true` from its label (I/H) or its text (igaz/hamis). A step without ` · ` is flagged; only an override changes it.
* It is idempotent: a step that has a `group` and a clean title is skipped, a second `--write` changes nothing. It prints the counts before and after (steps per kind, steps with a group, final tests, marked options, titles that still have ` · ` or a type word).
* After it, run `export` (or `import --dry-run`): the validator must say nothing. The tool is removed once the content is migrated.

## Lesson files (pages and boxes)

A lesson (`SUMMARY` unit) is one Markdown file: front matter, then the text. The format uses well-known syntax, so any Markdown editor shows it sensibly.

```markdown
---
learning_unit_id: 910101
title: Toldi: az indulás
group: Toldi története
estimated_minutes: 4
sort_order: 10
is_published: true
source_type: OWN
---
## Ki az a Toldi Miklós?

Text of the first page, with **bold** and *italic*.

:::example
A box with an example.
:::

## A testvérek

Text of the second page.

:::tip
A box with the thing to remember.
:::
```

* **Front matter:** `learning_unit_id`, `title`, `estimated_minutes`, `sort_order`, `is_published`, `source_type` (and `reviewed_at`, `source_note`, `xp_reward` where they apply) and the optional `group` (the sub-topic or block of the step, see "Steps: title, group and kind"). Values are plain text on one line; no quotes are needed.
* **`## Title` starts a page.** The title appears in the table of contents of the lesson. Text before the first `##` is a page without a title; a file without any `##` is one page. Only level 2 headings are allowed.
* **Boxes** are written `:::type` … `:::`, alone on their lines. Types: `example`, `tip`, `note`, `warning`, `quote`. The keyword is the same in every language; the label ("Példa", "Príklad") is an app string in both languages. An unknown type, a box that is not closed, or a box inside a box is an error.
* **Inside a page and a box** `**bold**`, `*italic*`, paragraphs and lists are allowed (no links, code or HTML).
* **Lists** are written like in Markdown, one item per line, with a blank line before and after the list:

  ```
  Három ismert program:

  - **Microsoft Word**: a legelterjedtebb.
  - **Google Docs**: böngészőben fut.
  - **LibreOffice Writer**: ingyenes.

  A lépések sorrendje fontos:

  1. Megírod a szöveget.
  2. Formázod.
  3. Átnézed a helyesírást.
  ```

  * `- ` (dash and a space) starts a bullet, `1. ` (number, dot, space) a numbered item. The app shows the bullets as "•" and numbers the items by position (1., 2., 3.), whatever number is written.
  * A list is not mixed: one list is all bullets or all numbered. A blank line ends it; a line without a marker right after an item continues that item.
  * A list item right after an ordinary line, without a blank line, starts a new block anyway; still leave the blank line for readability.
  * Items are short (one or two lines) and carry no nested lists. `+` and `*` markers are an error (`*` is italic).
  * Take care that a normal paragraph does not start with a number and a dot ("5. nap volt…") or "- " by accident: it would become a list. A line that starts with a number of **two or more digits** and a dot ("1848. március 15-én…") is an **error** (the validator says `line starting with "1848."`): reword it ("Az 1848. évi március…", "1848 márciusában…"). A numbered list has the items 1. to 9. only; split a longer one.
  * Lists count in the 60 to 90 words of a page.
  * Not allowed in tasks (question, options, explanation): a list there is a validation error.
* **A short page** fits one phone screen without scrolling (about 60 to 90 words); a longer text, such as the plot of a work, is split into several pages.
* **Several parts of one topic** are several files in its folder; the number in the file name and the `sort_order` give the order, with tests between them. For example `10-intro.md`, `20-mini.json`, `30-part2.md`, `40-mini.json`, `50-test.json`.

## Tests (practice units)

A practice unit (`*.json`) has a `practice_kind` and optionally a `group` (see "Steps: title, group and kind"):

| Kind | Where | Meaning |
| :--- | :--- | :--- |
| `MINI` | leaf topic | a short test after one part of a lesson |
| `TOPIC` | leaf topic | the **block test**: closes a group (for example all of one work); it has the group it closes |
| `FINAL` | leaf or parent topic | **the closing test of its topic**, without a group. On a leaf its tasks come from the leaf (and it is the last step); on a parent topic (for example all of one author) they come from the topics below |

A test round shows `round_size` tasks: every **required** task (`"is_core": true`, the default) and random ones of the other tasks (`"is_core": false`) to fill the round, in random order. `round_size` is at least the number of required tasks and at most the number of all tasks. For example 20 tasks with `round_size` 10 and no required task: every round shows a random half.

Only `FINAL` units may sit on a parent topic; every other unit sits on a leaf topic, and a leaf may also have its one `FINAL` test. The tasks of a unit are listed by id; the tasks of a `FINAL` test must all lie in its own topic or below it. The exporter writes the pages into the `unit_page` and `page_block` tables, the kind into `learning_unit.practice_kind`.

## Explanations

* `explanation` (task, required): why the correct answer is correct. It works for every format.
* `why` (option, optional): why this option is wrong. The app shows it only to a student who picked that option. Write it where two answers are easy to mix up.

## What an import does (PostgreSQL)

* Upserts rows by id. A second run with the same files changes nothing.
* Replaces the rows owned by a task (options, keys, accepted answers, attachments, tags) and the task list of each practice unit.
* Deactivates tasks (`is_active`), learning units and topics (`is_published`) that are no longer in the files. Nothing is deleted.
* Moves the identity sequences past the highest imported id.
