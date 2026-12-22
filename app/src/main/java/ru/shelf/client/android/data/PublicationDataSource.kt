package ru.shelf.client.android.data

import kotlinx.coroutines.flow.StateFlow


interface PublicationDataSource {
    val snapshots: StateFlow<PublicationSnapshot>

    fun getById(publicationId: String): PublicationItem? =
        snapshots.value.publications.find { it.id == publicationId }

    fun getPublishedForCommunity(communityId: String): List<PublicationItem> =
        snapshots.value.publications.filter { it.communityId == communityId && it.status == PublicationStatus.PUBLISHED }

    fun getPendingProposalsForCommunity(communityId: String): List<PublicationItem> =
        snapshots.value.publications.filter { it.communityId == communityId && it.status == PublicationStatus.PENDING }

    fun getMyProposalsForCommunity(communityId: String, userId: String?): List<PublicationItem>
    fun createPublication(draft: PublicationDraft): Result<PublicationItem>
    fun toggleReaction(publicationId: String, userId: String?, reaction: PublicationReaction): Result<PublicationReaction>
    fun withdrawPublication(publicationId: String, userId: String?): Result<Unit>
    fun deletePublication(publicationId: String, userId: String?): Result<Unit>
    fun moderateProposal(communityId: String, publicationId: String, moderatorId: String?, decision: ProposalDecision): Result<Unit>

    fun submitComment(publicationId: String, comment: PublicationComment): CommentSubmissionResult
    fun editComment(publicationId: String, commentId: String, userId: String, text: String): CommentSubmissionResult
    fun reactToComment(publicationId: String, commentId: String, userId: String, reaction: PublicationReaction): Boolean
    fun deleteComment(publicationId: String, commentId: String, userId: String)
}

data class PublicationSnapshot(
    val publications: List<PublicationItem> = emptyList(),
    private val reactions: Map<Pair<String, String>, PublicationReaction> = emptyMap()
) {
    fun reactionFor(publicationId: String, userId: String?): PublicationReaction =
        userId?.let { reactions[it to publicationId] } ?: PublicationReaction.NONE

    internal fun withReaction(publicationId: String, userId: String, reaction: PublicationReaction): PublicationSnapshot {
        val key = userId to publicationId
        return copy(reactions = if (reaction == PublicationReaction.NONE) reactions - key else reactions + (key to reaction))
    }
}

enum class PublicationMode { Direct, Proposal }

sealed interface ProposalDecision {
    data object Approve : ProposalDecision
    data class Reject(val reason: String?) : ProposalDecision
}

data class PublicationDraft(
    val communityId: String,
    val authorId: String,
    val mode: PublicationMode,
    val text: String,
    val imageUrls: List<String> = emptyList(),
    val catalogObjectIds: List<String> = emptyList(),
    val collectionIds: List<String> = emptyList(),
    val isAnonymous: Boolean = false
)
