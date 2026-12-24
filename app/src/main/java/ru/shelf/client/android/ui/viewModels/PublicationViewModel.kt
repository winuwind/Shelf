package ru.shelf.client.android.ui.viewModels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.shelf.client.android.data.CatalogObject
import ru.shelf.client.android.data.Collection
import ru.shelf.client.android.data.CommunitiesRepository
import ru.shelf.client.android.data.PublicationComment
import ru.shelf.client.android.data.PublicationDataSource
import ru.shelf.client.android.data.PublicationItem
import ru.shelf.client.android.data.PublicationReaction
import ru.shelf.client.android.data.PublicationStatus
import ru.shelf.client.android.data.PublicationsRepository
import ru.shelf.client.android.data.isOwnedBy
import ru.shelf.client.android.network.NetworkClient
import ru.shelf.client.android.network.TokenManager
import ru.shelf.client.android.network.community.CommentResponseDto
import ru.shelf.client.android.network.community.PostResponseDto

sealed interface AttachedCatalogObjectUi {
    data class Available(val catalogObject: CatalogObject) : AttachedCatalogObjectUi
    data class Unavailable(val id: String) : AttachedCatalogObjectUi
}

sealed interface AttachedCollectionUi {
    data class Available(val collection: Collection, val ownerName: String?) : AttachedCollectionUi
    data class Unavailable(val id: String) : AttachedCollectionUi
}

data class PublicationCardUiState(
    val publication: PublicationItem? = null,
    val communityTitle: String = "",
    val communityIsPrivate: Boolean = false,
    val communityAvatarUrl: String? = null,
    val isCommunityOwner: Boolean = false,
    val authorName: String = "",
    val authorAvatarUrl: String? = null,
    val isAuthor: Boolean = false,
    val userReaction: PublicationReaction = PublicationReaction.NONE,
    val attachedObjects: List<AttachedCatalogObjectUi> = emptyList(),
    val attachedCollections: List<AttachedCollectionUi> = emptyList(),
    val isLoading: Boolean = false,
    val actionFeedbackMessage: String? = null,
    val isActionError: Boolean = false,
    val reactionSaveFailed: Boolean = false,
    val isDeleteDialogVisible: Boolean = false
)

fun buildPublicationCardUiState(
    publication: PublicationItem?,
    currentUserId: String?,
    reaction: PublicationReaction = PublicationReaction.NONE
): PublicationCardUiState {
    if (publication == null) {
        return PublicationCardUiState(
            isLoading = false,
            actionFeedbackMessage = "Публикация не найдена",
            isActionError = true
        )
    }
    val community = CommunitiesRepository.getById(publication.communityId)
    val isAuthor = !currentUserId.isNullOrBlank() && publication.authorId == currentUserId
    val isCommunityOwner = community?.isOwnedBy(currentUserId) == true

    return PublicationCardUiState(
        publication = publication,
        communityTitle = community?.title ?: "Сообщество",
        communityIsPrivate = community?.isPrivate ?: false,
        communityAvatarUrl = community?.avatarUrl,
        isCommunityOwner = isCommunityOwner,
        authorName = "Пользователь",
        authorAvatarUrl = null,
        isAuthor = isAuthor,
        userReaction = reaction,
        attachedObjects = emptyList(),
        attachedCollections = emptyList(),
        isLoading = false
    )
}

