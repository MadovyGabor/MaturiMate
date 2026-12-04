package com.madovygabor.maturimate.pipeline

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import java.io.File

/**
 * One-time move of the content from "structure written into titles" to the structured fields of content schema v4:
 * the group of a step (`group`), the final test of a leaf (`practice_kind` FINAL) and the meaning of a true/false
 * option (`is_true`). Run as `migrate-steps <content folder> [--write] [--report=<file>] [--overrides=<json>]`.
 *
 * The files are changed by text patches (a `title` line, a new `group` line, one word of `practice_kind`, a new
 * `is_true` line in an option), so the hand formatting of the files stays. Without `--write` nothing is written.
 * A second run changes nothing: a step that has a group and a title without " · " is left alone.
 *
 * What a title said becomes data by these rules (steps in `sort_order`; steps that are not published are done on a
 * best effort, with the context of the steps before them):
 * 1. Lesson "G · T": group G, title T.
 * 2. Mini test "G · Mini teszt: t": group G, title t with a capital first letter (flagged when G is not the group of the
 *    previous lesson).
 * 3. Mini test "X · Gyakorlás" (or only a type word after the separator): the group of the previous lesson, title X.
 * 4. Block test "X · Blokk-teszt" / "Blokk teszt" / "Összefoglaló teszt", with or without "(...)": the group of the step
 *    before it (the group it closes), title X (flagged when X is not that group).
 * 5. "X · Záró teszt": `practice_kind` FINAL, no group, title X. Checked against the old position rule (the last step of
 *    a leaf with two or more block tests); any difference is flagged.
 * 6. TRUE_FALSE option: `is_true` from the label (I / H) or the text (igaz / hamis); a mismatch is an error.
 * 7. A step without " · " cannot be split: flagged, changed only by an override (`--overrides`).
 */
