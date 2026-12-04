package com.madovygabor.maturimate.features.learning.domain.model

/**
 * Models of the learning path: what the subject, topic and path screens show. They are built from the
 * content (subjects, topic tree, learning units) and the progress of the user by `LearningCourse`.
 */

/** How many steps of a topic, a part or a subject are done. */
data class StepCount(val done: Int, val total: Int) {
    val fraction: Float get() = if (total == 0) 0f else done.toFloat() / total

    operator fun plus(other: StepCount) = StepCount(done + other.done, total + other.total)

    companion object {
        val ZERO = StepCount(0, 0)
    }
}

enum class StepKind { LESSON, MINI_TEST, TOPIC_TEST, FINAL_TEST }

/**
 * The kind of a step, from the data of the unit alone: a lesson, a mini test, a block test (practice kind TOPIC) or
 * the closing test of a topic (FINAL). The one place: the path of a topic and the Continue card both use it.
 */
fun LearningUnit.stepKind(): StepKind = when (this) {
    is LearningUnit.Summary -> StepKind.LESSON
    is LearningUnit.Practice -> when (kind) {
        PracticeKind.MINI -> StepKind.MINI_TEST
        PracticeKind.TOPIC -> StepKind.TOPIC_TEST
        PracticeKind.FINAL -> StepKind.FINAL_TEST
    }
}

/** [CURRENT] is the first step not done yet; every step after it is [TODO]. */
/** [SIGN_UP]: the next step of a guest who has done the first lesson: signing up comes first (roadmap 12.5). */
enum class StepState { DONE, CURRENT, TODO, SIGN_UP }

/** One step of a path: a lesson or a test, with its state for the user. */
data class PathStep(val unit: LearningUnit, val kind: StepKind, val state: StepState)

/**
 * The next step the student has not done, and where it lies: [topicIds] is the way from the big part down to the
 * topic that holds the step (the path of a topic, or a parent topic for its final test), so a screen can open
 * the subject, the part and every topic on the way, as if the student had walked there.
 */
data class ContinueTarget(
    val subjectId: Long,
    val topicIds: List<Long>,
    val topicTitle: String,
    val unit: LearningUnit,
    val kind: StepKind,
)

/** A subject of the installed content with the user's progress in it. */
data class SubjectProgress(
    val subjectId: Long,
    val code: String,
    /** The big parts of the subject (its root topics). */
    val parts: Int,
    val steps: StepCount,
    /** The first big part (root topic) of the subject; null when it has none. */
    val firstPartId: Long? = null,
)

/** The lessons and the tests of a subject or a part, counted apart (a test is a mini, topic or final test). */
data class LessonTestCount(val lessons: StepCount, val tests: StepCount) {
    /** Lessons and tests together. */
    val steps: StepCount get() = lessons + tests

    operator fun plus(other: LessonTestCount) = LessonTestCount(lessons + other.lessons, tests + other.tests)

    companion object {
        val ZERO = LessonTestCount(StepCount.ZERO, StepCount.ZERO)
    }
}

/** A big part of a subject (a root topic, for example Nyelvtan) with its lessons and tests. */
data class PartProgress(val topic: Topic, val count: LessonTestCount)

/** A subject of the installed content, its lessons and tests, and the same for each of its big parts. */
data class SubjectBreakdown(val subjectId: Long, val count: LessonTestCount, val parts: List<PartProgress>)

/** A topic in a list, with its progress. */
data class TopicSummary(
    val topic: Topic,
    val lessons: Int,
    val steps: StepCount,
    /** The topics directly below it; 0 for a topic with lessons and tests. */
    val childTopics: Int = 0,
) {
    /** The tests among the steps. */
    val tests: Int get() = steps.total - lessons
}

/**
 * What a level of the topic tree shows. A topic with topics below it is a [Branch], a topic without
 * is a [Path]; [title] is null at the top level of a subject (the screen shows the subject's name).
 */
sealed interface TopicLevel {
    val title: String?

    /** The title of the level above, for the header; null when that is the subject. */
    val parentTitle: String?

    /** The topics below. */
    data class Branch(
        override val title: String?,
        override val parentTitle: String?,
        val topics: List<TopicSummary>,
    ) : TopicLevel

    /** The steps of a topic in order: lessons and tests. */
    data class Path(
        override val title: String,
        override val parentTitle: String?,
        val steps: List<PathStep>,
        /** What the topic is about (from the topic data); shown under the title, nothing when empty. */
        val description: String? = null,
    ) : TopicLevel
}
