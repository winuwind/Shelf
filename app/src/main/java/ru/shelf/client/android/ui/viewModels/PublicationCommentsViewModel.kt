package ru.shelf.client.android.ui.viewModels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import java.util.UUID
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.shelf.client.android.data.CommentSubmissionResult
import ru.shelf.client.android.data.PublicationComment
import ru.shelf.client.android.data.PublicationDataSource
import ru.shelf.client.android.data.PublicationReaction
import ru.shelf.client.android.data.PublicationsRepository
import ru.shelf.client.android.network.NetworkClient
import ru.shelf.client.android.network.TokenManager
import ru.shelf.client.android.network.community.CreateCommentRequestDto

data class CommentEditUiState(
    val original: PublicationComment,
    val draft: String = original.text,
    val feedback: CommentSubmissionResult? = null
)

data class PublicationCommentsUiState(
    val comments: List<PublicationComment> = emptyList(),
    val isLoading: Boolean = false,
    val draft: String = "",
    val replyTo: PublicationComment? = null,
    val replyDraft: String = "",
    val replyFeedback: CommentSubmissionResult? = null,
    val edit: CommentEditUiState? = null,
    val sort: PublicationCommentSort = PublicationCommentSort.Oldest,
    val visibleCount: Int = 2,
    val visibleReplyCounts: Map<String, Int> = emptyMap(),
    val lastSubmittedCommentId: String? = null,
    val failedReactionCommentId: String? = null,
    val submissionFeedback: CommentSubmissionResult? = null,
    val bannerMessage: String? = null,
    val bannerKey: Int = 0
) {
    val draftError: CommentSubmissionResult?
        get() = PublicationComment.validateText(draft)
}

