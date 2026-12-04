package com.madovygabor.maturimate.pipeline

import java.io.File

/**
 * Checks a [ContentSet] against the rules of the database design before anything is written.
 * All problems are collected, so one run reports every error.
 */
class ContentValidator(private val describe: (File) -> String = { it.path }) {

    private val errors = mutableListOf<String>()
    private val warningList = mutableListOf<String>()

    /** Remarks of the last [validate] that do not stop anything, for example a topic description too long for its card. */
    val warnings: List<String> get() = warningList.toList()

    fun validate(content: ContentSet): List<String> {
        errors.clear()
        warningList.clear()
        errors += content.readErrors

        checkCatalogues(content)
        checkTopics(content)
        val formats = content.taskFormats.associateBy { it.code }
        val tagNames = content.tags.map { it.name }.toSet()
        content.tasks.forEach { checkTask(it, formats, tagNames) }
        checkTagSpelling(content)
        checkUnits(content)
        checkUniqueIds(content)
        return errors.toList()
    }

    private fun error(where: String, message: String) {
        errors += "$where: $message"
    }

    private fun checkCatalogues(content: ContentSet) {
        content.taskFormats.forEach { f ->
            val where = "task_formats.json (${f.code})"
            length(where, "code", f.code, 30)
            length(where, "name", f.name, 100)
            length(where, "description", f.description, 255)
            oneOf(where, "answer_mode", f.answerMode, ANSWER_MODES)
        }
        content.tags.forEach { t ->
            val where = "tags.json (${t.name})"
            length(where, "name", t.name, 100)
            oneOf(where, "tag_type", t.tagType, TAG_TYPES)
        }
        content.subjects.forEach { s ->
            val where = "subject ${s.code}"
            length(where, "code", s.code, 20)
            length(where, "name_hu", s.nameHu, 100)
            length(where, "name_sk", s.nameSk, 100)
            length(where, "description", s.description, 500)
            oneOf(where, "track", s.track, TRACKS)
        }
    }

    /** A topic description is read on a small card: one short sentence, no ordinal ("1. tétel") in front. */
    private fun checkTopicDescriptionStyle(where: String, description: String?) {
        if (description == null) return
        if (description.length > TOPIC_DESCRIPTION_WARN_LENGTH) {
            warningList += "$where: description is ${description.length} characters; keep it to $TOPIC_DESCRIPTION_WARN_LENGTH or fewer so it reads well on a card"
        }
        if (ORDINAL_PREFIX.containsMatchIn(description)) {
            warningList += "$where: description starts with an ordinal (\"${description.take(20)}\"); leave the number out"
        }
    }

    /**
     * The title of a step is the text every screen shows as it is: no type word (the app shows the type as a chip) and
     * no group (a separate field, `group`). See the content guide, "Step titles and where text is shown".
     * A type word at the start is only an author lint (warning); " · " is an error.
     */
    private fun checkStepTitleStyle(where: String, unitId: Long, title: String) {
        val prefix = STEP_TYPE_PREFIX.find(title.trim())?.value
        if (prefix != null) {
            warningList += "$where (unit $unitId): step title \"$title\" starts with the step type (\"$prefix\"); the app shows the type as a chip, so leave it out of the title"
        }
        if (title.contains(STEP_GROUP_SEPARATOR)) {
            error(where, "unit $unitId: step title \"$title\" contains \"$STEP_GROUP_SEPARATOR\"; the group (sub-topic or block) is its own field, so write it as `group` and keep only the real title here")
        }
    }

    private fun checkStepGroupText(where: String, unitId: Long, group: String?) {
        if (group == null) return
        if (group.isBlank()) error(where, "unit $unitId: group is empty; leave the field out for a step without a group")
        length(where, "group", group, 200)
        if (group.contains(STEP_GROUP_SEPARATOR)) error(where, "unit $unitId: group \"$group\" contains \"$STEP_GROUP_SEPARATOR\"; a group is one plain name")
    }

