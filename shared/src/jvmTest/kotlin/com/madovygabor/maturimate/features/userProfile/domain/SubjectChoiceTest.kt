package com.madovygabor.maturimate.features.userProfile.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SubjectChoiceTest {

    private fun ids(items: List<SubjectItem>) = items.map { it.subject }

    @Test
    fun aStudentSeesTheSubjectsOfTheSchoolWithOneEnglishCardAndTheCompulsoryOnesLocked() {
        val items = SubjectChoice.items(UserRole.STUDENT, TeachingLanguage.HU, emptyList())

        assertEquals(
            listOf(CatalogSubject.HUNGARIAN, CatalogSubject.SLOVAK_HU, CatalogSubject.ENGLISH_B1, CatalogSubject.MATHEMATICS),
            ids(items),
        )
        assertEquals(listOf(true, true, true, false), items.map { it.locked })
        assertEquals(listOf(true, true, true, false), items.map { it.selected })
        assertEquals(listOf(false, false, true, false), items.map { it.asksLevel })
    }

    @Test
    fun aTeacherSeesEverySubjectTheOwnSchoolsFirstWithNothingLockedAndNoLevelQuestion() {
        val items = SubjectChoice.items(UserRole.TEACHER, TeachingLanguage.SK, emptyList())

        assertEquals(CatalogSubject.entries.toSet(), ids(items).toSet())
        assertEquals(CatalogSubject.SLOVAK, items.first().subject)
        assertTrue(CatalogSubject.ENGLISH_B2 in ids(items))
        assertTrue(items.none { it.locked || it.asksLevel || it.selected })
    }

    @Test
    fun aTeacherKeepsWhatWasSavedAndHasNoLevel() {
        val saved = listOf(UserSubject(CatalogSubject.ENGLISH_B2.id, false), UserSubject(CatalogSubject.MATHEMATICS.id, false))

        val items = SubjectChoice.items(UserRole.TEACHER, TeachingLanguage.HU, saved)

        assertEquals(setOf(CatalogSubject.ENGLISH_B2, CatalogSubject.MATHEMATICS), items.filter { it.selected }.map { it.subject }.toSet())
        assertNull(SubjectChoice.savedLevel(UserRole.TEACHER, saved))
    }

    @Test
    fun theSavedEnglishLevelSelectsTheEnglishCardAndComesBackAsTheLevel() {
        val saved = listOf(UserSubject(CatalogSubject.ENGLISH_B2.id, true))

        val items = SubjectChoice.items(UserRole.LEARNER, TeachingLanguage.SK, saved)

        assertTrue(items.single { it.asksLevel }.selected)
        assertEquals(LevelChoice.B2, SubjectChoice.savedLevel(UserRole.LEARNER, saved))
        assertNull(SubjectChoice.savedLevel(UserRole.LEARNER, emptyList()))
    }

    @Test
    fun theSelectionIsValidOnlyWithASubjectAndTheLevelWhenEnglishAsksForIt() {
        val english = SubjectItem(CatalogSubject.ENGLISH_B1, selected = true, locked = false, asksLevel = true)
        val maths = SubjectItem(CatalogSubject.MATHEMATICS, selected = true, locked = false)

        assertFalse(SubjectChoice.isValid(emptyList(), LevelChoice.B1))
        assertFalse(SubjectChoice.isValid(listOf(maths.copy(selected = false)), null))
        assertTrue(SubjectChoice.isValid(listOf(maths), null))
        assertFalse(SubjectChoice.isValid(listOf(english, maths), null))
        assertTrue(SubjectChoice.isValid(listOf(english, maths), LevelChoice.UNKNOWN))
        // English not selected: no level needed
        assertTrue(SubjectChoice.isValid(listOf(english.copy(selected = false), maths), null))
        assertTrue(SubjectChoice.needsLevel(listOf(english)))
        assertFalse(SubjectChoice.needsLevel(listOf(english.copy(selected = false))))
    }

    @Test
    fun anUnknownLevelIsSavedAsB1AndTheEnglishCardBecomesTheSubjectOfTheLevel() {
        val items = SubjectChoice.items(UserRole.STUDENT, TeachingLanguage.SK, emptyList())

        assertEquals(SubjectLevel.B1, SubjectChoice.resolvedLevel(LevelChoice.UNKNOWN))
        assertEquals(SubjectLevel.B1, SubjectChoice.resolvedLevel(null))
        assertEquals(SubjectLevel.B2, SubjectChoice.resolvedLevel(LevelChoice.B2))
        assertEquals(
            listOf(UserSubject(2, true), UserSubject(3, true)),
            SubjectChoice.toUserSubjects(items, LevelChoice.UNKNOWN),
        )
        assertEquals(
            listOf(UserSubject(2, true), UserSubject(6, true)),
            SubjectChoice.toUserSubjects(items, LevelChoice.B2),
        )
    }

    @Test
    fun aTeacherSavesTheChosenSubjectsAsTheyAre() {
        val items = SubjectChoice.items(UserRole.TEACHER, TeachingLanguage.HU, emptyList())
            .map { if (it.subject == CatalogSubject.ENGLISH_B2) it.copy(selected = true) else it }

        assertEquals(listOf(UserSubject(6, false)), SubjectChoice.toUserSubjects(items, null))
    }
}
