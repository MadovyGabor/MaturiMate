package com.madovygabor.maturimate.pipeline

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.test.fail

class ContentValidatorTest {

    private val fixture = File(javaClass.getResource("/content-valid")!!.toURI())
    private val valid = ContentLoader(fixture).load()

    private fun errorsOf(content: ContentSet) = ContentValidator().validate(content)

    private fun assertError(content: ContentSet, expected: String) {
        val errors = errorsOf(content)
        if (errors.none { expected in it }) fail("expected an error containing '$expected', got $errors")
    }

    private fun withTask(taskId: Long, change: (TaskEntry) -> TaskEntry) =
        valid.copy(tasks = valid.tasks.map { if (it.entry.taskId == taskId) it.copy(entry = change(it.entry)) else it })

    @Test
    fun validFixtureHasNoErrors() {
        assertEquals(emptyList(), errorsOf(valid))
        assertEquals(3, valid.topics.size)
        assertEquals(3, valid.summaries.size)
        assertEquals(6, valid.practices.size)
        assertEquals(7, valid.tasks.size)
        assertEquals(emptyList(), ContentValidator().also { it.validate(valid) }.warnings)
    }

    @Test
    fun longOrOrdinalTopicDescriptionIsOnlyAWarning() {
        fun described(text: String?) = valid.copy(
            topics = valid.topics.mapIndexed { i, t -> if (i == 0) t.copy(file = t.file.copy(description = text)) else t },
        )
        val validator = ContentValidator()
        assertEquals(emptyList(), validator.validate(described("Hasonlat és metafora")))
        assertEquals(emptyList(), validator.warnings)
        assertEquals(emptyList(), validator.validate(described("1. tétel, nyelvtani rész: " + "x".repeat(60))))
        assertEquals(2, validator.warnings.size)
        assertTrue(validator.warnings.any { "ordinal" in it })
        assertTrue(validator.warnings.any { "characters" in it })
    }

    private fun titled(title: String) = valid.copy(
        summaries = valid.summaries.map { it.copy(title = title) },
        practices = valid.practices.map { if (it.file.learningUnitId == 101L) it.copy(file = it.file.copy(title = title)) else it },
    )

    @Test
    fun stepTitleWithATypeWordIsOnlyAWarning() {
        val validator = ContentValidator()
        listOf(
            "Mini teszt: a kommunikáció folyamata", "mini test: komunikácia", "Blokk-teszt", "Blokk teszt - Irodalom",
            "Záró teszt", "Blokkový test", "Záverečný test: celok", "Minitest",
        ).forEach { title ->
            assertEquals(emptyList(), validator.validate(titled(title)), title)
            assertTrue(validator.warnings.any { "starts with the step type" in it && "unit 100" in it }, "no type warning for $title")
        }
    }

    @Test
    fun stepTitleWithTheGroupSeparatorIsAnError() {
        assertError(titled("Ókori kultúrák · Az ókor kultúrái"), "contains \" · \"")
        assertError(titled("Ókori kultúrák · Az ókor kultúrái"), "unit 100")
        assertError(titled("Ókori kultúrák · Az ókor kultúrái"), "write it as `group`")
    }

    @Test
    fun normalStepTitlesDoNotWarn() {
        val validator = ContentValidator()
        listOf("A kommunikáció folyamata", "Mini tesztek és feladatok", "Blokkdiagram", "Záróvizsga felkészülés", "Hasonlat és metafora")
            .forEach { assertEquals(emptyList(), validator.validate(titled(it)), it); assertEquals(emptyList(), validator.warnings, it) }
    }

    @Test
    fun summaryFrontMatterAndTextAreRead() {
        val summary = valid.summaries.first { it.learningUnitId == 100L }
        assertEquals(100, summary.learningUnitId)
        assertEquals("OWN", summary.provenance.sourceType)
        assertEquals(listOf("Mi a szókép?", "Tipp"), summary.pages.map { it.title })
        assertEquals(listOf("PARAGRAPH", "EXAMPLE"), summary.pages[0].blocks.map { it.type })
        assertEquals("TIP", summary.pages[1].blocks.last().type)
    }