    private fun checkTopics(content: ContentSet) {
        content.topics.forEach { t ->
            val where = describe(File(t.folder, "topic.json"))
            length(where, "title", t.file.title, 150)
            length(where, "description", t.file.description, 500)
            checkTopicDescriptionStyle(where, t.file.description)
        }
        // order_index is unique among siblings (uq_topic_parent_order, uq_topic_root_order)
        content.topics.groupBy { it.parentTopicId to it.subjectId }.values.forEach { siblings ->
            siblings.groupBy { it.file.orderIndex }.filterValues { it.size > 1 }.forEach { (order, same) ->
                error(describe(same.first().folder), "order_index $order is used by more than one topic at this level")
            }
        }
        // tasks and learning units belong to leaf topics only
        val nonLeaf = content.topics.filter { it.hasChildFolders }.map { it.file.topicId }.toSet()
        content.tasks.filter { it.topicId in nonLeaf }.map { it.source }.distinct().forEach {
            error(describe(it), "tasks must be in a leaf topic (this topic has sub-topics)")
        }
        (content.summaries.filter { it.topicId in nonLeaf }.map { it.source } +
            content.practices.filter { it.topicId in nonLeaf && it.file.practiceKind != "FINAL" }.map { it.source }).forEach {
            error(describe(it), "learning units must be in a leaf topic (this topic has sub-topics; only FINAL tests belong to it)")
        }
    }

    private fun checkTask(task: LoadedTask, formats: Map<String, TaskFormatFile>, tagNames: Set<String>) {
        val t = task.entry
        val where = "${describe(task.source)} (task ${t.taskId})"

        if (t.questionText.isBlank()) error(where, "question_text is empty")
        checkText(where, "question_text", t.questionText)
        t.explanation?.let { checkText(where, "explanation", it) }
        if (t.maxPoints < 1) error(where, "max_points must be at least 1")
        if (t.answerWordLimit != null && t.answerWordLimit <= 0) error(where, "answer_word_limit must be positive")
        checkProvenance(where, Provenance(t.sourceType, t.sourceNote, t.reviewedAt))

        t.tags.filter { it !in tagNames }.forEach { error(where, "tag '$it' is not in tags.json") }
        if (t.tags.size != t.tags.toSet().size) error(where, "a tag is listed twice")
        t.attachments.forEach {
            length(where, "file_url", it.fileUrl, 500)
            length(where, "alt_text", it.altText, 300)
            oneOf(where, "media_type", it.mediaType, MEDIA_TYPES)
        }

        val format = formats[t.format]
        if (format == null) {
            error(where, "unknown format '${t.format}'")
            return
        }

        val gaps = GAP_MARKER.findAll(t.questionText).map { it.groupValues[1].toInt() }.toSortedSet()
        val gapFormat = t.format in GAP_FORMATS
        if (gapFormat) {
            if (gaps.isEmpty()) error(where, "${t.format} needs [[n]] gap markers in question_text")
            else if (gaps.toList() != (1..gaps.size).toList()) error(where, "gap markers must be [[1]] to [[n]] without holes")
        } else if (gaps.isNotEmpty()) {
            error(where, "[[n]] gap markers are only allowed in GAP_CHOICE and GAP_FILL")
        }

        when (format.answerMode) {
            "CHOICE" -> checkChoiceTask(where, t, gaps.size)
            "TEXT" -> checkTextTask(where, t, if (gapFormat) gaps.size else 1)
        }
    }