class StepMigration(
    private val root: File,
    private val overrides: Map<Long, StepOverride> = emptyMap(),
) {

    /** A decision of the owner for one step: [group] (null removes it, when [hasGroup]) and/or [title]. */
    data class StepOverride(val hasGroup: Boolean, val group: String?, val title: String?)

    data class Flag(val category: String, val message: String)

    /** What happens to one step. */
    data class UnitPlan(
        val id: Long,
        val file: String,
        val published: Boolean,
        val oldTitle: String,
        val oldGroup: String?,
        val oldKind: String,
        val newTitle: String,
        val newGroup: String?,
        val newKind: String,
        val rule: String,
        val flags: List<Flag>,
        val notes: List<String>,
    ) {
        val changed: Boolean get() = newTitle != oldTitle || newGroup != oldGroup || newKind != oldKind
    }

    data class TfError(val taskId: Long, val file: String, val message: String)

    class Counts(val lessons: Int, val mini: Int, val topic: Int, val final: Int, val withGroup: Int, val titlesWithSeparatorOrTypeWord: Int, val tfOptionsMarked: Int) {
        override fun toString() =
            "lessons $lessons, mini tests $mini, block tests $topic, final tests $final; steps with a group $withGroup; " +
                "titles with \" · \" or a type word $titlesWithSeparatorOrTypeWord; true/false options with is_true $tfOptionsMarked"
    }

    class Result(
        val plans: List<UnitPlan>,
        val tfErrors: List<TfError>,
        val tfOptionsToMark: Int,
        val tfTasksToPatch: Int,
        val before: Counts,
        val after: Counts,
        val predictedErrors: List<String>,
        val predictedWarnings: List<String>,
        val readErrors: List<String>,
        val filesChanged: Int,
        val written: Boolean,
    ) {
        val changedUnits: Int get() = plans.count { it.changed }
        val flagged: List<UnitPlan> get() = plans.filter { it.flags.isNotEmpty() }
        val totalChanges: Int get() = changedUnits + tfTasksToPatch

        fun summary(): String = buildString {
            appendLine(if (written) "migrate-steps: WRITTEN ($filesChanged file(s) changed)" else "migrate-steps: dry run, nothing was written ($filesChanged file(s) would change)")
            appendLine("Steps to change: $changedUnits of ${plans.size} in leaf topics; true/false tasks to patch: $tfTasksToPatch ($tfOptionsToMark options)")
            appendLine("Before: $before")
            appendLine("After:  $after")
            appendLine("Final tests: ${before.final} -> ${after.final} (${after.final - before.final} new)")
            val categories = flagged.flatMap { it.flags }.groupingBy { it.category }.eachCount().toSortedMap()
            appendLine("Flagged steps: ${flagged.size}; by category: $categories")
            appendLine("True/false errors: ${tfErrors.size}")
            appendLine("Predicted validator errors after the migration: ${predictedErrors.size}; warnings: ${predictedWarnings.size}")
            if (readErrors.isNotEmpty()) appendLine("Read errors: ${readErrors.size}")
        }

        fun markdown(): String = buildString {
            appendLine("# migrate-steps report")
            appendLine()
            appendLine("Mode: ${if (written) "WRITTEN" else "dry run (nothing written)"}")
            appendLine()
            appendLine("```")
            append(summary())
            appendLine("```")
            appendLine()
            appendLine("## True/false errors (${tfErrors.size})")
            appendLine()
            if (tfErrors.isEmpty()) appendLine("None.") else tfErrors.forEach { appendLine("- task ${it.taskId} (${it.file}): ${it.message}") }
            appendLine()
            appendLine("## Predicted validator errors after the migration (${predictedErrors.size})")
            appendLine()
            if (predictedErrors.isEmpty()) appendLine("None.") else predictedErrors.forEach { appendLine("- $it") }
            appendLine()
            appendLine("## Predicted validator warnings (${predictedWarnings.size})")
            appendLine()
            predictedWarnings.take(50).forEach { appendLine("- $it") }
            if (predictedWarnings.size > 50) appendLine("- ... and ${predictedWarnings.size - 50} more")
            appendLine()
            appendLine("## Flagged steps (${flagged.size})")
            appendLine()
            appendLine("| unit id | file | old title | new group | new title | kind | rule | flag |")
            appendLine("| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |")
            flagged.forEach { appendLine(row(it)) }
            appendLine()
            appendLine("## Notes (not flags)")
            appendLine()
            plans.filter { it.notes.isNotEmpty() }.groupBy { it.notes.first() }.forEach { (note, units) ->
                appendLine("- $note: ${units.size} step(s), for example units ${units.take(5).joinToString { it.id.toString() }}")
            }
            appendLine()
            appendLine("## All steps")
            appendLine()
            appendLine("| unit id | file | old title | new group | new title | kind | rule | flag |")
            appendLine("| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |")
            plans.forEach { appendLine(row(it)) }
        }

        fun csv(): String = buildString {
            appendLine("unit_id,file,published,old_title,old_group,new_group,new_title,old_kind,new_kind,rule,flags")
            plans.forEach {
                appendLine(
                    listOf(
                        it.id.toString(), it.file, it.published.toString(), it.oldTitle, it.oldGroup ?: "", it.newGroup ?: "", it.newTitle,
                        it.oldKind, it.newKind, it.rule, it.flags.joinToString(" | ") { f -> "${f.category}: ${f.message}" },
                    ).joinToString(",") { v -> "\"" + v.replace("\"", "\"\"") + "\"" }
                )
            }
        }

        private fun row(p: UnitPlan): String {
            fun cell(s: String?) = (s ?: "").replace("|", "\\|")
            val kind = if (p.oldKind != p.newKind) "${p.oldKind} -> ${p.newKind}" else p.newKind
            val flags = p.flags.joinToString("; ") { "**${it.category}** ${it.message}" }
            return "| ${p.id} | ${cell(p.file)} | ${cell(p.oldTitle)} | ${cell(p.newGroup)} | ${cell(p.newTitle)} | $kind | ${cell(p.rule)} | ${cell(flags)} |"
        }
    }

    private enum class Type { LESSON, MINI, TOPIC, FINAL }

    private class Step(
        val id: Long, val topicId: Long, val type: Type, val title: String, val group: String?, val sortOrder: Int,
        val published: Boolean, val source: File,
    )

    /** What the steps before a step say: the group of the last lesson and of the last step. */
    private class Context(var lastLessonGroup: String? = null, var previousGroup: String? = null, var lastLessonTitle: String? = null)

    private class Decision(val type: Type, val group: String?, val title: String, val rule: String, val flags: MutableList<Flag> = mutableListOf(), val notes: MutableList<String> = mutableListOf())

    fun run(write: Boolean): Result {
        val loader = ContentLoader(root)
        val content = loader.load()
        val leaves = content.topics.filter { !it.hasChildFolders }.map { it.file.topicId }.toSet()
        val topicTitle = content.topics.associate { it.file.topicId to it.file.title }

        val steps = content.summaries.map { Step(it.learningUnitId, it.topicId, Type.LESSON, it.title, it.group, it.sortOrder, it.isPublished, it.source) } +
            content.practices.map {
                Step(it.file.learningUnitId, it.topicId, Type.valueOf(it.file.practiceKind.let { k -> if (k == "TOPIC" || k == "FINAL") k else "MINI" }),
                    it.file.title, it.file.group, it.file.sortOrder, it.file.isPublished, it.source)
            }

        val plans = mutableListOf<UnitPlan>()
        steps.filter { it.topicId in leaves }.groupBy { it.topicId }.toSortedMap().forEach { (topicId, unsorted) ->
            plans += planLeaf(unsorted.sortedBy { it.sortOrder }, topicTitle[topicId].orEmpty(), loader)
        }

        val tfErrors = mutableListOf<TfError>()
        val tfPatches = mutableMapOf<File, MutableMap<Long, Map<String, Boolean>>>()
        var tfOptions = 0
        for (task in content.tasks.filter { it.entry.format == "TRUE_FALSE" }) {
            val answers = task.entry.options.filter { it.role == "ANSWER" }
            if (answers.isNotEmpty() && answers.all { it.isTrue != null }) continue
            val result = trueFalseMarks(answers)
            if (result.second != null) {
                tfErrors += TfError(task.entry.taskId, loader.relative(task.source), result.second!!)
            } else {
                tfPatches.getOrPut(task.source) { mutableMapOf() }[task.entry.taskId] = result.first
                tfOptions += result.first.size
            }
        }

        val after = applyTo(content, plans, tfPatches)
        val validator = ContentValidator(loader::relative)
        val errors = validator.validate(after)
        // what the validator would still say about a step shows up as a flag on that step
        val unitOfError = Regex("""unit (\d+)""")
        val withValidator = plans.map { p ->
            val own = errors.filter { e -> unitOfError.find(e)?.groupValues?.get(1)?.toLongOrNull() == p.id }
            if (own.isEmpty()) p else p.copy(flags = p.flags + own.map { Flag("VALIDATOR", it.substringAfter(": unit ${p.id}: ", it.substringAfter(": "))) })
        }
        val before = counts(content)

        // text patches, per file
        val unitPatches = plans.filter { it.changed }.associateBy { it.id }
        val changedFiles = mutableMapOf<File, String>()
        for (s in content.summaries) unitPatches[s.learningUnitId]?.let { p ->
            changedFiles[s.source] = patchMarkdown(s.source.readText(), p.newTitle, p.newGroup)
        }
        for (u in content.practices) unitPatches[u.file.learningUnitId]?.let { p ->
            changedFiles[u.source] = patchPracticeJson(u.source.readText(), p.newTitle, p.newGroup, p.newKind)
        }
        for ((file, marks) in tfPatches) changedFiles[file] = patchTasks(file.readText(), marks)
        val reallyChanged = changedFiles.filter { (file, text) -> file.readText() != text }
        if (write) reallyChanged.forEach { (file, text) -> file.writeText(text) }

        return Result(
            plans = withValidator,
            tfErrors = tfErrors,
            tfOptionsToMark = tfOptions,
            tfTasksToPatch = tfPatches.values.sumOf { it.size },
            before = before,
            after = counts(after),
            predictedErrors = errors,
            predictedWarnings = validator.warnings,
            readErrors = content.readErrors,
            filesChanged = reallyChanged.size,
            written = write,
        )
    }

    // ---- planning ------------------------------------------------------------------------------------------------

    private fun planLeaf(steps: List<Step>, topicTitle: String, loader: ContentLoader): List<UnitPlan> {
        val published = Context()
        val all = Context()
        val result = mutableListOf<UnitPlan>()
        for (s in steps) {
            val ctx = if (s.published) published else all
            val decided = decide(s, ctx, topicTitle)
            val o = overrides[s.id]
            // an override of the owner replaces the group and/or the title, and clears the flags of the step
            val decision = if (o == null) decided else Decision(
                decided.type, if (o.hasGroup) o.group else decided.group, o.title ?: decided.title, "override (${decided.rule})", mutableListOf(), decided.notes,
            )
            result += plan(s, loader, decision)
            update(published, all, s, decision.type, decision.group, decision.title)
        }

        // a step that could not be split sits in a topic whose other steps have a group
        if (result.any { it.newGroup != null }) {
            result.indices.forEach { i ->
                val p = result[i]
                if (p.newGroup == null && p.newKind != "FINAL" && !p.rule.startsWith("override")) {
                    result[i] = p.copy(flags = p.flags + Flag("NO-SEPARATOR", "the title has no \" · \", so there is no group to take from it, but other steps of this topic have one; decide with --overrides (id -> {\"group\": ..., \"title\": ...})"))
                }
            }
        }

        // the old position rule against the type word
        val publishedPlans = result.filter { it.published }
        val ordered = steps.filter { it.published }
        val positional = ordered.lastOrNull()?.takeIf { it.type == Type.TOPIC && ordered.count { x -> x.type == Type.TOPIC } >= 2 }?.id
        val byWord = publishedPlans.filter { it.newKind == "FINAL" && it.oldKind != "FINAL" }.map { it.id }.toSet()
        for (i in result.indices) {
            val p = result[i]
            if (!p.published) continue
            if (p.id == positional && p.id !in byWord && p.oldKind != "FINAL") {
                result[i] = p.copy(flags = p.flags + Flag("FINAL-CROSSCHECK", "the old position rule shows this step as the final test of the topic, but its title does not say \"Záró teszt\""))
            } else if (p.id in byWord && p.id != positional) {
                result[i] = p.copy(flags = p.flags + Flag("FINAL-CROSSCHECK", "the title says \"Záró teszt\" but the old position rule did not show this step as a final test (not the last step, or fewer than two block tests)"))
            }
        }
        return result
    }

    private fun update(published: Context, all: Context, s: Step, type: Type, group: String?, title: String) {
        val contexts = if (s.published) listOf(published, all) else listOf(all)
        for (c in contexts) {
            when (type) {
                Type.LESSON -> { c.lastLessonGroup = group; c.previousGroup = group; c.lastLessonTitle = title }
                Type.MINI, Type.TOPIC -> c.previousGroup = group
                Type.FINAL -> Unit
            }
        }
    }

    private fun plan(s: Step, loader: ContentLoader, d: Decision) = UnitPlan(
        id = s.id,
        file = loader.relative(s.source),
        published = s.published,
        oldTitle = s.title,
        oldGroup = s.group,
        oldKind = s.type.practiceName(),
        newTitle = d.title,
        newGroup = d.group,
        newKind = d.type.practiceName(),
        rule = d.rule,
        flags = d.flags.toList(),
        notes = (d.notes + if (WEAK_TITLE.matches(d.title)) listOf("weak title (only a part number)") else emptyList()).toList(),
    )

    private fun Type.practiceName() = when (this) { Type.LESSON -> "SUMMARY"; Type.MINI -> "MINI"; Type.TOPIC -> "TOPIC"; Type.FINAL -> "FINAL" }

    /** The decision for one step by the rules in the class comment. A step that is done or cannot be split stays as it is. */
    private fun decide(s: Step, ctx: Context, topicTitle: String): Decision {
        val keep = { rule: String -> Decision(s.type, s.group, s.title, rule) }
        if (s.type == Type.FINAL) return keep("already a final test")
        val at = s.title.indexOf(SEP)
        if (at < 0) return keep(if (s.group != null) "already migrated" else "no separator")
        val prefix = s.title.substring(0, at).trim()
        val remainder = s.title.substring(at + SEP.length).trim()
        val flags = mutableListOf<Flag>()
        if (s.title.indexOf(SEP, at + SEP.length) >= 0) flags += Flag("SEVERAL-SEPARATORS", "the title has more than one \" · \"; the text after the first one is used as the title")
        if (s.group != null) flags += Flag("HAD-GROUP", "the step has a group (${s.group}) and a \" · \" in the title; the title's prefix replaces it")
        if (prefix.isEmpty() || remainder.isEmpty()) return keep("empty part").also { it.flags += Flag("UNKNOWN-PATTERN", "an empty part before or after \" · \"") }

        return when (s.type) {
            Type.LESSON -> Decision(Type.LESSON, prefix, remainder, "1 lesson", flags)
            Type.MINI -> {
                val m = MINI_REMAINDER.matchEntire(remainder)
                val captured = m?.groupValues?.getOrNull(1)?.trim().orEmpty()
                when {
                    m != null && captured.isNotEmpty() -> {
                        if (ctx.lastLessonGroup != null && prefix != ctx.lastLessonGroup) {
                            flags += Flag("MINI-GROUP", "the prefix \"$prefix\" is not the group of the previous lesson (\"${ctx.lastLessonGroup}\"); the group \"$prefix\" is used, so check that the groups stay in one run")
                        }
                        val capitalised = captured.replaceFirstChar { it.uppercase() }
                        // a title that is only a part number ("1. rész") says nothing: the mini test takes the title of its lesson
                        val weak = WEAK_TITLE.matches(capitalised) && ctx.lastLessonTitle != null
                        Decision(Type.MINI, prefix, if (weak) ctx.lastLessonTitle!! else capitalised, if (weak) "2 mini test (title of its lesson)" else "2 mini test", flags)
                    }
                    m != null || remainder.equals("Gyakorlás", ignoreCase = true) -> {
                        if (ctx.lastLessonGroup == null) flags += Flag("NO-PREVIOUS", "there is no lesson before this step to take the group from")
                        Decision(Type.MINI, ctx.lastLessonGroup, prefix, "3 practice", flags)
                    }
                    else -> Decision(Type.MINI, s.group, s.title, "unknown pattern", flags).also { it.flags += Flag("UNKNOWN-PATTERN", "the text after \" · \" (\"$remainder\") is neither \"Mini teszt: ...\" nor \"Gyakorlás\"") }
                }
            }
            Type.TOPIC -> when {
                FINAL_REMAINDER.matches(remainder) -> Decision(Type.FINAL, null, prefix.ifEmpty { topicTitle }, "5 final test", flags)
                BLOCK_REMAINDER.matches(remainder) -> {
                    val group = ctx.previousGroup
                    if (group == null) flags += Flag("NO-PREVIOUS", "there is no step before this block test to take the group from")
                    // the title of a block test is the name of the group it closes (the old prefix only when there is no group)
                    Decision(Type.TOPIC, group, group ?: prefix, "4 block test", flags)
                }
                else -> Decision(Type.TOPIC, s.group, s.title, "unknown pattern", flags).also { it.flags += Flag("UNKNOWN-PATTERN", "the text after \" · \" (\"$remainder\") is not a block test or final test name") }
            }
            Type.FINAL -> keep("already a final test")
        }
    }

    // ---- true/false ------------------------------------------------------------------------------------------------

    /** `is_true` per ANSWER option label, or an error text. */
    private fun trueFalseMarks(answers: List<OptionEntry>): Pair<Map<String, Boolean>, String?> {
        if (answers.size != 2) return emptyMap<String, Boolean>() to "a TRUE_FALSE task has ${answers.size} ANSWER options, expected two"
        val marks = mutableMapOf<String, Boolean>()
        for (o in answers) {
            val byLabel = when (o.label) { "I" -> true; "H" -> false; else -> null }
            val word = o.text.trim().trimEnd('.', '!').lowercase()
            val byText = when (word) { "igaz" -> true; "hamis" -> false; else -> null }
            val value = when {
                byLabel != null && byText != null && byLabel != byText -> return emptyMap<String, Boolean>() to "option '${o.label}' (\"${o.text}\"): the label and the text disagree"
                byLabel != null -> byLabel
                byText != null -> byText
                else -> return emptyMap<String, Boolean>() to "option '${o.label}' (\"${o.text}\") is not recognised as true or false"
            }
            marks[o.label] = value
        }
        if (marks.values.count { it } != 1) return emptyMap<String, Boolean>() to "the two options are not one true and one false (${marks})"
        return marks to null
    }

    // ---- the migrated model, for the counts and the validator --------------------------------------------------------

    private fun applyTo(content: ContentSet, plans: List<UnitPlan>, tf: Map<File, Map<Long, Map<String, Boolean>>>): ContentSet {
        val byId = plans.associateBy { it.id }
        return content.copy(
            summaries = content.summaries.map { s -> byId[s.learningUnitId]?.let { s.copy(title = it.newTitle, group = it.newGroup) } ?: s },
            practices = content.practices.map { p ->
                byId[p.file.learningUnitId]?.let { p.copy(file = p.file.copy(title = it.newTitle, group = it.newGroup, practiceKind = it.newKind)) } ?: p
            },
            tasks = content.tasks.map { t ->
                val marks = tf[t.source]?.get(t.entry.taskId) ?: return@map t
                t.copy(entry = t.entry.copy(options = t.entry.options.map { o -> if (o.role == "ANSWER" && o.label in marks) o.copy(isTrue = marks.getValue(o.label)) else o }))
            },
        )
    }

    private fun counts(c: ContentSet): Counts {
        val titles = c.summaries.map { it.title } + c.practices.map { it.file.title }
        val kinds = c.practices.groupingBy { it.file.practiceKind }.eachCount()
        return Counts(
            lessons = c.summaries.size,
            mini = kinds["MINI"] ?: 0,
            topic = kinds["TOPIC"] ?: 0,
            final = kinds["FINAL"] ?: 0,
            withGroup = c.summaries.count { it.group != null } + c.practices.count { it.file.group != null },
            titlesWithSeparatorOrTypeWord = titles.count { it.contains(SEP) || ContentValidator.STEP_TYPE_PREFIX.containsMatchIn(it.trim()) },
            tfOptionsMarked = c.tasks.sumOf { t -> t.entry.options.count { it.isTrue != null } },
        )
    }

    companion object {
        private const val SEP = ContentValidator.STEP_GROUP_SEPARATOR
        private val MINI_REMAINDER = Regex("""(?iu)mini\s*teszt(?:\s*[:\-–]\s*(.*))?""")
        private val BLOCK_REMAINDER = Regex("""(?iu)(?:blokk[-\s]?teszt|összefoglaló\s+teszt)(?:\s*\(.*\))?""")
        private val FINAL_REMAINDER = Regex("""(?iu)záró\s+teszt(?:\s*\(.*\))?""")
        private val WEAK_TITLE = Regex("""(?iu)\d+\.\s*rész""")

        fun parseOverrides(text: String): Map<Long, StepOverride> {
            val obj = Json.parseToJsonElement(text).jsonObject
            return obj.entries.associate { (id, value) ->
                val o: JsonObject = value.jsonObject
                fun str(key: String): String? = (o[key] as? JsonPrimitive)?.takeIf { it !is JsonNull }?.content
                id.toLong() to StepOverride(hasGroup = "group" in o, group = str("group"), title = str("title"))
            }
        }

        // ---- text patches (they keep the formatting of the file) --------------------------------------------------------

        private val MD_TITLE = Regex("""^title(\s*):(\s*)(.*?)(\r?)$""")
        private val MD_GROUP = Regex("""^group\s*:""")
        private val JSON_STRING_LINE = Regex("""^(\s*)"(title|group|text)"(\s*):(\s*)"((?:[^"\\]|\\.)*)"(,?)(\r?)$""")
        private val JSON_KIND = Regex(""""practice_kind"(\s*):(\s*)"(TOPIC|MINI|FINAL)"""")

        private fun jsonString(s: String) = "\"" + s.replace("\\", "\\\\").replace("\"", "\\\"") + "\""

        fun patchMarkdown(text: String, title: String, group: String?): String {
            val lines = text.split("\n").toMutableList()
            if (lines.firstOrNull()?.trimEnd('\r') != "---") return text
            val end = (1 until lines.size).firstOrNull { lines[it].trimEnd('\r') == "---" } ?: return text
            val titleAt = (1 until end).firstOrNull { MD_TITLE.matches(lines[it]) } ?: return text
            val m = MD_TITLE.matchEntire(lines[titleAt])!!
            val quoted = m.groupValues[3].length >= 2 && m.groupValues[3].startsWith("\"") && m.groupValues[3].endsWith("\"")
            val value = if (quoted) "\"$title\"" else title
            val cr = m.groupValues[4]
            lines[titleAt] = "title${m.groupValues[1]}:${m.groupValues[2]}$value$cr"
            val groupAt = (1 until end).firstOrNull { MD_GROUP.containsMatchIn(lines[it]) }
            if (group != null) {
                val groupLine = "group: ${if (quoted) "\"$group\"" else group}$cr"
                if (groupAt != null) lines[groupAt] = groupLine else lines.add(titleAt + 1, groupLine)
            }
            return lines.joinToString("\n")
        }

        fun patchPracticeJson(text: String, title: String, group: String?, kind: String): String {
            val lines = text.split("\n").toMutableList()
            val titleAt = lines.indexOfFirst { JSON_STRING_LINE.matchEntire(it)?.groupValues?.get(2) == "title" }
            if (titleAt < 0) return text
            val m = JSON_STRING_LINE.matchEntire(lines[titleAt])!!
            val (indent, beforeColon, afterColon, comma, cr) = listOf(1, 3, 4, 6, 7).map { m.groupValues[it] }
            lines[titleAt] = "$indent\"title\"$beforeColon:$afterColon${jsonString(title)}$comma$cr"
            val groupAt = lines.indexOfFirst { JSON_STRING_LINE.matchEntire(it)?.groupValues?.get(2) == "group" }
            if (group != null) {
                val groupLine = "$indent\"group\"$beforeColon:$afterColon${jsonString(group)},$cr"
                if (groupAt >= 0) lines[groupAt] = groupLine else lines.add(titleAt + 1, groupLine)
            }
            val kindAt = lines.indexOfFirst { JSON_KIND.containsMatchIn(it) }
            if (kindAt >= 0) lines[kindAt] = JSON_KIND.replace(lines[kindAt]) { k -> "\"practice_kind\"${k.groupValues[1]}:${k.groupValues[2]}\"$kind\"" }
            return lines.joinToString("\n")
        }

        private val TASK_ID = Regex("""^\s*"task_id"\s*:\s*(\d+)""")
        private val OPTIONS_START = Regex("""^(\s*)"options"\s*:\s*\[\s*$""")
        private val LABEL = Regex(""""label"\s*:\s*"((?:[^"\\]|\\.)*)"""")
        private val INLINE_OPTION = Regex("""^(.*\{[^{}]*"label"\s*:\s*"((?:[^"\\]|\\.)*)"[^{}]*?)(\s*\})(.*)$""")

        /** Adds `"is_true"` to the options of the TRUE_FALSE tasks in [marks] (task id -> label -> value). */
        fun patchTasks(text: String, marks: Map<Long, Map<String, Boolean>>): String {
            val lines = text.split("\n")
            val out = mutableListOf<String>()
            var task: Long? = null
            var optionsIndent = -1
            var label: String? = null
            for (line in lines) {
                TASK_ID.find(line)?.let { task = it.groupValues[1].toLong() }
                val current = task?.let { marks[it] }
                if (optionsIndent < 0) {
                    if (current != null && OPTIONS_START.matches(line.trimEnd('\r'))) {
                        optionsIndent = OPTIONS_START.matchEntire(line.trimEnd('\r'))!!.groupValues[1].length
                        label = null
                    }
                    out += line
                    continue
                }
                // inside the options of a task that is patched
                val trimmed = line.trimEnd('\r')
                if (trimmed.trimStart().startsWith("]") && trimmed.length - trimmed.trimStart().length == optionsIndent) {
                    optionsIndent = -1
                    out += line
                    continue
                }
                if (current != null && "is_true" !in line) {
                    val inline = INLINE_OPTION.matchEntire(line)
                    if (inline != null && current.containsKey(inline.groupValues[2])) {
                        out += "${inline.groupValues[1]}, \"is_true\": ${current.getValue(inline.groupValues[2])}${inline.groupValues[3]}${inline.groupValues[4]}"
                        continue
                    }
                }
                LABEL.find(line)?.let { label = it.groupValues[1] }
                val m = JSON_STRING_LINE.matchEntire(line)
                val value = label?.let { current?.get(it) }
                if (m != null && m.groupValues[2] == "text" && value != null && current != null) {
                    val (indent, beforeColon, afterColon) = Triple(m.groupValues[1], m.groupValues[3], m.groupValues[4])
                    val cr = m.groupValues[7]
                    val hasMore = m.groupValues[6] == ","
                    // a following "is_true" line already in the option means it was patched before
                    out += if (hasMore) line else line.trimEnd('\r') + "," + cr
                    out += "$indent\"is_true\"$beforeColon:$afterColon$value${if (hasMore) "," else ""}$cr"
                    label = null
                    continue
                }
                out += line
            }
            return out.joinToString("\n")
        }
    }
}