    @Test
    fun practiceKindsAndWhyAreRead() {
        assertEquals(
            mapOf(101L to "TOPIC", 102L to "FINAL", 301L to "MINI", 302L to "TOPIC", 304L to "TOPIC", 305L to "FINAL"),
            valid.practices.associate { it.file.learningUnitId to it.file.practiceKind },
        )
        val why = valid.tasks.first { it.entry.taskId == 1001L }.entry.options.first().why
        assertTrue(why!!.startsWith("A hasonlat"))
    }

    @Test
    fun groupsAndTrueFalseMarksAreRead() {
        assertEquals(
            mapOf(100L to "Szóképek", 300L to "Ismétlő alakzatok", 303L to "Fokozó alakzatok"),
            valid.summaries.associate { it.learningUnitId to it.group },
        )
        assertEquals(
            mapOf(101L to "Szóképek", 102L to null, 301L to "Ismétlő alakzatok", 302L to "Ismétlő alakzatok", 304L to "Fokozó alakzatok", 305L to null),
            valid.practices.associate { it.file.learningUnitId to it.file.group },
        )
        val tf = valid.tasks.first { it.entry.taskId == 1002L }.entry
        assertEquals(listOf(true, false), tf.options.map { it.isTrue })
        assertEquals(listOf<Boolean?>(null, null, null), valid.tasks.first { it.entry.taskId == 1001L }.entry.options.map { it.isTrue })
    }

    @Test
    fun privateFilesAreNeverRead() {
        // notes_private.json in the fixture is not valid JSON; reading it would add a read error
        assertTrue(valid.readErrors.isEmpty())
    }

    @Test
    fun onlyTheRootTopicCarriesTheSubject() {
        val (root, leaf) = valid.topics
        assertEquals(1L, root.subjectId)
        assertEquals(null, root.parentTopicId)
        assertEquals(null, leaf.subjectId)
        assertEquals(10L, leaf.parentTopicId)
    }

    @Test
    fun mcSingleNeedsExactlyOneKey() = assertError(
        withTask(1001) { it.copy(key = it.key + KeyEntry(slot = 2, option = "A")) },
        "MC_SINGLE has exactly one key",
    )

    @Test
    fun keyMustPointToAnExistingOption() = assertError(
        withTask(1001) { it.copy(key = listOf(KeyEntry(option = "Z"))) },
        "not an ANSWER option",
    )

    @Test
    fun trueFalseNeedsTwoOptions() = assertError(
        withTask(1002) { it.copy(options = it.options + OptionEntry("X", "talán", isTrue = false)) },
        "TRUE_FALSE has exactly two options",
    )

    @Test
    fun trueFalseOptionsNeedIsTrue() {
        assertError(withTask(1002) { it.copy(options = it.options.map { o -> o.copy(isTrue = null) }) }, "have no is_true")
        assertError(withTask(1002) { it.copy(options = it.options.map { o -> o.copy(isTrue = if (o.label == "I") true else null) }) }, "option(s) 'H' have no is_true")
    }

    @Test
    fun trueFalseNeedsExactlyOneTrueAndOneFalse() {
        assertError(withTask(1002) { it.copy(options = it.options.map { o -> o.copy(isTrue = true) }) }, "exactly one option with is_true true")
        assertError(withTask(1002) { it.copy(options = it.options.map { o -> o.copy(isTrue = false) }) }, "exactly one option with is_true true")
    }

    @Test
    fun trueFalseLabelsAreFreeAndIsTrueDecidesTheMeaning() {
        // the second option can be the true one, with any labels
        assertEquals(
            emptyList(),
            errorsOf(withTask(1002) { it.copy(options = listOf(OptionEntry("P", "nem", isTrue = false), OptionEntry("N", "igen", isTrue = true)), key = listOf(KeyEntry(option = "N"))) }),
        )
    }

    @Test
    fun isTrueOnAnotherFormatIsAnError() = assertError(
        withTask(1001) { it.copy(options = it.options.map { o -> o.copy(isTrue = o.label == "B") }) },
        "is_true is only allowed on the options of a TRUE_FALSE task",
    )

