package ru.shelf.client.android.data

import java.time.Duration
import java.util.UUID
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.getAndUpdate
import kotlinx.coroutines.flow.update

object PublicationsRepository : PublicationDataSource by InMemoryPublicationRepository(
    initial = PublicationSnapshot(
        initialPublications.map { publication ->
            val comments = initialPublicationComments[publication.id].orEmpty()
            publication.copy(comments = comments, commentsCount = comments.size)
        },
        initialPublicationReactions
    ),
    communities = { CommunitiesRepository.communities.value }
)

internal class InMemoryPublicationRepository(
    initial: PublicationSnapshot,
    private val communities: () -> List<CommunityFull>,
    private val clock: () -> Long = System::currentTimeMillis
) : PublicationDataSource {
    private val state = MutableStateFlow(initial)
    override val snapshots = state.asStateFlow()
    private val submissionTimesByAuthor = initial.publications
        .mapNotNull { item -> item.createdAtMillis?.let { item.authorId to it } }
        .groupBy({ it.first }, { it.second })
        .toMutableMap()
    private val lastCommentTimeByAuthor = mutableMapOf<String, Long>()
    private val hourlyWindow = Duration.ofHours(1).toMillis()
    private val rejectedLifetime = Duration.ofDays(PublicationRules.REJECTED_PROPOSAL_LIFETIME_DAYS).toMillis()

    @Synchronized
    override fun submitComment(publicationId: String, comment: PublicationComment): CommentSubmissionResult {
        if (comment.authorId.isBlank() || comment.text.isBlank()) return CommentSubmissionResult.Failed
        PublicationComment.validateText(comment.text)?.let { return it }

        val communities = communities()
        val now = clock()
        val isRateLimited = lastCommentTimeByAuthor[comment.authorId]?.let {
            now - it < COMMENT_INTERVAL_MILLIS
        } == true

        val result = mutateComments(
            publicationId = publicationId,
            check = { publication ->
                commentAccessError(publication, comment.authorId, communities) ?: when {
                    comment.parentCommentId != null && publication?.comments?.none { it.id == comment.parentCommentId } == true ->
                        CommentSubmissionResult.Failed
                    isRateLimited -> CommentSubmissionResult.RateLimited
                    else -> null
                }
            },
            update = { it + comment }
        )
        if (result == CommentSubmissionResult.Sent) lastCommentTimeByAuthor[comment.authorId] = now
        return result
    }

    override fun editComment(publicationId: String, commentId: String, userId: String, text: String): CommentSubmissionResult {
        if (userId.isBlank() || text.isBlank()) return CommentSubmissionResult.Failed
        PublicationComment.validateText(text)?.let { return it }

        val communities = communities()
        val editedAt = clock()
        return mutateComments(
            publicationId = publicationId,
            check = { publication ->
                commentAccessError(publication, userId, communities)
                    ?: if (publication?.comments?.any { it.id == commentId && it.authorId == userId } == true) {
                        null
                    } else {
                        CommentSubmissionResult.Failed
                    }
            },
            update = { comments ->
                comments.map { comment ->
                    if (comment.id == commentId && comment.text != text) comment.copy(text = text, editedAt = editedAt)
                    else comment
                }
            }
        )
    }

    override fun reactToComment(
        publicationId: String,
        commentId: String,
        userId: String,
        reaction: PublicationReaction
    ): Boolean {
        if (userId.isBlank() || reaction == PublicationReaction.NONE) return false
        val communities = communities()
        return mutateComments(
            publicationId = publicationId,
            check = { publication ->
                commentAccessError(publication, userId, communities)
                    ?: if (publication?.comments?.any { it.id == commentId } == true) null else CommentSubmissionResult.Failed
            },
            update = { comments ->
                comments.map { comment ->
                    if (comment.id != commentId) return@map comment
                    val reactions = if (comment.reactions[userId] == reaction) {
                        comment.reactions - userId
                    } else {
                        comment.reactions + (userId to reaction)
                    }
                    comment.copy(reactions = reactions)
                }
            }
        ) == CommentSubmissionResult.Sent
    }

    override fun deleteComment(publicationId: String, commentId: String, userId: String) {
        val communities = communities()
        mutateComments(
            publicationId = publicationId,
            check = { publication ->
                commentAccessError(publication, userId, communities)
                    ?: if (publication?.comments?.any { it.id == commentId && it.authorId == userId } == true) null
                    else CommentSubmissionResult.Failed
            },
            update = { comments ->
                val removed = comments.first { it.id == commentId }
                comments.filterNot { it.id == commentId }.map { comment ->
                    if (comment.parentCommentId == commentId) comment.copy(parentCommentId = removed.parentCommentId)
                    else comment
                }
            }
        )
    }

    private fun commentAccessError(
        publication: PublicationItem?,
        userId: String,
        communities: List<CommunityFull>
    ): CommentSubmissionResult? {
        if (publication == null) return CommentSubmissionResult.Failed
        if (publication.status == PublicationStatus.DELETED) return CommentSubmissionResult.PublicationDeleted
        if (publication.status != PublicationStatus.PUBLISHED) return CommentSubmissionResult.Failed
        val community = communities.find { it.id == publication.communityId } ?: return CommentSubmissionResult.Failed
        return if (community.canViewPublications(userId)) null else CommentSubmissionResult.AccessDenied
    }

    private fun mutateComments(
        publicationId: String,
        check: (PublicationItem?) -> CommentSubmissionResult?,
        update: (List<PublicationComment>) -> List<PublicationComment>
    ): CommentSubmissionResult {
        val previous = updatePublication(publicationId) { publication ->
            if (check(publication) != null) return@updatePublication publication
            val comments = update(publication.comments)
            publication.copy(comments = comments, commentsCount = comments.size)
        }
        return check(previous) ?: CommentSubmissionResult.Sent
    }

    override fun getMyProposalsForCommunity(communityId: String, userId: String?): List<PublicationItem> {
        if (userId == null) return emptyList()
        val cutoff = clock() - rejectedLifetime
        state.update { snapshot ->
            snapshot.copy(publications = snapshot.publications.filterNot {
                it.status == PublicationStatus.REJECTED && it.rejectedAtMillis?.let { time -> time <= cutoff } == true
            })
        }
        return state.value.publications.filter {
            it.communityId == communityId && it.authorId == userId &&
                (it.status == PublicationStatus.PENDING || it.status == PublicationStatus.REJECTED)
        }
    }

    override fun toggleReaction(
        publicationId: String,
        userId: String?,
        reaction: PublicationReaction
    ): Result<PublicationReaction> {
        if (userId.isNullOrBlank()) return failure("Для оценки публикации необходимо авторизоваться")
        if (reaction == PublicationReaction.NONE) return failure("Некорректная реакция")

        val communities = communities()
        fun canReact(publication: PublicationItem?): Boolean =
            publication?.status == PublicationStatus.PUBLISHED &&
                communities.find { it.id == publication.communityId }?.canViewPublications(userId) == true

        val previous = state.getAndUpdate { snapshot ->
            val publication = snapshot.publications.find { it.id == publicationId }
            if (!canReact(publication)) return@getAndUpdate snapshot
            val old = snapshot.reactionFor(publicationId, userId)
            val new = if (old == reaction) PublicationReaction.NONE else reaction
            fun count(current: Int, kind: PublicationReaction): Int =
                (current + (if (new == kind) 1 else 0) - (if (old == kind) 1 else 0)).coerceAtLeast(0)

            snapshot.withReaction(publicationId, userId, new).copy(
                publications = snapshot.publications.map { item ->
                    if (item.id != publicationId) item
                    else item.copy(
                        likesCount = count(item.likesCount, PublicationReaction.LIKE),
                        dislikesCount = count(item.dislikesCount, PublicationReaction.DISLIKE)
                    )
                }
            )
        }
        if (!canReact(previous.publications.find { it.id == publicationId })) {
            return failure("Не удалось сохранить реакцию")
        }
        val old = previous.reactionFor(publicationId, userId)
        return Result.success(if (old == reaction) PublicationReaction.NONE else reaction)
    }

    override fun withdrawPublication(publicationId: String, userId: String?): Result<Unit> {
        if (userId.isNullOrBlank()) return failure("Требуется авторизация")
        val previous = state.getAndUpdate { snapshot ->
            snapshot.copy(publications = snapshot.publications.filterNot {
                it.id == publicationId && it.authorId == userId && it.status == PublicationStatus.PENDING
            })
        }
        val publication = previous.publications.find { it.id == publicationId }
            ?: return failure("Публикация не найдена")
        return when {
            publication.authorId != userId -> failure("Отозвать публикацию может только автор")
            publication.status != PublicationStatus.PENDING -> failure("Отозвать можно только предложение на проверке")
            else -> Result.success(Unit)
        }
    }

    override fun deletePublication(publicationId: String, userId: String?): Result<Unit> {
        if (userId.isNullOrBlank()) return failure("Требуется авторизация")
        val communities = communities()
        fun canDelete(item: PublicationItem): Boolean = when (item.status) {
            PublicationStatus.REJECTED -> item.authorId == userId
            PublicationStatus.PUBLISHED -> communities.find { it.id == item.communityId }?.isOwnedBy(userId) == true
            else -> false
        }

        val previous = updatePublication(publicationId) {
            if (canDelete(it)) it.copy(status = PublicationStatus.DELETED) else it
        } ?: return failure("Публикация не найдена")
        return if (canDelete(previous)) Result.success(Unit) else failure("Не удалось удалить публикацию. Попробуйте позже")
    }

    override fun moderateProposal(
        communityId: String,
        publicationId: String,
        moderatorId: String?,
        decision: ProposalDecision
    ): Result<Unit> {
        val community = communities().find { it.id == communityId }
        if (community?.isOwnedBy(moderatorId) != true) return failure("У вас нет права модерировать публикации")
        if (decision is ProposalDecision.Reject && decision.reason.orEmpty().length > PublicationRules.MAX_REJECTION_REASON_LENGTH) {
            return failure("Причина отклонения не должна превышать ${PublicationRules.MAX_REJECTION_REASON_LENGTH} символов")
        }

        val now = clock()
        fun canModerate(item: PublicationItem) =
            item.communityId == communityId && item.status == PublicationStatus.PENDING

        val previous = updatePublication(publicationId) { item ->
            if (!canModerate(item)) return@updatePublication item
            when (decision) {
                ProposalDecision.Approve -> item.copy(
                    status = PublicationStatus.PUBLISHED,
                    publishedAtMillis = now,
                    rejectionReason = null,
                    rejectionDate = null,
                    rejectedAtMillis = null
                )
                is ProposalDecision.Reject -> item.copy(
                    status = PublicationStatus.REJECTED,
                    rejectionReason = decision.reason?.trim()?.takeIf { it.isNotEmpty() },
                    rejectedAtMillis = now
                )
            }
        } ?: return failure("Публикация не найдена")
        return if (canModerate(previous)) Result.success(Unit) else failure("Предложение уже недоступно для модерации")
    }

    @Synchronized
    override fun createPublication(draft: PublicationDraft): Result<PublicationItem> {
        val community = communities().find { it.id == draft.communityId } ?: return failure("Сообщество не найдено")
        val mode = community.publicationModeFor(draft.authorId)
        if (mode != draft.mode) return failure("У вас нет права публиковать в этом режиме")
        if (draft.isAnonymous && !community.allowAnonymous) return failure("Анонимные публикации в этом сообществе отключены")

        PublicationRules.textError(draft.text)?.let { return failure(it) }
        if (draft.text.isBlank() && draft.imageUrls.isEmpty()) return failure("Добавьте текст или хотя бы одно изображение")
        if (draft.imageUrls.size > PublicationItem.MAX_IMAGES ||
            draft.catalogObjectIds.size > PublicationItem.MAX_CATALOG_OBJECTS ||
            draft.collectionIds.size > PublicationItem.MAX_COLLECTIONS
        ) return failure("Превышен лимит вложений")

        val now = clock()
        val recentSubmissions = submissionTimesByAuthor[draft.authorId].orEmpty().filter { now - it in 0 until hourlyWindow }
        if (recentSubmissions.size >= PublicationRules.MAX_POSTS_PER_HOUR) {
            return failure("Вы достигли лимита публикаций за последние 60 минут")
        }
        fun hasPendingLimit(publications: List<PublicationItem>): Boolean =
            draft.mode == PublicationMode.Proposal && publications.count {
                it.authorId == draft.authorId && it.communityId == draft.communityId && it.status == PublicationStatus.PENDING
            } >= PublicationRules.MAX_PENDING_PROPOSALS

        val publication = PublicationItem(
            id = UUID.randomUUID().toString(),
            communityId = draft.communityId,
            authorId = draft.authorId,
            date = "",
            createdAtMillis = now,
            publishedAtMillis = now.takeIf { draft.mode == PublicationMode.Direct },
            text = draft.text.trim(),
            status = if (draft.mode == PublicationMode.Direct) PublicationStatus.PUBLISHED else PublicationStatus.PENDING,
            isAnonymous = draft.isAnonymous,
            imageUrls = draft.imageUrls.toList(),
            catalogObjectIds = draft.catalogObjectIds.distinct(),
            collectionIds = draft.collectionIds.distinct()
        )
        val previous = state.getAndUpdate { snapshot ->
            if (hasPendingLimit(snapshot.publications)) snapshot
            else snapshot.copy(publications = listOf(publication) + snapshot.publications)
        }
        if (hasPendingLimit(previous.publications)) {
            return failure("В этом сообществе уже ${PublicationRules.MAX_PENDING_PROPOSALS} ваших публикаций на проверке")
        }
        submissionTimesByAuthor[draft.authorId] = recentSubmissions + now
        return Result.success(publication)
    }

    private fun updatePublication(id: String, transform: (PublicationItem) -> PublicationItem): PublicationItem? =
        state.getAndUpdate { snapshot ->
            snapshot.copy(publications = snapshot.publications.map { if (it.id == id) transform(it) else it })
        }.publications.find { it.id == id }

    private fun <T> failure(message: String): Result<T> = Result.failure(IllegalStateException(message))

    private companion object {
        const val COMMENT_INTERVAL_MILLIS = 10_000L
    }
}
