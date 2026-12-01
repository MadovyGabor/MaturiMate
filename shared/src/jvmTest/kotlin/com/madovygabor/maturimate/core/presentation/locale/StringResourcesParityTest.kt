package com.madovygabor.maturimate.core.presentation.locale

import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class StringResourcesParityTest {

    private val skFile = File("src/commonMain/composeResources/values/string.xml")
    private val huFile = File("src/commonMain/composeResources/values-hu/string.xml")

    @Test
    fun slovakAndHungarianResourcesHaveExactKeyParity() {
        val sk = parseResources(skFile)
        val hu = parseResources(huFile)

        assertEquals(sk.strings.keys, hu.strings.keys, "String keys differ between values and values-hu")
        assertEquals(sk.plurals, hu.plurals, "Plural keys differ between values and values-hu")
        assertEquals(sk.arrays, hu.arrays, "String-array keys differ between values and values-hu")
    }

    @Test
    fun neitherResourceFileHasDuplicateKeysOrBlankStrings() {
        for ((label, file) in listOf("values" to skFile, "values-hu" to huFile)) {
            val parsed = parseResources(file)
            assertTrue(parsed.duplicates.isEmpty(), "Duplicate keys in $label: ${parsed.duplicates}")
            val blankKeys = parsed.strings.filterValues { it.isBlank() }.keys
            assertTrue(blankKeys.isEmpty(), "Blank strings in $label: $blankKeys")
        }
    }

    @Test
    fun batchOneLearningAndTestKeysExistInBothLanguages() {
        val required = setOf(
            "learning_step_locked",
            "learning_parts_hint",
            "learning_topics_empty",
            "learning_path_empty",
            "lesson_page_meta",
            "test_save_error",
            "test_state_correct",
            "test_state_wrong",
            "test_state_empty",
            "test_result_expanded",
            "test_result_collapsed",
        )
        val sk = parseResources(skFile).strings.keys
        val hu = parseResources(huFile).strings.keys

        assertTrue(sk.containsAll(required), "Missing Batch 1 keys in values: ${required - sk}")
        assertTrue(hu.containsAll(required), "Missing Batch 1 keys in values-hu: ${required - hu}")
    }

    private data class ParsedResources(
        val strings: Map<String, String>,
        val plurals: Set<String>,
        val arrays: Set<String>,
        val duplicates: List<String>,
    )

    private fun parseResources(file: File): ParsedResources {
        assertTrue(file.exists(), "Missing resource file: ${file.absolutePath}")
        val doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file)
        val children = doc.documentElement.childNodes
        val strings = linkedMapOf<String, String>()
        val plurals = linkedSetOf<String>()
        val arrays = linkedSetOf<String>()
        val duplicates = mutableListOf<String>()

        for (i in 0 until children.length) {
            val node = children.item(i) as? Element ?: continue
            val name = node.getAttribute("name")
            when (node.tagName) {
                "string" -> {
                    if (name in strings) duplicates += "string:$name"
                    strings[name] = node.textContent
                }
                "plurals" -> {
                    if (!plurals.add(name)) duplicates += "plurals:$name"
                }
                "string-array" -> {
                    if (!arrays.add(name)) duplicates += "string-array:$name"
                }
            }
        }
        return ParsedResources(strings, plurals, arrays, duplicates)
    }
}