    @Test
    fun promptsOnlyInMatching() = assertError(
        withTask(1001) { it.copy(options = it.options + OptionEntry("1", "x", role = "PROMPT")) },
        "only MATCHING tasks can have PROMPT options",
    )

    @Test
    fun matchingNeedsOneKeyPerPrompt() = assertError(
        withTask(1004) { it.copy(key = it.key.take(1)) },
        "one key per PROMPT option",
    )

    @Test
    fun gapMarkersMustNotHaveHoles() = assertError(
        withTask(1005) { it.copy(questionText = "A [[1]] és a [[3]].") },
        "without holes",
    )

    @Test
    fun everyGapNeedsAnAcceptedAnswer() = assertError(
        withTask(1005) { it.copy(acceptedAnswers = it.acceptedAnswers.filter { a -> a.slot == 1 }) },
        "slot 2 has no accepted answer",
    )

    @Test
    fun gapMarkersOnlyInGapFormats() = assertError(
        withTask(1003) { it.copy(questionText = "Mi ez: [[1]]?") },
        "only allowed in GAP_CHOICE and GAP_FILL",
    )

    @Test
    fun typedTaskCannotHaveOptions() = assertError(
        withTask(1003) { it.copy(options = listOf(OptionEntry("A", "x"))) },
        "cannot have options",
    )

    @Test
    fun htmlIsRejected() = assertError(
        withTask(1001) { it.copy(questionText = "Melyik <b>szókép</b>?") },
        "contains HTML",
    )

    @Test
    fun unclosedBoldIsRejected() = assertError(
        withTask(1001) { it.copy(questionText = "Melyik **szókép?") },
        "unclosed **",
    )

    @Test
    fun unknownTagIsRejected() = assertError(
        withTask(1001) { it.copy(tags = listOf("nincs ilyen")) },
        "is not in tags.json",
    )

    @Test
    fun unknownFormatIsRejected() = assertError(
        withTask(1001) { it.copy(format = "ESSAY") },
        "unknown format",
    )

    @Test
    fun sourceTypeIsRequired() = assertError(
        withTask(1001) { it.copy(sourceType = null) },
        "source_type is missing",
    )

    @Test
    fun aiReviewedNeedsReviewDate() = assertError(
        withTask(1003) { it.copy(reviewedAt = null) },
        "AI_REVIEWED needs reviewed_at",
    )

    @Test
    fun publicDomainNeedsSourceNote() = assertError(
        withTask(1001) { it.copy(sourceType = "PUBLIC_DOMAIN") },
        "PUBLIC_DOMAIN needs source_note",
    )

    @Test
    fun taskIdsAreUnique() = assertError(
        valid.copy(tasks = valid.tasks + valid.tasks.first()),
        "task: id 1001 is used more than once",
    )

    @Test
    fun roundSizeCannotExceedTheTasks() = assertError(
        valid.copy(practices = valid.practices.map { if (it.file.learningUnitId == 101L) it.copy(file = it.file.copy(roundSize = 6)) else it }),
        "round_size 6 is larger than the 5 tasks",
    )

    @Test
    fun roundSizeCannotBeSmallerThanTheRequiredTasks() = assertError(
        valid.copy(practices = valid.practices.map { if (it.file.learningUnitId == 101L) it.copy(file = it.file.copy(roundSize = 2)) else it }),
        "round_size 2 is smaller than the 3 required (core) tasks",
    )

    @Test
    fun aRoundCanBeFilledWithRandomTasksBeyondTheRequiredOnes() {
        // 3 required and 2 more in the pool: a round of 4 is valid
        assertEquals(
            emptyList(),
            errorsOf(valid.copy(practices = valid.practices.map { if (it.file.learningUnitId == 101L) it.copy(file = it.file.copy(roundSize = 4)) else it })),
        )
    }

    @Test
    fun practiceTasksMustExist() = assertError(
        valid.copy(practices = valid.practices.map {
            it.copy(file = it.file.copy(tasks = it.file.tasks + UnitTaskEntry(9999)))
        }),
        "task 9999 does not exist",
    )

