package com.madovygabor.maturimate.features.learning.domain

import com.madovygabor.maturimate.core.domain.error.OperationResult
import com.madovygabor.maturimate.features.learning.domain.model.Topic

/** One matching leaf topic returned by [TopicSearch]. */
data class TopicSearchHit(
    val subjectId: Long,
    val topicIds: List<Long>,
    val title: String,
    val parentTitle: String?,
    val matchedTag: String?,
    val matchedDescription: String? = null,
)

/**
 * Accent-insensitive search over published leaf topics (`topic.title`, `topic.description`) and their
 * active task tags (`task_tag -> task.topic_id`). Returns at most [MAX_RESULTS] hits.
 */
class TopicSearch(private val content: ContentRepository) {

    suspend fun search(
        query: String,
        subjectIds: Set<Long>? = null,
        branchTopicId: Long? = null,
    ): OperationResult<List<TopicSearchHit>, LearningError> {
        val needle = normalizeForSearch(query)
        if (needle.length < MIN_QUERY_LENGTH) return OperationResult.Success(emptyList())

        val snapshot = when (val res = content.courseSnapshot()) {
            is OperationResult.Success -> res.data
            is OperationResult.Error -> return OperationResult.Error(res.error)
        }
        val tagsByTopic = when (val res = content.topicTags()) {
            is OperationResult.Success -> res.data
            is OperationResult.Error -> emptyMap()
        }

        val topicsById = snapshot.topics.associateBy { it.id }
        val parentIds = snapshot.topics.mapNotNullTo(HashSet()) { it.parentTopicId }
        val leafTopics = snapshot.topics.filter { it.id !in parentIds }

        val hits = leafTopics.mapNotNull { topic ->
            val chain = ancestorChain(topic, topicsById) ?: return@mapNotNull null
            val subjectId = chain.first.subjectId ?: return@mapNotNull null
            if (subjectIds != null && subjectId !in subjectIds) return@mapNotNull null
            if (branchTopicId != null && chain.second.none { it == branchTopicId }) return@mapNotNull null

            val titleNorm = normalizeForSearch(topic.title)
            val descNorm = topic.description?.let(::normalizeForSearch).orEmpty()
            val tags = tagsByTopic[topic.id].orEmpty()

            val titleMatch = needle in titleNorm
            val descMatch = !titleMatch && needle in descNorm
            val matchedTag = if (!titleMatch && !descMatch) {
                tags.firstOrNull { needle in normalizeForSearch(it) }
            } else {
                null
            }

            if (!titleMatch && !descMatch && matchedTag == null) return@mapNotNull null

            val rank = when {
                titleMatch && titleNorm.startsWith(needle) -> 0
                titleMatch -> 1
                descMatch -> 2
                else -> 3
            }
            val parentTitle = topic.parentTopicId?.let { topicsById[it]?.title }
            rank to TopicSearchHit(
                subjectId = subjectId,
                topicIds = chain.second,
                title = topic.title,
                parentTitle = parentTitle,
                matchedTag = matchedTag,
                matchedDescription = if (descMatch) topic.description else null,
            )
        }

        return OperationResult.Success(
            hits.sortedWith(compareBy<Pair<Int, TopicSearchHit>>({ it.first }, { it.second.title }))
                .take(MAX_RESULTS)
                .map { it.second }
        )
    }

    private fun ancestorChain(topic: Topic, byId: Map<Long, Topic>): Pair<Topic, List<Long>>? {
        val ids = mutableListOf<Long>()
        var current: Topic? = topic
        var steps = 0
        while (current != null && steps < 16) {
            ids.add(current.id)
            val parentId = current.parentTopicId ?: return current to ids.asReversed()
            current = byId[parentId]
            steps++
        }
        return null
    }

    companion object {
        const val MIN_QUERY_LENGTH = 2
        const val MAX_RESULTS = 3
    }
}
