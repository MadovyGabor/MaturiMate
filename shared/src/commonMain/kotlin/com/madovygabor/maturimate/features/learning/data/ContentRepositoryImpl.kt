package com.madovygabor.maturimate.features.learning.data

import com.madovygabor.maturimate.core.database.ContentDatabaseSource
import com.madovygabor.maturimate.core.domain.error.OperationResult
import com.madovygabor.maturimate.database.content.ContentDatabase
import com.madovygabor.maturimate.database.content.Learning_unit
import com.madovygabor.maturimate.features.learning.data.mapper.lessonPages
import com.madovygabor.maturimate.features.learning.data.mapper.toDomain
import com.madovygabor.maturimate.features.learning.domain.ContentRepository
import com.madovygabor.maturimate.features.learning.domain.CourseSnapshot
import com.madovygabor.maturimate.features.learning.domain.LearningError
import com.madovygabor.maturimate.features.learning.domain.model.LearningUnit
import com.madovygabor.maturimate.features.learning.domain.model.Subject
import com.madovygabor.maturimate.features.learning.domain.model.Task
import com.madovygabor.maturimate.features.learning.domain.model.Topic
import com.madovygabor.maturimate.features.learning.domain.model.UnitTask
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext

private const val TASK_BATCH_SIZE = 500

/** SQLDelight implementation of [ContentRepository] over the read-only content database. */
class ContentRepositoryImpl(
    private val source: ContentDatabaseSource,
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO,
) : ContentRepository {

    override suspend fun subjects(): OperationResult<List<Subject>, LearningError> = read { db ->
        db.subjectQueries.selectAll().executeAsList().map { it.toDomain() }
    }

    override suspend fun courseSnapshot(): OperationResult<CourseSnapshot, LearningError> = read { db ->
        CourseSnapshot(
            subjects = db.subjectQueries.selectAll().executeAsList().map { it.toDomain() },
            topics = db.topicQueries.selectAllPublished().executeAsList().map { it.toDomain() },
            units = db.learningUnitQueries.selectAllPublished().executeAsList().map { it.toDomain() },
        )
    }

    override suspend fun rootTopics(subjectId: Long): OperationResult<List<Topic>, LearningError> = read { db ->
        db.topicQueries.selectRootsBySubject(subjectId).executeAsList().map { it.toDomain() }
    }

    override suspend fun topic(topicId: Long): OperationResult<Topic, LearningError> = read { db ->
        db.topicQueries.selectPublishedById(topicId).executeAsOneOrNull()?.toDomain()
    }

    override suspend fun childTopics(topicId: Long): OperationResult<List<Topic>, LearningError> = read { db ->
        db.topicQueries.selectChildren(topicId).executeAsList().map { it.toDomain() }
    }

    override suspend fun subtreeTopicIds(topicId: Long): OperationResult<List<Long>, LearningError> = read { db ->
        db.topicQueries.selectSubtreeIds(topicId).executeAsList().ifEmpty { null }
    }

    override suspend fun units(topicId: Long): OperationResult<List<LearningUnit>, LearningError> = read { db ->
        // no pages: a listing only needs the title, the kind and the order, not the text of every lesson
        db.learningUnitQueries.selectPublishedByTopic(topicId).executeAsList().map { it.toDomain() }
    }

    override suspend fun unit(learningUnitId: Long): OperationResult<LearningUnit, LearningError> = read { db ->
        db.learningUnitQueries.selectPublishedById(learningUnitId).executeAsOneOrNull()?.toDomain(db)
    }

    override suspend fun unitTasks(learningUnitId: Long): OperationResult<List<UnitTask>, LearningError> = read { db ->
        db.learningUnitQueries.selectUnitTasks(learningUnitId).executeAsList().map { it.toDomain() }
    }

    override suspend fun task(taskId: Long): OperationResult<Task, LearningError> = read { db ->
        val q = db.taskQueries
        q.selectById(taskId).executeAsOneOrNull()?.toDomain(
            options = q.selectOptions(taskId).executeAsList(),
            keys = q.selectKeys(taskId).executeAsList(),
            acceptedAnswers = q.selectAcceptedAnswers(taskId).executeAsList(),
            attachments = q.selectAttachments(taskId).executeAsList(),
        )
    }

    override suspend fun tasks(taskIds: List<Long>): OperationResult<List<Task>, LearningError> {
        if (taskIds.isEmpty()) return read { emptyList() }
        return read { db ->
            val q = db.taskQueries
            val byId = LinkedHashMap<Long, Task>(taskIds.size)
            for (chunk in taskIds.distinct().chunked(TASK_BATCH_SIZE)) {
                val rows = q.selectByIds(chunk).executeAsList()
                val options = q.selectOptionsByTaskIds(chunk).executeAsList().groupBy { it.task_id }
                val keys = q.selectKeysByTaskIds(chunk).executeAsList().groupBy { it.task_id }
                val accepted = q.selectAcceptedAnswersByTaskIds(chunk).executeAsList().groupBy { it.task_id }
                val attachments = q.selectAttachmentsByTaskIds(chunk).executeAsList().groupBy { it.task_id }
                for (row in rows) {
                    byId[row.task_id] = row.toDomain(
                        options = options[row.task_id].orEmpty(),
                        keys = keys[row.task_id].orEmpty(),
                        acceptedAnswers = accepted[row.task_id].orEmpty(),
                        attachments = attachments[row.task_id].orEmpty(),
                    )
                }
            }
            taskIds.mapNotNull { byId[it] }
        }
    }

    override suspend fun topicTags(): OperationResult<Map<Long, List<String>>, LearningError> = read { db ->
        db.tagQueries.selectTopicTags().executeAsList()
            .groupBy({ it.topic_id }, { it.name })
    }

    /** A lesson also reads its pages and their blocks. */
    private fun Learning_unit.toDomain(db: ContentDatabase): LearningUnit {
        if (unit_type != "SUMMARY") return toDomain()
        val q = db.learningUnitQueries
        return toDomain(lessonPages(q.selectPages(learning_unit_id).executeAsList(), q.selectBlocks(learning_unit_id).executeAsList()))
    }

    /** Runs a read on the IO dispatcher; a null result means the row does not exist. */
    private suspend fun <T : Any> read(block: (ContentDatabase) -> T?): OperationResult<T, LearningError> =
        withContext(dispatcher) {
            try {
                // inside the source's read: a content swap cannot close the file meanwhile
                source.read { db ->
                    if (db == null) OperationResult.Error(LearningError.NO_CONTENT)
                    else block(db)?.let { OperationResult.Success(it) } ?: OperationResult.Error(LearningError.NOT_FOUND)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                OperationResult.Error(LearningError.DATABASE_ERROR)
            }
        }
}
