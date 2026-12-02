package com.madovygabor.maturimate.features.learning.domain

import com.madovygabor.maturimate.features.learning.domain.model.AnswerMode
import com.madovygabor.maturimate.features.learning.domain.model.Task

/** What the student answered, per answer slot (a slot is a key of the task: a gap, a pair, a position). */
sealed interface Answer {
    /** The label of the chosen `ANSWER` option for each slot; for the choice formats. */
    data class Choice(val labels: Map<Int, String>) : Answer

    /** The typed text for each slot; for the typed formats. */
    data class Typed(val texts: Map<Int, String>) : Answer
}

/** Whether the answer is right: [slots] says it for every slot, [correct] is true when all of them are. */
data class AnswerResult(val slots: Map<Int, Boolean>) {
    val correct: Boolean get() = slots.isNotEmpty() && slots.values.all { it }
}

/** The first letter and the length of the answer, for the hint of a typed task. */
data class AnswerHint(val firstLetter: Char, val length: Int)

/**
 * Decides whether an answer is right. It works for every task format:
 *
 * * Choice formats (multiple choice, true or false, matching, ordering, gaps from a list): the slot is
 *   right when the chosen option is the one of the key.
 * * Typed formats (short answer, typed gaps): the slot is right when the text equals an accepted answer.
 *   Spaces at the ends and doubled spaces do not count, and so does the case (unless the accepted answer is
 *   case sensitive). Accents are ignored by default so a missing accent is accepted, unless the task has
 *   `isStrict = true` (e.g. spelling tasks), in which case accents must match too.
 *
 * An answer of the wrong kind, or a slot left empty, is wrong.
 */
object AnswerChecker {

    fun check(task: Task, answer: Answer): AnswerResult = when (task.format.answerMode) {
        AnswerMode.CHOICE -> {
            val labels = (answer as? Answer.Choice)?.labels.orEmpty()
            AnswerResult(task.key.associate { key -> key.slot to (labels[key.slot] == key.optionLabel) })
        }
        AnswerMode.TEXT -> {
            val texts = (answer as? Answer.Typed)?.texts.orEmpty()
            val slots = task.acceptedAnswers.map { it.slot }.distinct().sorted()
            AnswerResult(slots.associateWith { slot ->
                val typed = canonical(texts[slot].orEmpty(), task.isStrict)
                typed.isNotEmpty() && task.acceptedAnswers.any {
                    it.slot == slot && typed.equals(canonical(it.text, task.isStrict), ignoreCase = !it.caseSensitive)
                }
            })
        }
    }

    /**
     * The slots of a task, in order: the keys of a choice task, the gaps that have an accepted answer for a typed
     * one. A task is answered when every slot is.
     */
    fun slots(task: Task): List<Int> = when (task.format.answerMode) {
        AnswerMode.CHOICE -> task.key.map { it.slot }.distinct().sorted()
        AnswerMode.TEXT -> task.acceptedAnswers.map { it.slot }.distinct().sorted()
    }

    /** The first letter and the length of the first accepted answer of [slot]; null when there is none. */
    fun hint(task: Task, slot: Int = 1): AnswerHint? =
        task.acceptedAnswers.firstOrNull { it.slot == slot }?.text?.let { normalize(it) }
            ?.takeIf { it.isNotEmpty() }
            ?.let { AnswerHint(it.first(), it.length) }

    private fun normalize(text: String): String = text.trim().replace(Regex("""\s+"""), " ")

    private fun canonical(text: String, strict: Boolean): String {
        val clean = composeNfc(normalize(text))
        return if (strict) clean else foldAccents(clean)
    }

    private fun composeNfc(text: String): String {
        val out = StringBuilder(text.length)
        for (ch in text) {
            if (out.isNotEmpty()) {
                val composed = COMBINED[out[out.lastIndex] to ch]
                if (composed != null) {
                    out[out.lastIndex] = composed
                    continue
                }
            }
            out.append(ch)
        }
        return out.toString()
    }

    private fun foldAccents(text: String): String = buildString(text.length) {
        for (ch in text) {
            if (ch in '\u0300'..'\u036F') continue
            append(ACCENT_FOLD[ch] ?: ch)
        }
    }

    private val COMBINED = mapOf(
        ('a' to '\u0301') to 'á', ('A' to '\u0301') to 'Á',
        ('a' to '\u0308') to 'ä', ('A' to '\u0308') to 'Ä',
        ('e' to '\u0301') to 'é', ('E' to '\u0301') to 'É',
        ('e' to '\u030C') to 'ě', ('E' to '\u030C') to 'Ě',
        ('i' to '\u0301') to 'í', ('I' to '\u0301') to 'Í',
        ('o' to '\u0301') to 'ó', ('O' to '\u0301') to 'Ó',
        ('o' to '\u0302') to 'ô', ('O' to '\u0302') to 'Ô',
        ('o' to '\u0308') to 'ö', ('O' to '\u0308') to 'Ö',
        ('o' to '\u030B') to 'ő', ('O' to '\u030B') to 'Ő',
        ('u' to '\u0301') to 'ú', ('U' to '\u0301') to 'Ú',
        ('u' to '\u0308') to 'ü', ('U' to '\u0308') to 'Ü',
        ('u' to '\u030B') to 'ű', ('U' to '\u030B') to 'Ű',
        ('y' to '\u0301') to 'ý', ('Y' to '\u0301') to 'Ý',
        ('c' to '\u030C') to 'č', ('C' to '\u030C') to 'Č',
        ('d' to '\u030C') to 'ď', ('D' to '\u030C') to 'Ď',
        ('l' to '\u0301') to 'ĺ', ('L' to '\u0301') to 'Ĺ',
        ('l' to '\u030C') to 'ľ', ('L' to '\u030C') to 'Ľ',
        ('n' to '\u030C') to 'ň', ('N' to '\u030C') to 'Ň',
        ('r' to '\u0301') to 'ŕ', ('R' to '\u0301') to 'Ŕ',
        ('r' to '\u030C') to 'ř', ('R' to '\u030C') to 'Ř',
        ('s' to '\u030C') to 'š', ('S' to '\u030C') to 'Š',
        ('t' to '\u030C') to 'ť', ('T' to '\u030C') to 'Ť',
        ('z' to '\u030C') to 'ž', ('Z' to '\u030C') to 'Ž',
    )

    private val ACCENT_FOLD = mapOf(
        'á' to 'a', 'Á' to 'A', 'ä' to 'a', 'Ä' to 'A',
        'é' to 'e', 'É' to 'E', 'ě' to 'e', 'Ě' to 'E',
        'í' to 'i', 'Í' to 'I',
        'ó' to 'o', 'Ó' to 'O', 'ö' to 'o', 'Ö' to 'O', 'ő' to 'o', 'Ő' to 'O', 'ô' to 'o', 'Ô' to 'O',
        'ú' to 'u', 'Ú' to 'U', 'ü' to 'u', 'Ü' to 'U', 'ű' to 'u', 'Ű' to 'U',
        'ý' to 'y', 'Ý' to 'Y',
        'č' to 'c', 'Č' to 'C',
        'ď' to 'd', 'Ď' to 'D',
        'ĺ' to 'l', 'Ĺ' to 'L', 'ľ' to 'l', 'Ľ' to 'L',
        'ň' to 'n', 'Ň' to 'N',
        'ŕ' to 'r', 'Ŕ' to 'R', 'ř' to 'r', 'Ř' to 'R',
        'š' to 's', 'Š' to 'S',
        'ť' to 't', 'Ť' to 'T',
        'ž' to 'z', 'Ž' to 'Z',
    )
}