    @Test
    fun tasksOnlyInLeafTopics() = assertError(
        valid.copy(tasks = valid.tasks.map { it.copy(topicId = 10) }),
        "tasks must be in a leaf topic",
    )

    @Test
    fun unitSortOrderIsUniqueInTopic() = assertError(
        valid.copy(practices = valid.practices.map { it.copy(file = it.file.copy(sortOrder = 1)) }),
        "sort_order 1 is used by more than one unit",
    )

    private fun withPractice(kind: String, change: (PracticeUnitFile) -> PracticeUnitFile = { it }) =
        valid.copy(practices = valid.practices.map {
            if (it.file.learningUnitId == 101L) it.copy(file = change(it.file.copy(practiceKind = kind))) else it
        })

    @Test
    fun practiceKindMustBeKnown() = assertError(withPractice("QUIZ"), "practice_kind 'QUIZ' must be one of")

    @Test
    fun aFinalTestMaySitOnALeafWhenItIsLastAndHasNoGroup() {
        // the block test 101 is the last step of leaf 11: as a FINAL test without a group it is valid
        assertEquals(emptyList(), errorsOf(withPractice("FINAL") { it.copy(group = null) }))
    }

    @Test
    fun miniTestCannotSitOnAParentTopic() = assertError(
        valid.copy(practices = valid.practices.map {
            if (it.file.learningUnitId == 102L) it.copy(file = it.file.copy(practiceKind = "MINI")) else it
        }),
        "only FINAL tests belong to it",
    )

    @Test
    fun finalTestCannotUseTasksOfAnotherBranch() = assertError(
        valid.copy(
            topics = valid.topics + LoadedTopic(TopicFile(12, "Másik", null, 2, true), null, null, File("x"), false),
            tasks = valid.tasks.map { if (it.entry.taskId == 1003L) it.copy(topicId = 12) else it },
        ),
        "FINAL test: task 1003 is not in this topic or a topic below it",
    )

    @Test
    fun leafFinalTestUsesTasksOfItsOwnLeafOnly() = assertError(
        withPractice305 { it.copy(tasks = it.tasks + UnitTaskEntry(1001)) },
        "task 1001 is not in this topic or a topic below it",
    )

    // ---- steps: groups and final tests (leaf 30: 300 lesson, 301 mini, 302 block test, 303 lesson, 304 block test, 305 final) ----

    private fun withPractice305(change: (PracticeUnitFile) -> PracticeUnitFile) = withUnit(305, practice = change)

    private fun withUnit(
        id: Long,
        summary: (SummaryUnit) -> SummaryUnit = { it },
        practice: (PracticeUnitFile) -> PracticeUnitFile = { it },
    ) = valid.copy(
        summaries = valid.summaries.map { if (it.learningUnitId == id) summary(it) else it },
        practices = valid.practices.map { if (it.file.learningUnitId == id) it.copy(file = practice(it.file)) else it },
    )

    @Test
    fun aGroupStepsMustFollowEachOther() = assertError(
        withUnit(301, practice = { it.copy(group = "Fokozó alakzatok") }),
        "group \"Fokozó alakzatok\" comes back after another group",
    )

    @Test
    fun aLeafHasGroupsOnEveryStepOrOnNone() {
        assertError(withUnit(301, practice = { it.copy(group = null) }), "unit 301: this step has no group, but other steps of topic 30 have one")
        // none at all is valid
        val none = valid.copy(
            summaries = valid.summaries.map { it.copy(group = null) },
            practices = valid.practices.map { it.copy(file = it.file.copy(group = null)) },
        )
        assertEquals(emptyList(), errorsOf(none))
    }

    @Test
    fun aBlockTestHasTheGroupOfTheStepBeforeIt() = assertError(
        withUnit(302, practice = { it.copy(group = "Fokozó alakzatok") }),
        "a block test belongs to the group it closes",
    )

    @Test
    fun theStepAfterABlockTestStartsAnotherGroup() = assertError(
        withUnit(303, summary = { it.copy(group = "Ismétlő alakzatok") }),
        "unit 303: the step after the block test (unit 302) must start another group or be the FINAL test",
    )