    /** A tag is a concept key shared by all subjects: the same spelling means the same tag (content guide). */
    private fun checkTagSpelling(content: ContentSet) {
        val parent = content.topics.associate { it.file.topicId to it.parentTopicId }
        val rootSubject = content.topics.filter { it.parentTopicId == null }.associate { it.file.topicId to it.subjectId }
        val subjectCode = content.subjects.associate { it.subjectId to it.code }
        fun subjectOf(topicId: Long): Long? {
            var current: Long? = topicId
            var guard = 0
            while (current != null && guard++ < 50) {
                rootSubject[current]?.let { return it }
                current = parent[current]
            }
            return null
        }
        val subjectsOfTag = mutableMapOf<String, MutableSet<String>>()
        content.tasks.forEach { task ->
            val subject = subjectOf(task.topicId)?.let { subjectCode[it] ?: it.toString() } ?: return@forEach
            task.entry.tags.forEach { subjectsOfTag.getOrPut(it) { sortedSetOf() } += subject }
        }
        subjectsOfTag.filterValues { it.size > 1 }.toSortedMap().forEach { (tag, subjects) ->
            warningList += "tags.json (tag '$tag'): used by tasks of more than one subject (${subjects.joinToString()}); a tag is a concept key and the same spelling means the same tag, so check that it means the same in each subject or give them different names"
        }
    }

    private fun checkTrueFalse(where: String, t: TaskEntry) {
        val answers = t.options.filter { it.role == "ANSWER" }
        if (t.format != "TRUE_FALSE") {
            if (t.options.any { it.isTrue != null }) error(where, "is_true is only allowed on the options of a TRUE_FALSE task (format ${t.format})")
            return
        }
        // the number of options is reported by the TRUE_FALSE check below
        val unmarked = answers.filter { it.isTrue == null }
        if (unmarked.isNotEmpty()) {
            error(where, "TRUE_FALSE option(s) ${unmarked.joinToString { "'${it.label}'" }} have no is_true; mark each of the two options with \"is_true\": true or false")
        } else if (answers.size == 2) {
            val trues = answers.count { it.isTrue == true }
            if (trues != 1) error(where, "TRUE_FALSE needs exactly one option with is_true true and one with false, found $trues true")
        }
    }

    private fun checkChoiceTask(where: String, t: TaskEntry, gapCount: Int) {
        checkTrueFalse(where, t)
        if (t.acceptedAnswers.isNotEmpty()) error(where, "a choice task cannot have accepted_answers")
        if (t.options.size > MAX_CHILD_ROWS) error(where, "at most $MAX_CHILD_ROWS options")

        t.options.forEach {
            length(where, "option label", it.label, 5)
            length(where, "option text", it.text, 500)
            length(where, "option why", it.why, 500)
            it.why?.let { why -> checkText(where, "option why", why) }
            oneOf(where, "option role", it.role, OPTION_ROLES)
            checkText(where, "option text", it.text)
        }
        t.options.groupBy { it.role to it.label }.filterValues { it.size > 1 }.keys.forEach { (role, label) ->
            error(where, "option label '$label' is used twice for role $role")
        }

        val answers = t.options.filter { it.role == "ANSWER" }.map { it.label }.toSet()
        val prompts = t.options.filter { it.role == "PROMPT" }.map { it.label }.toSet()
        if (answers.size < 2) error(where, "a choice task needs at least two ANSWER options")
        if (prompts.isNotEmpty() && t.format != "MATCHING") error(where, "only MATCHING tasks can have PROMPT options")

        val slots = t.key.map { it.slot }
        if (t.key.isEmpty()) error(where, "a choice task needs a key")
        if (slots.sorted() != (1..slots.size).toList()) error(where, "key slots must be 1 to n, each once")
        t.key.forEach { k ->
            if (k.option !in answers) error(where, "key slot ${k.slot} points to '${k.option}', which is not an ANSWER option")
            if (t.format == "MATCHING") {
                if (k.prompt == null) error(where, "MATCHING key slot ${k.slot} needs a prompt")
                else if (k.prompt !in prompts) error(where, "key slot ${k.slot} prompt '${k.prompt}' is not a PROMPT option")
            } else if (k.prompt != null) {
                error(where, "only MATCHING keys can have a prompt")
            }
        }

        when (t.format) {
            "MC_SINGLE" -> if (t.key.size != 1) error(where, "MC_SINGLE has exactly one key (slot 1)")
            "TRUE_FALSE" -> {
                if (answers.size != 2) error(where, "TRUE_FALSE has exactly two options")
                if (t.key.size != 1) error(where, "TRUE_FALSE has exactly one key (slot 1)")
            }
            "MATCHING" -> {
                if (prompts.size < 2) error(where, "MATCHING needs at least two PROMPT options")
                if (t.key.size != prompts.size) error(where, "MATCHING needs one key per PROMPT option")
                if (t.key.mapNotNull { it.prompt }.toSet().size != t.key.size) error(where, "each prompt is matched once")
            }
            "ORDERING" -> {
                if (t.key.size != answers.size) error(where, "ORDERING needs one key per item")
                if (t.key.map { it.option }.toSet().size != t.key.size) error(where, "each item appears once in the order")
            }
            "GAP_CHOICE" -> if (t.key.size != gapCount) error(where, "GAP_CHOICE needs one key per gap")
        }
    }

