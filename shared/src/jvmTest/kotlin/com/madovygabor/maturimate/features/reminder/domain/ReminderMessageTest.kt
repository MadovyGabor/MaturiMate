package com.madovygabor.maturimate.features.reminder.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ReminderMessageTest {

    /** What the Android app has; the test of the app's resources is the one that must match it. */
    private val counts = mapOf(
        ReminderKind.PLAIN to 3, ReminderKind.STREAK_SHORT to 3, ReminderKind.STREAK_LONG to 3,
        ReminderKind.EXAM to 2, ReminderKind.COMEBACK to 2,
    )

    private fun chooseReminder(streak: Int, hadStreak: Boolean, daysToExam: Int?, dayNumber: Long, variantCount: (ReminderKind) -> Int = { counts.getValue(it) }) =
        com.madovygabor.maturimate.features.reminder.domain.chooseReminder(streak, hadStreak, daysToExam, dayNumber, variantCount)

    @Test
    fun theKindFollowsTheStreak() {
        assertEquals(ReminderKind.PLAIN, chooseReminder(0, hadStreak = false, daysToExam = null, dayNumber = 1).kind)
        assertEquals(ReminderKind.COMEBACK, chooseReminder(0, hadStreak = true, daysToExam = null, dayNumber = 1).kind)
        assertEquals(ReminderMessage(ReminderKind.STREAK_SHORT, 1, 3), chooseReminder(3, true, null, 1))
        assertEquals(ReminderKind.STREAK_SHORT, chooseReminder(6, true, null, 1).kind)
        assertEquals(ReminderKind.STREAK_LONG, chooseReminder(7, true, null, 1).kind)
    }

    @Test
    fun theVariantChangesFromDayToDayAndStaysInRange() {
        val variants = (1L..30L).map { chooseReminder(3, true, null, it) }.map { it.variant }
        assertTrue(variants.all { it in 0 until counts.getValue(ReminderKind.STREAK_SHORT) })
        assertEquals(counts.getValue(ReminderKind.STREAK_SHORT), variants.toSet().size)
        assertTrue((1L..29L).all { chooseReminder(3, true, null, it).variant != chooseReminder(3, true, null, it + 1).variant })
    }

    @Test
    fun theExamTextComesOneDayInSevenAndOnlyWithADateAhead() {
        val days = (1L..14L).filter { chooseReminder(3, true, daysToExam = 100, dayNumber = it).kind == ReminderKind.EXAM }
        assertEquals(listOf(7L, 14L), days)
        assertEquals(100, chooseReminder(3, true, 100, 7).number)
        assertEquals(ReminderKind.STREAK_SHORT, chooseReminder(3, true, daysToExam = 0, dayNumber = 7).kind)
        assertEquals(ReminderKind.STREAK_SHORT, chooseReminder(3, true, daysToExam = null, dayNumber = 7).kind)
    }

    @Test
    fun theVariantStaysInRangeWhateverTheNumberOfTexts() {
        for (count in listOf(1, 2, 5, 7)) {
            ReminderKind.entries.forEach { kind ->
                val streak = when (kind) { ReminderKind.STREAK_LONG -> 9; ReminderKind.STREAK_SHORT -> 3; else -> 0 }
                (1L..60L).forEach { day ->
                    val m = chooseReminder(streak, kind == ReminderKind.COMEBACK, if (kind == ReminderKind.EXAM) 50 else null, day) { count }
                    assertTrue(m.variant in 0 until count, "$kind day $day count $count -> ${m.variant}")
                }
            }
        }
        // a broken platform answer of zero does not divide by zero
        assertEquals(0, chooseReminder(0, false, null, 5) { 0 }.variant)
    }
}
