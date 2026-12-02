package com.madovygabor.maturimate.features.learning.domain

/**
 * Normalizes Hungarian and Slovak text for accent-insensitive answer checking and topic/tag search:
 * trims outer whitespace, collapses internal whitespace, composes NFD combining marks into NFC,
 * and folds HU/SK diacritics to ASCII base characters.
 */
internal fun normalizeWhitespace(text: String): String =
    text.trim().replace(Regex("""\s+"""), " ")

internal fun composeNfc(text: String): String {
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

internal fun foldAccents(text: String): String = buildString(text.length) {
    for (ch in text) {
        if (ch in '\u0300'..'\u036F') continue
        append(ACCENT_FOLD[ch] ?: ch)
    }
}

internal fun normalizeForSearch(text: String): String =
    foldAccents(composeNfc(normalizeWhitespace(text))).lowercase()

/**
 * Finds the first character range in [text] whose accent-folded, whitespace-collapsed, lowercased
 * representation matches [query], or `null` if [query] is blank or not found.
 */
internal fun findNormalizedMatchRange(text: String, query: String): IntRange? {
    val needle = normalizeForSearch(query)
    if (needle.isEmpty()) return null

    val normalized = StringBuilder(text.length)
    val starts = mutableListOf<Int>()
    val ends = mutableListOf<Int>()
    var inWhitespace = false

    for (i in text.indices) {
        val ch = text[i]
        if (ch.isWhitespace()) {
            if (normalized.isEmpty()) continue
            if (!inWhitespace) {
                normalized.append(' ')
                starts.add(i)
                ends.add(i + 1)
                inWhitespace = true
            } else {
                ends[ends.lastIndex] = i + 1
            }
            continue
        }
        inWhitespace = false
        if (ch in '\u0300'..'\u036F') {
            if (ends.isNotEmpty()) {
                ends[ends.lastIndex] = i + 1
            }
            continue
        }
        normalized.append((ACCENT_FOLD[ch] ?: ch).lowercaseChar())
        starts.add(i)
        ends.add(i + 1)
    }

    if (normalized.isNotEmpty() && normalized[normalized.lastIndex] == ' ') {
        normalized.deleteAt(normalized.lastIndex)
        starts.removeAt(starts.lastIndex)
        ends.removeAt(ends.lastIndex)
    }

    val idx = normalized.indexOf(needle)
    if (idx < 0) return null
    return starts[idx] until ends[idx + needle.length - 1]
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
