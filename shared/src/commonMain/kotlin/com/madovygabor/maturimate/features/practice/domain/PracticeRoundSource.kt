package com.madovygabor.maturimate.features.practice.domain

import com.madovygabor.maturimate.core.domain.error.OperationResult
import com.madovygabor.maturimate.features.learning.domain.Answer
import com.madovygabor.maturimate.features.learning.domain.AnswerResult
import com.madovygabor.maturimate.features.learning.domain.ContentRepository
import com.madovygabor.maturimate.features.learning.domain.LearningError
import com.madovygabor.maturimate.features.learning.domain.RoundEntry
import com.madovygabor.maturimate.features.learning.domain.RoundKind
import com.madovygabor.maturimate.features.learning.domain.RoundSource
import com.madovygabor.maturimate.features.learning.domain.RoundStart
import com.madovygabor.maturimate.features.learning.domain.TestRecorder
import com.madovygabor.maturimate.features.learning.domain.model.AttemptType
import com.madovygabor.maturimate.features.learning.domain.model.Task
import kotlin.random.Random
import kotlinx.serialization.Serializable

/**
 * What a practice round draws from: the finished topics, the mistakes, or one topic (the practice of a weak
 * topic: every mistake of it, filled up with its other tasks, finished or not).
 */
@Serializable
enum class PracticeMode {
    FREE, MISTAKES, TOPIC,

    /** A review of one finished topic not seen for a long time: random tasks of it, a `REVIEW` attempt with the topic. */
    REVIEW,
}

/**
 * A practice round of [count] random tasks ([PracticePlanner]), recorded as an attempt that belongs to no unit. No
 * unit is ever marked as done by it.
 *
 * * [PracticeMode.FREE]: the tasks of the finished topics in [topicIds] ([PracticeCatalog.pool]), a `FREE_PRACTICE` attempt.
 * * [PracticeMode.MISTAKES]: the mistakes of the topics in [topicIds], or every mistake when [topicIds] is empty
 *   ([PracticeCatalog.mistakePool], [PracticeCatalog.allMistakes]), a `MISTAKE_PRACTICE` attempt. The mistakes are
 *   read at every start, so "Még egy kör" no longer asks the ones answered right; with none left the round says so.
 *
 * [title] is the text the round shows on top (an app string, given by the screen so it is in the app's language).
 */
class PracticeRoundSource(
    private val topicIds: List<Long>,
    private val count: Int,
    private val title: String,
    private val catalog: PracticeCatalog,
    private val content: ContentRepository,
    private val recorder: TestRecorder,
    private val mode: PracticeMode = PracticeMode.FREE,
) : RoundSource {

    override val kind = RoundKind.PRACTICE

    override suspend fun start(random: Random): RoundStart {
        val reviewTopicId = if (mode == PracticeMode.REVIEW) topicIds.singleOrNull() ?: return RoundStart.Failed else null
        val ids = when (mode) {
            PracticeMode.FREE -> PracticePlanner.plan(catalog.pool(topicIds).dataOr { return RoundStart.Failed }, count, random)
            PracticeMode.MISTAKES -> {
                val pool = if (topicIds.isEmpty()) catalog.allMistakes() else catalog.mistakePool(topicIds)
                PracticePlanner.plan(pool.dataOr { return RoundStart.Failed }, count, random)
            }
            PracticeMode.REVIEW -> PracticePlanner.plan(catalog.topicPool(topicIds).dataOr { return RoundStart.Failed }, count, random)
            PracticeMode.TOPIC -> PracticePlanner.plan(
                required = catalog.mistakePool(topicIds).dataOr { return RoundStart.Failed },
                pool = catalog.topicPool(topicIds).dataOr { return RoundStart.Failed },
                count = count,
                random = random,
            )
        }
        if (ids.isEmpty()) return if (mode == PracticeMode.MISTAKES) RoundStart.NoMistakes else RoundStart.Empty
        val loaded = (content.tasks(ids) as? OperationResult.Success)?.data ?: return RoundStart.Failed
        val byId = loaded.associateBy { it.id }
        val tasks = ids.map { byId[it] ?: return RoundStart.Failed }
        val started = when (mode) {
            PracticeMode.REVIEW -> recorder.startReview(reviewTopicId!!)
            PracticeMode.MISTAKES -> recorder.startPractice(AttemptType.MISTAKE_PRACTICE)
            else -> recorder.startPractice(AttemptType.FREE_PRACTICE)
        }
        val attemptId = (started as? OperationResult.Success)?.data ?: return RoundStart.Failed
        return RoundStart.Ready(title, tasks, attemptId)
    }

    private inline fun <T> OperationResult<T, *>.dataOr(failed: () -> Nothing): T =
        (this as? OperationResult.Success)?.data ?: failed()

    override suspend fun answer(attemptId: String, task: Task, answer: Answer, result: AnswerResult): OperationResult<Unit, LearningError> =
        when (val saved = recorder.answer(attemptId, task, answer, result)) {
            is OperationResult.Success -> OperationResult.Success(Unit)
            is OperationResult.Error -> OperationResult.Error(saved.error)
        }

    override suspend fun finish(attemptId: String, entries: List<RoundEntry>): OperationResult<Unit, LearningError> =
        recorder.finishPractice(attemptId, entries)

    override suspend fun abandon(attemptId: String, entries: List<RoundEntry>): OperationResult<Unit, LearningError> =
        recorder.abandon(attemptId, entries)
}