    private fun checkTextTask(where: String, t: TaskEntry, slotCount: Int) {
        if (t.options.isNotEmpty()) error(where, "a typed-answer task cannot have options")
        if (t.key.isNotEmpty()) error(where, "a typed-answer task cannot have a key")
        if (t.acceptedAnswers.size > MAX_CHILD_ROWS) error(where, "at most $MAX_CHILD_ROWS accepted answers")
        t.acceptedAnswers.forEach {
            length(where, "accepted answer", it.text, 300)
            if (it.text.isBlank()) error(where, "an accepted answer is empty")
            if (it.slot !in 1..slotCount) error(where, "accepted answer slot ${it.slot} has no gap")
        }
        (1..slotCount).filter { slot -> t.acceptedAnswers.none { it.slot == slot } }.forEach {
            error(where, "slot $it has no accepted answer")
        }
        t.acceptedAnswers.groupBy { it.slot to it.text }.filterValues { it.size > 1 }.keys.forEach { (slot, text) ->
            error(where, "accepted answer '$text' is listed twice for slot $slot")
        }
    }

    private fun checkUnits(content: ContentSet) {
        val tasksById = content.tasks.associateBy { it.entry.taskId }

        content.summaries.forEach { u ->
            val where = describe(u.source)
            length(where, "title", u.title, 200)
            checkStepTitleStyle(where, u.learningUnitId, u.title)
            checkStepGroupText(where, u.learningUnitId, u.group)
            if (u.pages.isEmpty()) error(where, "a SUMMARY unit needs text")
            if (u.pages.size > MAX_PAGES) error(where, "at most $MAX_PAGES pages")
            u.pages.forEachIndexed { index, page ->
                val pageWhere = "$where (page ${index + 1})"
                length(pageWhere, "page title", page.title, 200)
                if (page.blocks.isEmpty()) error(pageWhere, "a page needs text")
                if (page.blocks.size > MAX_BLOCKS) error(pageWhere, "at most $MAX_BLOCKS blocks on a page")
                page.blocks.forEach { block ->
                    if (block.text.isBlank()) error(pageWhere, "an empty ${block.type.lowercase()} block")
                    checkText(pageWhere, "text", block.text, allowLists = true)
                }
            }
            positive(where, "estimated_minutes", u.estimatedMinutes)
            if (u.xpReward < 0) error(where, "xp_reward cannot be negative")
            checkProvenance(where, u.provenance)
        }

        content.practices.forEach { p ->
            val u = p.file
            val where = describe(p.source)
            length(where, "title", u.title, 200)
            checkStepTitleStyle(where, u.learningUnitId, u.title)
            checkStepGroupText(where, u.learningUnitId, u.group)
            positive(where, "estimated_minutes", u.estimatedMinutes)
            positive(where, "round_size", u.roundSize)
            if (u.xpReward < 0) error(where, "xp_reward cannot be negative")
            checkProvenance(where, Provenance(u.sourceType, u.sourceNote, u.reviewedAt))
            oneOf(where, "practice_kind", u.practiceKind, PRACTICE_KINDS)

            if (u.tasks.isEmpty()) error(where, "a PRACTICE unit needs tasks")
            u.tasks.filter { it.taskId !in tasksById }.forEach { error(where, "task ${it.taskId} does not exist") }
            if (u.tasks.map { it.taskId }.toSet().size != u.tasks.size) error(where, "a task is listed twice")
            if (u.practiceKind == "FINAL") {
                // the closing test of a topic: its tasks lie in the topic's own subtree (a leaf counts itself)
                val own = descendants(content, p.topicId) + p.topicId
                u.tasks.mapNotNull { tasksById[it.taskId] }.filter { it.topicId !in own }.forEach {
                    error(where, "unit ${u.learningUnitId}: FINAL test: task ${it.entry.taskId} is not in this topic or a topic below it")
                }
            }
            // a round shows round_size tasks: every required (core) task, and random ones of the rest to fill it
            val core = u.tasks.count { it.isCore }
            if (u.roundSize > u.tasks.size) error(where, "round_size ${u.roundSize} is larger than the ${u.tasks.size} tasks")
            if (u.roundSize < core) error(where, "round_size ${u.roundSize} is smaller than the $core required (core) tasks")
        }

        checkStepStructure(content)

        // sort_order is unique within a topic (uq_learning_unit_order)
        val orders = content.summaries.map { Triple(it.topicId, it.sortOrder, it.source) } +
            content.practices.map { Triple(it.topicId, it.file.sortOrder, it.source) }
        orders.groupBy { it.first to it.second }.filterValues { it.size > 1 }.forEach { (key, same) ->
            error(describe(same.first().third), "sort_order ${key.second} is used by more than one unit in this topic")
        }
    }