class PublicationCommentsViewModel(
    private val publications: PublicationDataSource = PublicationsRepository
) : ViewModel() {
    private val _uiState = MutableStateFlow(PublicationCommentsUiState())
    val uiState = _uiState.asStateFlow()

    fun loadComments(publicationId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            try {
                val token = TokenManager.authHeader
                val response = NetworkClient.communityServiceApi.getPostComments(
                    postId = publicationId,
                    limit = 100,
                    userBearerHeader = token
                )
                if (response.isSuccessful && response.body() != null) {
                    val items = response.body()!!.items.map { dto ->
                        val timestamp = try {
                            java.time.Instant.parse(dto.createdAt).toEpochMilli()
                        } catch (e: Exception) {
                            System.currentTimeMillis()
                        }
                        PublicationComment(
                            id = dto.id,
                            authorId = dto.authorId,
                            text = dto.text,
                            createdAt = timestamp
                        )
                    }
                    _uiState.update { it.copy(comments = items, isLoading = false) }
                    return@launch
                }
            } catch (e: Exception) {
                // Ignore
            }
            _uiState.update { it.copy(isLoading = false) }
        }
    }

    fun setComments(comments: List<PublicationComment>) {
        _uiState.update { it.copy(comments = comments) }
    }

    fun changeDraft(value: String) {
        _uiState.update { it.copy(draft = value, submissionFeedback = null) }
    }

    fun replyTo(comment: PublicationComment?) {
        _uiState.update {
            if (it.replyTo?.id == comment?.id) it
            else it.copy(replyTo = comment, replyDraft = "", replyFeedback = null, edit = null)
        }
    }

    fun changeReplyDraft(value: String) {
        _uiState.update { it.copy(replyDraft = value, replyFeedback = null) }
    }

    fun editComment(comment: PublicationComment?) {
        _uiState.update {
            if (it.edit?.original?.id == comment?.id) it
            else it.copy(
                edit = comment?.let { item -> CommentEditUiState(item) },
                replyTo = null,
                replyDraft = "",
                replyFeedback = null
            )
        }
    }

    fun changeEditDraft(value: String) {
        _uiState.update { it.copy(edit = it.edit?.copy(draft = value, feedback = null)) }
    }

    fun saveEdit(publicationId: String, userId: String) {
        val edit = _uiState.value.edit ?: return
        val text = edit.draft.trim()
        if (text.isEmpty() || text == edit.original.text || PublicationComment.validateText(edit.draft) != null) return

        val result = publications.editComment(publicationId, edit.original.id, userId, text)
        _uiState.update {
            it.copy(edit = if (result == CommentSubmissionResult.Sent) null else edit.copy(feedback = result))
        }
    }

    fun selectSort(sort: PublicationCommentSort) {
        _uiState.update { if (it.sort == sort) it else it.copy(sort = sort, visibleCount = PAGE_SIZE) }
    }

    fun loadMoreReplies(threadId: String) {
        _uiState.update { state ->
            val nextCount = state.visibleReplyCounts.getOrDefault(threadId, REPLY_PAGE_SIZE) + REPLY_PAGE_SIZE
            state.copy(visibleReplyCounts = state.visibleReplyCounts + (threadId to nextCount))
        }
    }

    fun loadMore() {
        _uiState.update { it.copy(visibleCount = it.visibleCount + PAGE_SIZE) }
    }

    fun submit(publicationId: String, userId: String) {
        sendComment(publicationId, userId, _uiState.value.draft, parent = null)
    }

    fun submitReply(publicationId: String, userId: String) {
        val state = _uiState.value
        val parent = state.replyTo ?: return
        sendComment(publicationId, userId, state.replyDraft, parent)
    }

    private fun sendComment(publicationId: String, userId: String, draft: String, parent: PublicationComment?) {
        val text = draft.trim()
        if (text.isEmpty() || PublicationComment.validateText(draft) != null) return

        viewModelScope.launch {
            val token = TokenManager.authHeader
            if (token != null) {
                try {
                    val res = NetworkClient.communityServiceApi.createComment(
                        postId = publicationId,
                        userBearerHeader = token,
                        body = CreateCommentRequestDto(text = text)
                    )
                    if (res.isSuccessful && res.body() != null) {
                        val dto = res.body()!!
                        val timestamp = try {
                            java.time.Instant.parse(dto.createdAt).toEpochMilli()
                        } catch (e: Exception) {
                            System.currentTimeMillis()
                        }
                        val newComment = PublicationComment(
                            id = dto.id,
                            authorId = dto.authorId,
                            text = dto.text,
                            createdAt = timestamp,
                            replyToAuthorId = parent?.authorId,
                            parentCommentId = parent?.id
                        )
                        publications.submitComment(publicationId, newComment)
                        _uiState.update { state ->
                            val updatedComments = state.comments + newComment
                            if (parent == null) {
                                state.copy(
                                    comments = updatedComments,
                                    draft = "",
                                    lastSubmittedCommentId = newComment.id,
                                    submissionFeedback = CommentSubmissionResult.Sent,
                                    bannerMessage = "Комментарий отправлен",
                                    bannerKey = state.bannerKey + 1
                                )
                            } else {
                                state.copy(
                                    comments = updatedComments,
                                    replyTo = null,
                                    replyDraft = "",
                                    replyFeedback = null,
                                    lastSubmittedCommentId = newComment.id,
                                    bannerMessage = "Комментарий отправлен",
                                    bannerKey = state.bannerKey + 1
                                )
                            }
                        }
                        return@launch
                    }
                } catch (e: Exception) {
                    // Ignore
                }
            }

            val comment = PublicationComment(
                id = UUID.randomUUID().toString(),
                authorId = userId,
                text = text,
                createdAt = System.currentTimeMillis(),
                replyToAuthorId = parent?.authorId,
                parentCommentId = parent?.id
            )
            val result = publications.submitComment(publicationId, comment)
            _uiState.update { state ->
                when {
                    parent == null && result == CommentSubmissionResult.Sent -> state.copy(
                        comments = state.comments + comment,
                        draft = "",
                        lastSubmittedCommentId = comment.id,
                        submissionFeedback = result,
                        bannerMessage = "Комментарий отправлен",
                        bannerKey = state.bannerKey + 1
                    )
                    parent == null -> state.copy(submissionFeedback = result)
                    result == CommentSubmissionResult.Sent -> state.copy(
                        comments = state.comments + comment,
                        replyTo = null,
                        replyDraft = "",
                        replyFeedback = null,
                        lastSubmittedCommentId = comment.id,
                        bannerMessage = "Комментарий отправлен",
                        bannerKey = state.bannerKey + 1
                    )
                    else -> state.copy(replyFeedback = result)
                }
            }
        }
    }

    fun clearBanner() {
        _uiState.update { it.copy(bannerMessage = null) }
    }

    fun react(publicationId: String, commentId: String, userId: String, reaction: PublicationReaction) {
        val saved = publications.reactToComment(publicationId, commentId, userId, reaction)
        _uiState.update { it.copy(failedReactionCommentId = if (saved) null else commentId) }
    }

    fun delete(publicationId: String, commentId: String, userId: String) {
        viewModelScope.launch {
            val token = TokenManager.authHeader
            if (token != null) {
                try {
                    val res = NetworkClient.communityServiceApi.deleteComment(
                        commentId = commentId,
                        userBearerHeader = token
                    )
                    if (res.isSuccessful) {
                        publications.deleteComment(publicationId, commentId, userId)
                        _uiState.update { state ->
                            state.copy(
                                comments = state.comments.filterNot { it.id == commentId },
                                bannerMessage = "Комментарий удалён",
                                bannerKey = state.bannerKey + 1
                            )
                        }
                        if (_uiState.value.replyTo?.id == commentId) replyTo(null)
                        if (_uiState.value.edit?.original?.id == commentId) editComment(null)
                        return@launch
                    }
                } catch (e: Exception) {
                    // Ignore
                }
            }

            publications.deleteComment(publicationId, commentId, userId)
            _uiState.update { state ->
                state.copy(
                    comments = state.comments.filterNot { it.id == commentId },
                    bannerMessage = "Комментарий удалён",
                    bannerKey = state.bannerKey + 1
                )
            }
            if (_uiState.value.replyTo?.id == commentId) replyTo(null)
            if (_uiState.value.edit?.original?.id == commentId) editComment(null)
        }
    }

    companion object {
        private const val PAGE_SIZE = 2
        internal const val REPLY_PAGE_SIZE = 3
    }
}
