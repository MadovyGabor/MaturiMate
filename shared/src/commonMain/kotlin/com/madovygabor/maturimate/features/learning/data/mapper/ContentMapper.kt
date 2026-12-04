package com.madovygabor.maturimate.features.learning.data.mapper

import com.madovygabor.maturimate.database.content.Learning_unit
import com.madovygabor.maturimate.database.content.Page_block
import com.madovygabor.maturimate.database.content.SelectById
import com.madovygabor.maturimate.database.content.SelectByIds
import com.madovygabor.maturimate.database.content.SelectUnitTasks
import com.madovygabor.maturimate.database.content.Task_accepted_answer
import com.madovygabor.maturimate.database.content.Task_attachment
import com.madovygabor.maturimate.database.content.Task_key
import com.madovygabor.maturimate.database.content.Task_option
import com.madovygabor.maturimate.database.content.Unit_page
import com.madovygabor.maturimate.features.learning.domain.model.AcceptedAnswer
import com.madovygabor.maturimate.features.learning.domain.model.Attachment
import com.madovygabor.maturimate.features.learning.domain.model.KeySlot
import com.madovygabor.maturimate.features.learning.domain.model.BlockType
import com.madovygabor.maturimate.features.learning.domain.model.LearningUnit
import com.madovygabor.maturimate.features.learning.domain.model.LessonBlock
import com.madovygabor.maturimate.features.learning.domain.model.LessonPage
import com.madovygabor.maturimate.features.learning.domain.model.MediaType
import com.madovygabor.maturimate.features.learning.domain.model.OptionRole
import com.madovygabor.maturimate.features.learning.domain.model.PracticeKind
import com.madovygabor.maturimate.features.learning.domain.model.Subject
import com.madovygabor.maturimate.features.learning.domain.model.Task
import com.madovygabor.maturimate.features.learning.domain.model.TaskFormat
import com.madovygabor.maturimate.features.learning.domain.model.TaskOption
import com.madovygabor.maturimate.features.learning.domain.model.Topic
import com.madovygabor.maturimate.features.learning.domain.model.Track
import com.madovygabor.maturimate.features.learning.domain.model.UnitTask
import com.madovygabor.maturimate.database.content.Subject as SubjectRow
import com.madovygabor.maturimate.database.content.Topic as TopicRow

// Maps rows of the content database (generated SQLDelight classes) to domain models.
// The values were checked by the CHECK constraints and the content validator, so unknown codes are a bug.

fun SubjectRow.toDomain() = Subject(
    id = subject_id,
    code = code,
    nameHu = name_hu,
    nameSk = name_sk,
    track = Track.valueOf(track),
    description = description,
)

fun TopicRow.toDomain() = Topic(
    id = topic_id,
    subjectId = subject_id,
    parentTopicId = parent_topic_id,
    title = title,
    description = description,
    orderIndex = order_index.toInt(),
    section = section,
)

/** Pages of one lesson, in page order; every page holds the blocks of its number in block order. */
fun lessonPages(pages: List<Unit_page>, blocks: List<Page_block>): List<LessonPage> {
    val byPage = blocks.groupBy { it.page_no }
    return pages.sortedBy { it.page_no }.map { page ->
        LessonPage(
            title = page.title,
            blocks = byPage[page.page_no].orEmpty().sortedBy { it.block_no }
                .map { LessonBlock(BlockType.valueOf(it.block_type), it.body_text) },
        )
    }
}

/** A lesson needs its [pages] (see [lessonPages]); a practice unit ignores them. */
fun Learning_unit.toDomain(pages: List<LessonPage> = emptyList()): LearningUnit = when (unit_type) {
    "SUMMARY" -> LearningUnit.Summary(
        id = learning_unit_id,
        topicId = topic_id,
        title = title,
        pages = pages,
        estimatedMinutes = estimated_minutes.toInt(),
        xpReward = xp_reward.toInt(),
        sortOrder = sort_order.toInt(),
        group = group_title,
    )
    "PRACTICE" -> LearningUnit.Practice(
        id = learning_unit_id,
        topicId = topic_id,
        title = title,
        estimatedMinutes = estimated_minutes.toInt(),
        kind = PracticeKind.valueOf(requireNotNull(practice_kind) { "PRACTICE unit $learning_unit_id has no kind" }),
        roundSize = round_size.toInt(),
        xpReward = xp_reward.toInt(),
        sortOrder = sort_order.toInt(),
        group = group_title,
    )
    else -> error("unknown unit_type $unit_type")
}

fun SelectUnitTasks.toDomain() = UnitTask(
    taskId = task_id,
    sortOrder = sort_order.toInt(),
    isCore = is_core,
    isActive = is_active,
)

/** Builds a task from its row and the rows it owns. Keys reference options by id; the domain uses labels. */
fun SelectById.toDomain(
    options: List<Task_option>,
    keys: List<Task_key>,
    acceptedAnswers: List<Task_accepted_answer>,
    attachments: List<Task_attachment>,
): Task = buildTask(
    taskId = task_id,
    topicId = topic_id,
    formatCode = format_code,
    questionText = question_text,
    explanation = explanation,
    maxPoints = max_points,
    answerWordLimit = answer_word_limit,
    isActive = is_active,
    isStrict = is_strict,
    options = options,
    keys = keys,
    acceptedAnswers = acceptedAnswers,
    attachments = attachments,
)

/** Builds a task from a bulk [SelectByIds] row and the rows it owns. */
fun SelectByIds.toDomain(
    options: List<Task_option>,
    keys: List<Task_key>,
    acceptedAnswers: List<Task_accepted_answer>,
    attachments: List<Task_attachment>,
): Task = buildTask(
    taskId = task_id,
    topicId = topic_id,
    formatCode = format_code,
    questionText = question_text,
    explanation = explanation,
    maxPoints = max_points,
    answerWordLimit = answer_word_limit,
    isActive = is_active,
    isStrict = is_strict,
    options = options,
    keys = keys,
    acceptedAnswers = acceptedAnswers,
    attachments = attachments,
)

private fun buildTask(
    taskId: Long,
    topicId: Long,
    formatCode: String,
    questionText: String,
    explanation: String?,
    maxPoints: Long,
    answerWordLimit: Long?,
    isActive: Boolean,
    isStrict: Boolean,
    options: List<Task_option>,
    keys: List<Task_key>,
    acceptedAnswers: List<Task_accepted_answer>,
    attachments: List<Task_attachment>,
): Task {
    val labels = options.associate { it.option_id to it.option_label }
    return Task(
        id = taskId,
        topicId = topicId,
        format = TaskFormat.valueOf(formatCode),
        questionText = questionText,
        explanation = explanation,
        maxPoints = maxPoints.toInt(),
        answerWordLimit = answerWordLimit?.toInt(),
        isActive = isActive,
        isStrict = isStrict,
        options = options.map { TaskOption(it.option_label, it.option_text, OptionRole.valueOf(it.option_role), it.why, it.is_true) },
        key = keys.map { KeySlot(it.answer_slot.toInt(), labels.getValue(it.option_id), it.prompt_option_id?.let(labels::getValue)) },
        acceptedAnswers = acceptedAnswers.map { AcceptedAnswer(it.answer_slot.toInt(), it.answer_text, it.case_sensitive) },
        attachments = attachments.map { Attachment(it.file_url, MediaType.valueOf(it.media_type), it.alt_text) },
    )
}