    /** One step of a topic as the structure rules see it. */
    private class Step(val id: Long, val kind: String, val group: String?, val sortOrder: Int, val source: File)

    /**
     * The rules of groups and final tests, per topic, on the published steps in `sort_order`:
     * - FINAL: at most one per topic, no group, and on a leaf the last step.
     * - A leaf has a group on every step except its final test, or on none.
     * - A group is one contiguous run of steps.
     * - A block test (TOPIC) has the group of the step before it (the group it closes); the step after it has another
     *   group or is the final test.
     * Unpublished steps are not checked (they are still being written).
     */
    private fun checkStepStructure(content: ContentSet) {
        val nonLeaf = content.topics.filter { it.hasChildFolders }.map { it.file.topicId }.toSet()
        val published = content.summaries.filter { it.isPublished }.map { it.topicId to Step(it.learningUnitId, "SUMMARY", it.group, it.sortOrder, it.source) } +
            content.practices.filter { it.file.isPublished }.map { it.topicId to Step(it.file.learningUnitId, it.file.practiceKind, it.file.group, it.file.sortOrder, it.source) }
        published.groupBy({ it.first }, { it.second }).forEach { (topicId, unsorted) ->
            val steps = unsorted.sortedBy { it.sortOrder }
            val leaf = topicId !in nonLeaf

            val finals = steps.filter { it.kind == "FINAL" }
            if (finals.size > 1) {
                error(describe(finals.last().source), "topic $topicId has ${finals.size} FINAL tests (units ${finals.joinToString { it.id.toString() }}); a topic has at most one closing test")
            }
            finals.forEach { f ->
                if (f.group != null) error(describe(f.source), "unit ${f.id}: a FINAL test has no group (remove \"group\"); it closes the whole topic")
                if (leaf && f !== steps.last()) {
                    error(describe(f.source), "unit ${f.id}: the FINAL test of a leaf topic must have the highest sort_order of the published units of the topic (it comes last)")
                }
            }
            if (!leaf) return@forEach

            val body = steps.filter { it.kind != "FINAL" }
            if (body.none { it.group != null }) return@forEach
            body.filter { it.group == null }.forEach {
                error(describe(it.source), "unit ${it.id}: this step has no group, but other steps of topic $topicId have one; give every step of the topic a group (the final test has none) or none")
            }

            // contiguous runs
            val seen = mutableSetOf<String>()
            var previous: String? = null
            for (s in body) {
                val g = s.group
                if (g != null && g != previous && !seen.add(g)) {
                    error(describe(s.source), "unit ${s.id}: group \"$g\" comes back after another group; the steps of a group must follow each other in sort_order (rename it or move the step)")
                }
                previous = g
            }

            // a block test closes the group before it, and a new group (or the final test) follows it
            body.forEachIndexed { index, s ->
                if (s.kind != "TOPIC") return@forEachIndexed
                val before = body.getOrNull(index - 1)
                if (before != null && s.group != null && before.group != null && s.group != before.group) {
                    error(describe(s.source), "unit ${s.id}: a block test belongs to the group it closes: its group \"${s.group}\" must be the group of the step before it (unit ${before.id}, \"${before.group}\")")
                }
                val after = body.getOrNull(index + 1)
                if (after != null && s.group != null && after.group == s.group) {
                    error(describe(after.source), "unit ${after.id}: the step after the block test (unit ${s.id}) must start another group or be the FINAL test, but it has the same group \"${s.group}\"")
                }
            }
        }
    }