class PublicationViewModel(
    private val publications: PublicationDataSource = PublicationsRepository
) : ViewModel() {
    private val _uiState = MutableStateFlow(PublicationCardUiState(isLoading = true))
    val uiState: StateFlow<PublicationCardUiState> = _uiState.asStateFlow()

    private var targetPublicationId: String? = null
    private var targetCurrentUserId: String? = null

    init {
        viewModelScope.launch {
            combine(
                publications.snapshots,
                CommunitiesRepository.communities
            ) { _, _ -> }.collect {
                refreshState()
            }
        }
    }

    fun load(
        publicationId: String,
        currentUserId: String?
    ) {
        val changed = targetPublicationId != publicationId || targetCurrentUserId != currentUserId
        targetPublicationId = publicationId
        targetCurrentUserId = currentUserId
        if (changed || _uiState.value.publication == null) {
            refreshState()
        }
    }

    private fun refreshState() {
        val id = targetPublicationId ?: return
        val currentUserId = targetCurrentUserId

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val token = TokenManager.authHeader
            try {
                val res = NetworkClient.communityServiceApi.getPostDetail(
                    postId = id,
                    userBearerHeader = token
                )
                if (res.isSuccessful && res.body() != null) {
                    val dto = res.body()!!
                    var loadedComments: List<PublicationComment> = emptyList()
                    if (dto.commentCount > 0) {
                        try {
                            val resComments = NetworkClient.communityServiceApi.getPostComments(
                                postId = id,
                                limit = 100,
                                userBearerHeader = token
                            )
                            if (resComments.isSuccessful && resComments.body() != null) {
                                loadedComments = resComments.body()!!.items.map { mapCommentDtoToPublicationComment(it) }
                            }
                        } catch (e: Exception) {
                            // Ignore
                        }
                    }
                    val pubItem = mapPostDtoToPublicationItem(dto, loadedComments)
                    val next = buildPublicationCardUiState(pubItem, currentUserId)
                    _uiState.update { prev ->
                        next.copy(
                            actionFeedbackMessage = prev.actionFeedbackMessage,
                            isActionError = prev.isActionError,
                            reactionSaveFailed = prev.reactionSaveFailed,
                            isDeleteDialogVisible = prev.isDeleteDialogVisible,
                            isLoading = false
                        )
                    }
                    return@launch
                }
            } catch (e: Exception) {
                // Ignore
            }

            val snapshot = publications.snapshots.value
            val pub = snapshot.publications.find { it.id == id }
            val next = buildPublicationCardUiState(pub, currentUserId, snapshot.reactionFor(id, currentUserId))
            _uiState.update { prev ->
                next.copy(
                    actionFeedbackMessage = prev.actionFeedbackMessage,
                    isActionError = prev.isActionError,
                    reactionSaveFailed = prev.reactionSaveFailed,
                    isDeleteDialogVisible = prev.isDeleteDialogVisible,
                    isLoading = false
                )
            }
        }
    }

    private fun mapCommentDtoToPublicationComment(dto: CommentResponseDto): PublicationComment {
        val timestamp = try {
            java.time.Instant.parse(dto.createdAt).toEpochMilli()
        } catch (e: Exception) {
            System.currentTimeMillis()
        }
        return PublicationComment(
            id = dto.id,
            authorId = dto.authorId,
            text = dto.text,
            createdAt = timestamp
        )
    }

    private fun mapPostDtoToPublicationItem(
        dto: PostResponseDto,
        comments: List<PublicationComment> = emptyList()
    ): PublicationItem {
        return PublicationItem(
            id = dto.id,
            communityId = dto.communityId,
            authorId = dto.authorId,
            date = dto.createdAt,
            text = dto.text ?: "",
            imageUrls = if (dto.imageUrl != null) listOf(dto.imageUrl) else emptyList(),
            catalogObjectIds = if (dto.catalogObject != null) listOf(dto.catalogObject.id.toString()) else emptyList(),
            commentsCount = dto.commentCount,
            comments = comments,
            status = PublicationStatus.PUBLISHED
        )
    }

    fun toggleLike() = saveReaction(PublicationReaction.LIKE)

    fun toggleDislike() = saveReaction(PublicationReaction.DISLIKE)

    private fun saveReaction(reaction: PublicationReaction) {
        val id = targetPublicationId ?: return
        val result = publications.toggleReaction(id, targetCurrentUserId, reaction)
        val requiresSignIn = targetCurrentUserId.isNullOrBlank()
        _uiState.update {
            it.copy(
                reactionSaveFailed = result.isFailure && !requiresSignIn,
                actionFeedbackMessage = if (requiresSignIn) result.exceptionOrNull()?.message else null,
                isActionError = requiresSignIn && result.isFailure
            )
        }
    }

    fun withdrawPublication() {
        val id = targetPublicationId ?: return
        val result = publications.withdrawPublication(id, targetCurrentUserId)
        result.onSuccess {
            _uiState.update {
                it.copy(
                    actionFeedbackMessage = "Публикация отозвана",
                    isActionError = false
                )
            }
        }.onFailure { err ->
            _uiState.update {
                it.copy(
                    actionFeedbackMessage = err.message ?: "Не удалось отозвать публикацию",
                    isActionError = true
                )
            }
        }
    }

    fun showDeleteDialog(show: Boolean) {
        _uiState.update { it.copy(isDeleteDialogVisible = show) }
    }

    fun confirmDelete() {
        _uiState.update { it.copy(isDeleteDialogVisible = false) }
        deletePublication()
    }

    fun deletePublication() {
        val id = targetPublicationId ?: return
        val result = publications.deletePublication(id, targetCurrentUserId)
        result.onSuccess {
            _uiState.update {
                it.copy(
                    actionFeedbackMessage = "Публикация успешно удалена",
                    isActionError = false
                )
            }
        }.onFailure { err ->
            _uiState.update {
                it.copy(
                    actionFeedbackMessage = err.message ?: "Не удалось удалить публикацию. Попробуйте позже",
                    isActionError = true
                )
            }
        }
    }

    fun clearActionFeedback() {
        _uiState.update { it.copy(actionFeedbackMessage = null, isActionError = false) }
    }
}
