package ru.shelf.client.android.data

data class PublicationComment(
    val id: String,
    val authorId: String,
    val text: String,
    val createdAt: Long,
    val replyToAuthorId: String? = null,
    val likes: Int = 0,
    val dislikes: Int = 0,
    val reactions: Map<String, PublicationReaction> = emptyMap(),
    val parentCommentId: String? = null,
    val editedAt: Long? = null
) {
    companion object {
        const val MAX_LENGTH = 2000

        fun validateText(text: String): CommentSubmissionResult? = when {
            text.length > MAX_LENGTH -> CommentSubmissionResult.TooLong
            CommunityValidation.containsDisallowedChars(text) -> CommentSubmissionResult.InvalidCharacters
            else -> null
        }
    }
}

enum class CommentSubmissionResult {
    Sent,
    TooLong,
    InvalidCharacters,
    RateLimited,
    PublicationDeleted,
    AccessDenied,
    Failed
}