    private fun checkUniqueIds(content: ContentSet) {
        fun duplicates(table: String, ids: List<Long>) =
            ids.groupingBy { it }.eachCount().filterValues { it > 1 }.keys.forEach {
                errors += "$table: id $it is used more than once"
            }
        duplicates("task_format", content.taskFormats.map { it.taskFormatId })
        duplicates("tag", content.tags.map { it.tagId })
        duplicates("subject", content.subjects.map { it.subjectId })
        duplicates("topic", content.topics.map { it.file.topicId })
        duplicates("task", content.tasks.map { it.entry.taskId })
        duplicates("learning_unit", content.summaries.map { it.learningUnitId } + content.practices.map { it.file.learningUnitId })
        content.taskFormats.groupBy { it.code }.filterValues { it.size > 1 }.keys.forEach { errors += "task_format: code $it is used twice" }
        content.tags.groupBy { it.name }.filterValues { it.size > 1 }.keys.forEach { errors += "tag: name $it is used twice" }
        content.subjects.groupBy { it.code }.filterValues { it.size > 1 }.keys.forEach { errors += "subject: code $it is used twice" }
    }

    /** Ids of the topics below [topicId], at any depth. */
    private fun descendants(content: ContentSet, topicId: Long): Set<Long> {
        val children = content.topics.groupBy({ it.parentTopicId }, { it.file.topicId })
        val found = mutableSetOf<Long>()
        val queue = ArrayDeque(children[topicId].orEmpty())
        while (queue.isNotEmpty()) {
            val id = queue.removeFirst()
            if (found.add(id)) queue += children[id].orEmpty()
        }
        return found
    }

    private fun checkProvenance(where: String, p: Provenance) {
        when (p.sourceType) {
            null -> error(where, "source_type is missing")
            !in SOURCE_TYPES -> error(where, "source_type must be one of $SOURCE_TYPES")
            "AI_REVIEWED" -> if (p.reviewedAt == null || !DATE.matches(p.reviewedAt))
                error(where, "AI_REVIEWED needs reviewed_at (YYYY-MM-DD)")
            "PUBLIC_DOMAIN" -> if (p.sourceNote.isNullOrBlank()) error(where, "PUBLIC_DOMAIN needs source_note (work and edition)")
            "TEACHER" -> if (p.sourceNote.isNullOrBlank()) error(where, "TEACHER needs source_note (reference to the written permission)")
        }
        length(where, "source_note", p.sourceNote, 300)
    }

