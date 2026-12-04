package com.madovygabor.maturimate.pipeline

import java.io.File
import java.nio.file.Files
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class StepMigrationTest {

    private val dir = Files.createTempDirectory("migrate").toFile()

    @AfterTest
    fun cleanUp() {
        dir.deleteRecursively()
    }

    private fun write(path: String, text: String) = File(dir, path).also { it.parentFile.mkdirs() }.apply { writeText(text) }

    private fun lesson(id: Int, title: String, order: Int, published: Boolean = true) = """
        ---
        learning_unit_id: $id
        title: $title
        estimated_minutes: 3
        sort_order: $order
        is_published: $published
        source_type: OWN
        ---
        ## Oldal

        Szöveg.
    """.trimIndent() + "\n"

    /** A practice file in the PowerShell style of the real content: two spaces after the colon, four spaces of indent. */
    private fun practice(id: Int, title: String, kind: String, order: Int, published: Boolean = true) = """
        {
            "learning_unit_id":  $id,
            "title":  "$title",
            "practice_kind":  "$kind",
            "estimated_minutes":  3,
            "round_size":  1,
            "sort_order":  $order,
            "is_published":  $published,
            "source_type":  "OWN",
            "tasks":  [
                            {
                                "task_id":  1
                            }
                        ]
        }
    """.trimIndent() + "\n"

    private val tasks = """
        [
          {
            "task_id": 1,
            "format": "TRUE_FALSE",
            "question_text": "Igaz?",
            "options": [
              {
                "label": "I",
                "text": "igaz"
              },
              {
                "label": "H",
                "text": "hamis",
                "why": "Mert."
              }
            ],
            "key": [
              {
                "option": "I"
              }
            ],
            "source_type": "OWN"
          }
        ]
    """.trimIndent() + "\n"

    private fun content(extra: () -> Unit = {}) {
        write("task_formats.json", """[{"task_format_id": 1, "code": "TRUE_FALSE", "name": "Igaz-hamis", "answer_mode": "CHOICE"}]""")
        write("HU/subject.json", """{"subject_id": 1, "code": "HU", "name_hu": "a", "name_sk": "b", "track": "HU"}""")
        write("HU/01-t/topic.json", """{"topic_id": 10, "title": "Téma", "order_index": 1, "is_published": true}""")
        write("HU/01-t/tasks.json", tasks)
        write("HU/01-t/01.md", lesson(100, "Szintagmák · Hozzárendelő szószerkezet", 1))
        write("HU/01-t/02.json", practice(101, "Hozzárendelő szószerkezet · Gyakorlás", "MINI", 2))
        write("HU/01-t/03.md", lesson(102, "Szintagmák · Alárendelő", 3))
        write("HU/01-t/04.json", practice(103, "Szintagmák · Mini teszt: alárendelő szerkezet", "MINI", 4))
        write("HU/01-t/05.json", practice(104, "Szintagmák · Blokk-teszt", "TOPIC", 5))
        write("HU/01-t/06.md", lesson(105, "Mondatrészek · Az állítmány", 6))
        write("HU/01-t/07.json", practice(106, "Mondatrészek · Összefoglaló teszt (összevonva)", "TOPIC", 7))
        write("HU/01-t/08.json", practice(107, "Téma · Záró teszt", "TOPIC", 8))
        extra()
    }

    private fun run(write: Boolean, overrides: Map<Long, StepMigration.StepOverride> = emptyMap()) = StepMigration(dir, overrides).run(write)

    @Test
    fun dryRunChangesNothingAndReportsTheCounts() {
        content()
        val before = dir.walkTopDown().filter { it.isFile }.associate { it.path to it.readText() }
        val result = run(write = false)

        assertEquals(before, dir.walkTopDown().filter { it.isFile }.associate { it.path to it.readText() })
        assertFalse(result.written)
        assertEquals(8, result.changedUnits)
        assertEquals(0, result.before.final)
        assertEquals(1, result.after.final)
        assertEquals(7, result.after.withGroup)
        assertEquals(2, result.tfOptionsToMark)
        assertEquals(emptyList(), result.predictedErrors)
    }

    @Test
    fun rulesGiveGroupsTitlesAndTheFinalTest() {
        content()
        val plans = run(write = false).plans.associateBy { it.id }

        assertEquals("Szintagmák" to "Hozzárendelő szószerkezet", plans.getValue(100).let { it.newGroup to it.newTitle })
        // "X · Gyakorlás": the group of the lesson before it, the title X
        assertEquals("Szintagmák" to "Hozzárendelő szószerkezet", plans.getValue(101).let { it.newGroup to it.newTitle })
        // "G · Mini teszt: t": the group G and the title t with a capital letter
        assertEquals("Szintagmák" to "Alárendelő szerkezet", plans.getValue(103).let { it.newGroup to it.newTitle })
        // a block test: the group of the step before it, the title X
        assertEquals("Szintagmák" to "Szintagmák", plans.getValue(104).let { it.newGroup to it.newTitle })
        assertEquals("Mondatrészek" to "Mondatrészek", plans.getValue(106).let { it.newGroup to it.newTitle })
        // the final test: no group, kind FINAL, the title X
        val final = plans.getValue(107)
        assertEquals(Triple(null, "Téma", "FINAL"), Triple(final.newGroup, final.newTitle, final.newKind))
        assertEquals(emptyList(), plans.values.flatMap { it.flags })
    }

    @Test
    fun writeKeepsTheFormattingAndTheResultIsValid() {
        content()
        val result = run(write = true)
        assertEquals(emptyList(), result.predictedErrors)

        val json = File(dir, "HU/01-t/02.json").readText()
        assertTrue("    \"title\":  \"Hozzárendelő szószerkezet\",\n    \"group\":  \"Szintagmák\",\n    \"practice_kind\":  \"MINI\"," in json, json)
        assertTrue("    \"practice_kind\":  \"FINAL\"," in File(dir, "HU/01-t/08.json").readText())
        assertFalse("\"group\"" in File(dir, "HU/01-t/08.json").readText())
        assertTrue("title: Hozzárendelő szószerkezet\ngroup: Szintagmák\nestimated_minutes: 3" in File(dir, "HU/01-t/01.md").readText())
        val options = File(dir, "HU/01-t/tasks.json").readText()
        assertTrue("        \"text\": \"igaz\",\n        \"is_true\": true\n" in options, options)
        assertTrue("        \"text\": \"hamis\",\n        \"is_true\": false,\n        \"why\": \"Mert.\"\n" in options, options)

        // the migrated folder is a valid content folder in the new format
        val loader = ContentLoader(dir)
        val loaded = loader.load()
        assertEquals(emptyList(), loaded.readErrors)
        assertEquals(emptyList(), ContentValidator(loader::relative).validate(loaded))
    }

    @Test
    fun aSecondRunChangesNothing() {
        content()
        run(write = true)
        val after = dir.walkTopDown().filter { it.isFile }.associate { it.path to it.readText() }

        val second = run(write = true)
        assertEquals(0, second.totalChanges)
        assertEquals(0, second.filesChanged)
        assertEquals(0, second.tfTasksToPatch)
        assertEquals(after, dir.walkTopDown().filter { it.isFile }.associate { it.path to it.readText() })
    }

    @Test
    fun aStepWithoutTheSeparatorIsFlaggedAndChangedByAnOverrideOnly() {
        content { write("HU/01-t/01.md", lesson(100, "Hozzárendelő szószerkezet", 1)) }
        val plain = run(write = false)
        val flagged = plain.plans.single { it.id == 100L }
        assertEquals(listOf("NO-SEPARATOR", "VALIDATOR"), flagged.flags.map { it.category })
        assertFalse(flagged.changed)
        assertTrue(plain.predictedErrors.any { "unit 100: this step has no group" in it })

        val decided = run(
            write = true,
            overrides = StepMigration.parseOverrides("""{"100": {"group": "Szintagmák"}}"""),
        )
        assertEquals(emptyList(), decided.predictedErrors)
        assertTrue("group: Szintagmák" in File(dir, "HU/01-t/01.md").readText())
        assertEquals(0, run(write = true).totalChanges)
    }

    @Test
    fun anOverrideCanChangeTheTitleToo() {
        content()
        val plans = run(
            write = false,
            overrides = StepMigration.parseOverrides("""{"104": {"title": "A szintagmák összefoglalása"}}"""),
        ).plans.associateBy { it.id }
        assertEquals("A szintagmák összefoglalása", plans.getValue(104).newTitle)
        assertEquals("Szintagmák", plans.getValue(104).newGroup)
    }

    @Test
    fun aMiniTestOfAnotherGroupAndABlockTestOfAnotherNameAreFlagged() {
        content {
            write("HU/01-t/04.json", practice(103, "Más csoport · Mini teszt: alárendelő", "MINI", 4))
            write("HU/01-t/07.json", practice(106, "Egészen más név · Blokk-teszt", "TOPIC", 7))
        }
        val plans = run(write = false).plans.associateBy { it.id }
        assertEquals(listOf("MINI-GROUP"), plans.getValue(103).flags.map { it.category }.filter { it == "MINI-GROUP" })
        // the block test is titled with the group it closes, not with the old prefix
        assertEquals("Mondatrészek" to "Mondatrészek", plans.getValue(106).let { it.newGroup to it.newTitle })
    }

    @Test
    fun aMiniTestTitledOnlyByAPartNumberTakesTheTitleOfItsLesson() {
        content { write("HU/01-t/04.json", practice(103, "Szintagmák · Mini teszt: 2. rész", "MINI", 4)) }
        val plans = run(write = true).plans.associateBy { it.id }
        assertEquals("Alárendelő", plans.getValue(103).newTitle)
        assertEquals("Szintagmák", plans.getValue(103).newGroup)
        assertTrue("\"title\":  \"Alárendelő\"" in File(dir, "HU/01-t/04.json").readText())
        assertEquals(0, run(write = true).totalChanges)
    }

    @Test
    fun theFinalTestIsCrossCheckedWithTheOldPositionRule() {
        // the last block test of a topic with two of them is the final test by the old rule, but its title says nothing
        content { write("HU/01-t/08.json", practice(107, "Téma · Blokk-teszt", "TOPIC", 8)) }
        val plans = run(write = false).plans.associateBy { it.id }
        assertTrue(plans.getValue(107).flags.any { it.category == "FINAL-CROSSCHECK" })
        assertEquals("TOPIC", plans.getValue(107).newKind)

        // "Záró teszt" on a step that is not last
        content { write("HU/01-t/07.json", practice(106, "Téma · Záró teszt", "TOPIC", 7)) }
        val other = run(write = false).plans.associateBy { it.id }
        assertTrue(other.getValue(106).flags.any { it.category == "FINAL-CROSSCHECK" })
    }

    @Test
    fun unpublishedStepsAreMigratedWithoutBlockingTheRest() {
        content { write("HU/01-t/09.json", practice(108, "Valami · Mini teszt: később", "MINI", 9, published = false)) }
        val result = run(write = true)
        assertEquals(emptyList(), result.predictedErrors)
        assertEquals("Valami", result.plans.single { it.id == 108L }.newGroup)
        assertEquals(0, run(write = true).totalChanges)
    }

    @Test
    fun aTrueFalseOptionWhoseLabelAndTextDisagreeIsAnError() {
        content { write("HU/01-t/tasks.json", tasks.replace("\"text\": \"igaz\"", "\"text\": \"hamis\"")) }
        val result = run(write = false)
        assertEquals(1, result.tfErrors.size)
        assertTrue("disagree" in result.tfErrors.single().message, result.tfErrors.toString())
        assertEquals(0, result.tfTasksToPatch)
    }

    @Test
    fun theReportListsTheFlagsAndCanBeCsv() {
        content { write("HU/01-t/01.md", lesson(100, "Hozzárendelő szószerkezet", 1)) }
        val result = run(write = false)
        val markdown = result.markdown()
        assertTrue("## Flagged steps" in markdown && "NO-SEPARATOR" in markdown && "| 100 |" in markdown, markdown)
        assertTrue(result.csv().lines().first().startsWith("unit_id,file,"))
    }

    @Test
    fun patchesKeepWindowsLineEndingsAndQuotedTitles() {
        val md = "---\r\nlearning_unit_id: 1\r\ntitle: \"A · B\"\r\nsort_order: 1\r\n---\r\ntext\r\n"
        assertEquals("---\r\nlearning_unit_id: 1\r\ntitle: \"B\"\r\ngroup: \"A\"\r\nsort_order: 1\r\n---\r\ntext\r\n", StepMigration.patchMarkdown(md, "B", "A"))

        val json = "{\r\n  \"title\": \"X · \\\"Y\\\"\",\r\n  \"practice_kind\": \"TOPIC\"\r\n}\r\n"
        assertEquals(
            "{\r\n  \"title\": \"\\\"Y\\\"\",\r\n  \"group\": \"X\",\r\n  \"practice_kind\": \"FINAL\"\r\n}\r\n",
            StepMigration.patchPracticeJson(json, "\"Y\"", "X", "FINAL"),
        )
    }

    @Test
    fun inlineOptionsGetIsTrueToo() {
        val text = "[\n  {\n    \"task_id\": 5,\n    \"options\": [\n      { \"label\": \"I\", \"text\": \"igaz\" },\n      { \"label\": \"H\", \"text\": \"hamis\" }\n    ]\n  }\n]\n"
        val patched = StepMigration.patchTasks(text, mapOf(5L to mapOf("I" to true, "H" to false)))
        assertTrue("{ \"label\": \"I\", \"text\": \"igaz\", \"is_true\": true }," in patched, patched)
        assertTrue("{ \"label\": \"H\", \"text\": \"hamis\", \"is_true\": false }" in patched, patched)
    }
}