    @Test
    fun aFinalTestHasNoGroup() {
        assertError(withPractice305 { it.copy(group = "Alakzatok") }, "unit 305: a FINAL test has no group")
        assertError(withPractice("FINAL") { it }, "unit 101: a FINAL test has no group")
    }

    @Test
    fun theFinalTestOfALeafIsTheLastStep() = assertError(
        withPractice305 { it.copy(sortOrder = 0) },
        "unit 305: the FINAL test of a leaf topic must have the highest sort_order",
    )

    @Test
    fun aTopicHasAtMostOneFinalTest() = assertError(
        withUnit(302, practice = { it.copy(practiceKind = "FINAL", group = null) }),
        "topic 30 has 2 FINAL tests",
    )

    @Test
    fun unpublishedStepsAreNotChecked() {
        // a half-written step with a wrong group does not stop the export
        assertEquals(emptyList(), errorsOf(withUnit(301, practice = { it.copy(group = "Máshol", isPublished = false) })))
    }

    @Test
    fun anEmptyGroupOrOneWithTheSeparatorIsAnError() {
        assertError(withUnit(301, practice = { it.copy(group = " ") }), "group is empty")
        assertError(withUnit(301, practice = { it.copy(group = "A · B") }), "a group is one plain name")
    }

    @Test
    fun aTagUsedBySeveralSubjectsIsAWarning() {
        val other = valid.copy(
            subjects = valid.subjects + SubjectFile(2, "SK_SJL", "Szlovák", "Slovenčina", "SK"),
            topics = valid.topics + LoadedTopic(TopicFile(20, "Téma", null, 1, true), 2L, null, File("x"), false),
            tasks = valid.tasks + valid.tasks.first { it.entry.taskId == 1001L }.let { it.copy(topicId = 20, entry = it.entry.copy(taskId = 9001)) },
        )
        val validator = ContentValidator()
        validator.validate(other)
        assertTrue(validator.warnings.any { "tag 'metafora'" in it && "HU_MJL, SK_SJL" in it && "more than one subject" in it }, validator.warnings.toString())
        // a tag of one subject only does not warn
        validator.validate(valid)
        assertEquals(emptyList(), validator.warnings)
    }

    @Test
    fun aLessonLineThatStartsWithAYearIsAnError() {
        fun lesson(text: String) = valid.copy(summaries = valid.summaries.map {
            it.copy(pages = listOf(LessonPageData(null, listOf(LessonBlockData("PARAGRAPH", text)))))
        })
        assertError(lesson("1848. március 15-én kitört a forradalom."), "line starting with \"1848.\"")
        assertError(lesson("- egy\n10. tíz"), "line starting with \"10.\"")
        assertEquals(emptyList(), errorsOf(lesson("A forradalom 1848. március 15-én tört ki.")))
        assertEquals(emptyList(), errorsOf(lesson("1. egy\n2. kettő\n9. kilenc")))
    }

    @Test
    fun lessonProblemsAreReported() {
        val broken = valid.copy(summaries = valid.summaries.map {
            it.copy(pages = listOf(
                LessonPageData("Üres", emptyList()),
                LessonPageData(null, listOf(LessonBlockData("EXAMPLE", "Melyik <b>?"))),
            ))
        })
        assertError(broken, "a page needs text")
        assertError(broken, "contains HTML")
    }

    @Test
    fun listsAreAllowedInLessonsButNotInTasks() {
        val lessonWithList = valid.copy(summaries = valid.summaries.map {
            it.copy(pages = listOf(LessonPageData(null, listOf(LessonBlockData("PARAGRAPH", "- egy\n- kettő\n1. három")))))
        })
        assertEquals(emptyList(), errorsOf(lessonWithList))
        assertError(
            withTask(1001) { it.copy(explanation = "- egy\n- kettő") },
            "explanation contains a list",
        )
    }

    @Test
    fun optionWhyFollowsTheTextFormat() = assertError(
        withTask(1001) { it.copy(options = it.options.map { o -> o.copy(why = "rossz **jelölés") }) },
        "option why has an unclosed **",
    )
}