    /**
     * Only `**bold**`, `*italic*` and `[[n]]` are allowed in texts; the text of a lesson may also have lists
     * (`- ` and `1. ` lines, [allowLists]).
     */
    private fun checkText(where: String, field: String, text: String, allowLists: Boolean = false) {
        FORBIDDEN_MARKUP.forEach { (pattern, name) ->
            if (pattern.containsMatchIn(text)) error(where, "$field contains $name, which the text format does not support")
        }
        if (!allowLists && LIST.containsMatchIn(text)) error(where, "$field contains a list, which the text format does not support here")
        if (allowLists && PLUS_LIST.containsMatchIn(text)) error(where, "$field has a list with '+': write list items with '- '")
        if (allowLists) {
            BIG_NUMBER_LIST.findAll(text).forEach {
                error(where, "$field has a line starting with \"${it.groupValues[1]}\", which the app reads as a numbered list item; " +
                    "do not start a line with a number and a dot (a year such as \"1848. március\": reword it, for example \"Az 1848. évi március\" or \"1848 márciusában\"; " +
                    "a numbered list has the items 1. to 9. only: split a longer one)")
            }
        }
        val singleStars = text.replace("**", "").count { it == '*' }
        if (text.split("**").size % 2 == 0) error(where, "$field has an unclosed **")
        if (singleStars % 2 != 0) error(where, "$field has an unclosed *")
    }

    private fun length(where: String, field: String, value: String?, max: Int) {
        if (value != null && value.length > max) error(where, "$field is longer than $max characters")
    }

    private fun oneOf(where: String, field: String, value: String, allowed: Set<String>) {
        if (value !in allowed) error(where, "$field '$value' must be one of $allowed")
    }

    private fun positive(where: String, field: String, value: Int) {
        if (value <= 0) error(where, "$field must be positive")
    }

    companion object {
        const val TOPIC_DESCRIPTION_WARN_LENGTH = 80
        private val ORDINAL_PREFIX = Regex("""^\s*\d+\s*\.\s*\S+""")
        /** A step title starting with its type (Hungarian or Slovak), alone or followed by ':', '-' or an en dash. */
        internal val STEP_TYPE_PREFIX = Regex(
            """^(?:mini\s*teszt|mini\s*test|blokk-?\s*teszt|blokkový\s+test|blokový\s+test|záró\s+teszt|záverečný\s+test)(?=\s*(?:[:\-–]|$))""",
            RegexOption.IGNORE_CASE,
        )
        internal const val STEP_GROUP_SEPARATOR = " · "
        /** Child rows get ids `task_id * 100 + position`, so a task has at most 99 of each. */
        const val MAX_CHILD_ROWS = 99
        const val MAX_PAGES = 50
        const val MAX_BLOCKS = 30
        val PRACTICE_KINDS = setOf("MINI", "TOPIC", "FINAL")

        val ANSWER_MODES = setOf("CHOICE", "TEXT")
        val TAG_TYPES = setOf("AUTHOR", "WORK", "PERIOD", "CONCEPT")
        val TRACKS = setOf("HU", "SK", "BOTH")
        val MEDIA_TYPES = setOf("IMAGE", "DIAGRAM", "AUDIO")
        val OPTION_ROLES = setOf("ANSWER", "PROMPT")
        val SOURCE_TYPES = setOf("OWN", "TEACHER", "AI_REVIEWED", "PUBLIC_DOMAIN")
        val GAP_FORMATS = setOf("GAP_CHOICE", "GAP_FILL")

        private val GAP_MARKER = Regex("""\[\[(\d+)]]""")
        private val DATE = Regex("""\d{4}-\d{2}-\d{2}""")
        private val FORBIDDEN_MARKUP = listOf(
            Regex("""</?[a-zA-Z][^>]*>""") to "HTML",
            Regex("""]\(""") to "a link",
            Regex("""(?m)^\s{0,3}#{1,6}\s""") to "a heading",
            Regex("""(?m)^\s{0,3}>""") to "a quote block",
            Regex("""`""") to "code",
            Regex("""__""") to "underline",
        )
        private val LIST = Regex("""(?m)^\s*([-+]|\d+\.)\s""")
        private val PLUS_LIST = Regex("""(?m)^\s*\+\s""")
        /** A line of a lesson starting with a number of two or more digits and a dot: "1848. március" (read as a list item). */
        private val BIG_NUMBER_LIST = Regex("""(?m)^\s*(\d{2,}\.)\s""")
    }
}
