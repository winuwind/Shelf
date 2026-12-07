package ru.shelf.client.android.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.getAndUpdate
import kotlinx.coroutines.flow.update
import java.time.Duration

object PublicationsRepository {
    private val rejectedProposalLifetimeMillis = Duration.ofDays(30).toMillis()
    private const val COMMENT_INTERVAL_MILLIS = 10_000L
    private val lastCommentTimeByAuthor = mutableMapOf<String, Long>()

    private val _publications = MutableStateFlow(
        initialPublications.map { publication ->
            val comments = initialPublicationComments[publication.id].orEmpty()
            publication.copy(comments = comments, commentsCount = comments.size)
        }
    )
    val publications: StateFlow<List<PublicationItem>> = _publications.asStateFlow()

    private val _userReactions = MutableStateFlow<Map<Pair<String, String>, PublicationReaction>>(
        initialPublicationReactions
    )
    val userReactions: StateFlow<Map<Pair<String, String>, PublicationReaction>> = _userReactions.asStateFlow()

    fun getById(publicationId: String): PublicationItem? =
        _publications.value.find { it.id == publicationId }

    @Synchronized
    internal fun submitComment(publicationId: String, comment: PublicationComment): CommentSubmissionResult {
        if (comment.authorId.isBlank() || comment.text.isBlank()) return CommentSubmissionResult.Failed
        PublicationComment.validateText(comment.text)?.let { return it }

        val communities = CommunitiesRepository.communities.value
        val now = System.currentTimeMillis()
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

    internal fun editComment(publicationId: String, commentId: String, userId: String, text: String): CommentSubmissionResult {
        if (userId.isBlank() || text.isBlank()) return CommentSubmissionResult.Failed
        PublicationComment.validateText(text)?.let { return it }

        val communities = CommunitiesRepository.communities.value
        val editedAt = System.currentTimeMillis()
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

    internal fun reactToComment(
        publicationId: String,
        commentId: String,
        userId: String,
        reaction: PublicationReaction
    ): Boolean {
        if (userId.isBlank() || reaction == PublicationReaction.NONE) return false
        val communities = CommunitiesRepository.communities.value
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

    internal fun updateComments(
        publicationId: String,
        update: (List<PublicationComment>) -> List<PublicationComment>
    ) {
        mutateComments(
            publicationId = publicationId,
            check = { if (it?.status == PublicationStatus.PUBLISHED) null else CommentSubmissionResult.Failed },
            update = update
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
        val previous = _publications.getAndUpdate { publications ->
            publications.map { publication ->
                if (publication.id == publicationId && check(publication) == null) {
                    val comments = update(publication.comments)
                    publication.copy(comments = comments, commentsCount = comments.size)
                } else {
                    publication
                }
            }
        }
        return check(previous.find { it.id == publicationId }) ?: CommentSubmissionResult.Sent
    }

    fun getPublishedForCommunity(communityId: String): List<PublicationItem> =
        _publications.value.filter {
            it.communityId == communityId && it.status == PublicationStatus.PUBLISHED
        }

    fun getMyProposalsForCommunity(communityId: String, userId: String = CURRENT_USER_ID): List<PublicationItem> {
        val cutoff = System.currentTimeMillis() - rejectedProposalLifetimeMillis
        _publications.update { list ->
            list.filterNot { item ->
                item.status == PublicationStatus.REJECTED &&
                    item.rejectedAtMillis?.let { it <= cutoff } == true
            }
        }
        return _publications.value.filter {
            it.communityId == communityId &&
                it.authorId == userId &&
                (it.status == PublicationStatus.PENDING || it.status == PublicationStatus.REJECTED)
        }
    }

    fun getPendingProposalsForCommunity(communityId: String): List<PublicationItem> =
        _publications.value.filter {
            it.communityId == communityId && it.status == PublicationStatus.PENDING
        }

    fun getUserReaction(publicationId: String, userId: String?): PublicationReaction {
        if (userId.isNullOrBlank()) return PublicationReaction.NONE
        return _userReactions.value[userId to publicationId] ?: PublicationReaction.NONE
    }

    fun toggleLike(publicationId: String, userId: String?): Result<PublicationReaction> {
        if (userId.isNullOrBlank()) {
            return Result.failure(IllegalStateException("Для оценки публикации необходимо авторизоваться"))
        }
        val currentPub = getById(publicationId)
            ?: return Result.failure(IllegalStateException("Публикация не найдена"))
        if (currentPub.status != PublicationStatus.PUBLISHED) {
            return Result.failure(IllegalStateException("Нельзя оценить неопубликованную запись"))
        }

        val key = userId to publicationId
        val prevReaction = _userReactions.value[key] ?: PublicationReaction.NONE
        val nextReaction = if (prevReaction == PublicationReaction.LIKE) {
            PublicationReaction.NONE
        } else {
            PublicationReaction.LIKE
        }

        _userReactions.update { map ->
            if (nextReaction == PublicationReaction.NONE) map - key else map + (key to nextReaction)
        }

        _publications.update { list ->
            list.map { pub ->
                if (pub.id != publicationId) pub
                else {
                    val nextLikes = when {
                        prevReaction == PublicationReaction.LIKE -> (pub.likesCount - 1).coerceAtLeast(0)
                        else -> pub.likesCount + 1
                    }
                    val nextDislikes = if (prevReaction == PublicationReaction.DISLIKE) {
                        (pub.dislikesCount - 1).coerceAtLeast(0)
                    } else pub.dislikesCount
                    pub.copy(likesCount = nextLikes, dislikesCount = nextDislikes)
                }
            }
        }
        return Result.success(nextReaction)
    }

    fun toggleDislike(publicationId: String, userId: String?): Result<PublicationReaction> {
        if (userId.isNullOrBlank()) {
            return Result.failure(IllegalStateException("Для оценки публикации необходимо авторизоваться"))
        }
        val currentPub = getById(publicationId)
            ?: return Result.failure(IllegalStateException("Публикация не найдена"))
        if (currentPub.status != PublicationStatus.PUBLISHED) {
            return Result.failure(IllegalStateException("Нельзя оценить неопубликованную запись"))
        }

        val key = userId to publicationId
        val prevReaction = _userReactions.value[key] ?: PublicationReaction.NONE
        val nextReaction = if (prevReaction == PublicationReaction.DISLIKE) {
            PublicationReaction.NONE
        } else {
            PublicationReaction.DISLIKE
        }

        _userReactions.update { map ->
            if (nextReaction == PublicationReaction.NONE) map - key else map + (key to nextReaction)
        }

        _publications.update { list ->
            list.map { pub ->
                if (pub.id != publicationId) pub
                else {
                    val nextDislikes = when {
                        prevReaction == PublicationReaction.DISLIKE -> (pub.dislikesCount - 1).coerceAtLeast(0)
                        else -> pub.dislikesCount + 1
                    }
                    val nextLikes = if (prevReaction == PublicationReaction.LIKE) {
                        (pub.likesCount - 1).coerceAtLeast(0)
                    } else pub.likesCount
                    pub.copy(likesCount = nextLikes, dislikesCount = nextDislikes)
                }
            }
        }
        return Result.success(nextReaction)
    }

    fun withdrawPublication(publicationId: String, userId: String?): Result<Unit> {
        if (userId.isNullOrBlank()) {
            return Result.failure(IllegalStateException("Требуется авторизация"))
        }
        val previous = _publications.getAndUpdate { list ->
            list.filterNot {
                it.id == publicationId && it.authorId == userId && it.status == PublicationStatus.PENDING
            }
        }
        val publication = previous.find { it.id == publicationId }
            ?: return Result.failure(IllegalStateException("Публикация не найдена"))
        return when {
            publication.authorId != userId ->
                Result.failure(IllegalStateException("Отозвать публикацию может только автор"))
            publication.status != PublicationStatus.PENDING ->
                Result.failure(IllegalStateException("Отозвать можно только предложение на проверке"))
            else -> Result.success(Unit)
        }
    }

    fun deletePublication(publicationId: String, userId: String?): Result<Unit> {
        if (userId.isNullOrBlank()) {
            return Result.failure(IllegalStateException("Требуется авторизация"))
        }
        fun canDelete(publication: PublicationItem): Boolean = when (publication.status) {
            PublicationStatus.REJECTED -> publication.authorId == userId
            PublicationStatus.PUBLISHED -> {
                val community = CommunitiesRepository.getById(publication.communityId)
                community?.ownerId == userId || community?.isOwner == true
            }
            else -> false
        }

        val previous = _publications.getAndUpdate { list ->
            list.map { item ->
                if (item.id == publicationId && canDelete(item)) {
                    item.copy(status = PublicationStatus.DELETED)
                } else {
                    item
                }
            }
        }
        val publication = previous.find { it.id == publicationId }
            ?: return Result.failure(IllegalStateException("Публикация не найдена"))
        return if (canDelete(publication)) {
            Result.success(Unit)
        } else {
            Result.failure(IllegalStateException("Не удалось удалить публикацию. Попробуйте позже"))
        }
    }

    fun approveProposal(publicationId: String): Result<Unit> {
        getById(publicationId)
            ?: return Result.failure(IllegalStateException("Публикация не найдена"))
        _publications.update { list ->
            list.map { item ->
                if (item.id == publicationId) {
                    item.copy(
                        status = PublicationStatus.PUBLISHED,
                        date = "Только что",
                        rejectionReason = null,
                        rejectionDate = null,
                        rejectedAtMillis = null
                    )
                } else item
            }
        }
        return Result.success(Unit)
    }

    fun rejectProposal(publicationId: String, reason: String? = null): Result<Unit> {
        getById(publicationId)
            ?: return Result.failure(IllegalStateException("Публикация не найдена"))
        _publications.update { list ->
            list.map { item ->
                if (item.id == publicationId) {
                    item.copy(
                        status = PublicationStatus.REJECTED,
                        rejectionReason = reason?.trim()?.takeIf { it.isNotEmpty() },
                        rejectionDate = "Только что",
                        rejectedAtMillis = System.currentTimeMillis()
                    )
                } else item
            }
        }
        return Result.success(Unit)
    }

    fun createPublication(
        communityId: String,
        authorId: String = CURRENT_USER_ID,
        text: String,
        imageUrls: List<String> = emptyList(),
        catalogObjectIds: List<String> = emptyList(),
        collectionIds: List<String> = emptyList(),
        isAnonymous: Boolean = false
    ): Result<PublicationItem> {
        val community = CommunitiesRepository.getById(communityId)
        val isOwner = community?.ownerId == authorId || community?.isOwner == true
        val canPublishInCommunity = isOwner || (community?.whoCanPublish == WhoCanPublishOption.ALL_MEMBERS) || (community?.allowProposals == true)

        if (!canPublishInCommunity) {
            return Result.failure(IllegalStateException("У вас нет права публиковать в этом сообществе"))
        }

        val recentUserPosts = _publications.value.count { it.authorId == authorId && it.date == "Только что" }
        if (recentUserPosts >= 10) {
            return Result.failure(IllegalStateException("Вы достигли лимит публикаций 10 публикаций за последние 60 минут"))
        }

        if (text.trim().isEmpty() && imageUrls.isEmpty()) {
            return Result.failure(IllegalStateException("Добавьте текст или хотя бы одно изображение"))
        }

        val canDirectPublish = isOwner || community?.whoCanPublish == WhoCanPublishOption.ALL_MEMBERS

        val newPub = PublicationItem(
            id = "pub_" + System.currentTimeMillis(),
            communityId = communityId,
            authorId = authorId,
            date = "Только что",
            text = text.trim(),
            status = if (canDirectPublish) PublicationStatus.PUBLISHED else PublicationStatus.PENDING,
            isAnonymous = isAnonymous,
            imageUrls = imageUrls,
            catalogObjectIds = catalogObjectIds,
            collectionIds = collectionIds
        )

        _publications.update { listOf(newPub) + it }
        return Result.success(newPub)
    }
}
