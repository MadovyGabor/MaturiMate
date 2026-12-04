package com.madovygabor.maturimate.features.userProfile.domain

/** The English level answer; "I don't know yet" is saved as B1. */
enum class LevelChoice { B1, B2, UNKNOWN }

/** One row of the subject list. */
data class SubjectItem(
    val subject: CatalogSubject,
    val selected: Boolean,
    /** Compulsory for a student: preselected and cannot be removed. */
    val locked: Boolean,
    /** English shown once, with the level question; the level decides which English subject is saved. */
    val asksLevel: Boolean = false,
)

/**
 * The rules of the subject choice, shared by the onboarding and the settings (docs/onboarding/README.md, section 3):
 *
 * * A teacher sees the subjects of both school languages and picks which ones they teach, English B1 and B2 as two
 *   subjects, without a level question.
 * * Everyone else sees the subjects of the school, with one English card that asks for the level.
 * * The compulsory subjects are preselected and locked for a student.
 * * "I don't know yet" is saved as B1.
 */
object SubjectChoice {
    /** The rows to show, with what is [saved] already selected; [language] is the teaching language of the school. */
    fun items(role: UserRole?, language: TeachingLanguage?, saved: List<UserSubject>): List<SubjectItem> {
        val savedSubjects = saved.mapNotNull { CatalogSubject.byId(it.subjectId) }
        val offered = CatalogSubject.offeredTo(role, language)
        // everyone but a teacher sees one English card, with the level question
        val shown = if (role == UserRole.TEACHER) offered else offered - CatalogSubject.ENGLISH_B2
        return shown.map { subject ->
            val locked = role == UserRole.STUDENT && subject.compulsory
            val asksLevel = role != UserRole.TEACHER && subject.level != null
            val isSaved = if (asksLevel) savedSubjects.any { it.level != null } else subject in savedSubjects
            SubjectItem(
                subject = subject,
                // nothing saved yet: a student starts with the compulsory subjects
                selected = locked || isSaved,
                locked = locked,
                asksLevel = asksLevel,
            )
        }
    }

    /** The English level saved before; a teacher has none. */
    fun savedLevel(role: UserRole?, saved: List<UserSubject>): LevelChoice? =
        if (role == UserRole.TEACHER) null
        else saved.mapNotNull { CatalogSubject.byId(it.subjectId) }.firstNotNullOfOrNull { it.level }
            ?.let { LevelChoice.valueOf(it.name) }

    /** Whether some selected row asks for the English level. */
    fun needsLevel(items: List<SubjectItem>): Boolean = items.any { it.selected && it.asksLevel }

    /** Something is chosen, and the level too when English asks for it. */
    fun isValid(items: List<SubjectItem>, level: LevelChoice?): Boolean =
        items.any { it.selected } && (!needsLevel(items) || level != null)

    /** An unknown level counts as B1. */
    fun resolvedLevel(level: LevelChoice?): SubjectLevel = if (level == LevelChoice.B2) SubjectLevel.B2 else SubjectLevel.B1

    /** The subjects to save. */
    fun toUserSubjects(items: List<SubjectItem>, level: LevelChoice?): List<UserSubject> =
        items.filter { it.selected }.map { item ->
            val subject = if (item.asksLevel) CatalogSubject.english(resolvedLevel(level)) else item.subject
            UserSubject(subjectId = subject.id, compulsory = item.locked)
        }
}
