package ru.shelf.client.android.ui.viewModels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.shelf.client.android.data.CURRENT_USER_ID
import ru.shelf.client.android.data.CatalogObject
import ru.shelf.client.android.data.Collection
import ru.shelf.client.android.data.CollectionsRepository
import ru.shelf.client.android.data.CommunitiesRepository
import ru.shelf.client.android.data.PublicationItem
import ru.shelf.client.android.data.PublicationReaction
import ru.shelf.client.android.data.PublicationsRepository
import ru.shelf.client.android.data.UsersRepository
import ru.shelf.client.android.data.mockCatalogObjects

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
    currentUserId: String?
): PublicationCardUiState {
    if (publication == null) {
        return PublicationCardUiState(
            isLoading = false,
            actionFeedbackMessage = "Публикация не найдена",
            isActionError = true
        )
    }
    val community = CommunitiesRepository.getById(publication.communityId)
    val author = UsersRepository.getById(publication.authorId)
    val isAuthor = !currentUserId.isNullOrBlank() && publication.authorId == currentUserId
    val isCommunityOwner = !currentUserId.isNullOrBlank() && (
        community?.ownerId == currentUserId ||
            (community?.isOwner == true && currentUserId == CURRENT_USER_ID)
        )
    val reaction = PublicationsRepository.getUserReaction(publication.id, currentUserId)

    val objects = publication.catalogObjectIds
        .take(PublicationItem.MAX_CATALOG_OBJECTS)
        .map { objId ->
            val found = mockCatalogObjects.find { it.id == objId }
            if (found != null) AttachedCatalogObjectUi.Available(found)
            else AttachedCatalogObjectUi.Unavailable(objId)
        }

    val collections = publication.collectionIds
        .take(PublicationItem.MAX_COLLECTIONS)
        .map { colId ->
            val found = CollectionsRepository.getById(colId)
            if (found != null && CollectionsRepository.canView(found, currentUserId)) {
                AttachedCollectionUi.Available(
                    collection = found,
                    ownerName = UsersRepository.getById(found.ownerId)?.name
                )
            } else {
                AttachedCollectionUi.Unavailable(colId)
            }
        }

    return PublicationCardUiState(
        publication = publication,
        communityTitle = community?.title ?: "Сообщество",
        communityIsPrivate = community?.isPrivate ?: false,
        communityAvatarUrl = community?.avatarUrl,
        isCommunityOwner = isCommunityOwner,
        authorName = author?.name ?: "Пользователь",
        authorAvatarUrl = author?.avatarUrl,
        isAuthor = isAuthor,
        userReaction = reaction,
        attachedObjects = objects,
        attachedCollections = collections,
        isLoading = false
    )
}

class PublicationViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(PublicationCardUiState(isLoading = true))
    val uiState: StateFlow<PublicationCardUiState> = _uiState.asStateFlow()

    private var targetPublicationId: String? = null
    private var targetCurrentUserId: String? = CURRENT_USER_ID
    private var fallbackItem: PublicationItem? = null

    init {
        viewModelScope.launch {
            combine(
                PublicationsRepository.publications,
                PublicationsRepository.userReactions,
                CommunitiesRepository.communities
            ) { _, _, _ -> }.collect {
                refreshState()
            }
        }
    }

    fun load(
        publicationId: String,
        currentUserId: String? = CURRENT_USER_ID,
        fallbackPublication: PublicationItem? = null
    ) {
        val changed = targetPublicationId != publicationId ||
            targetCurrentUserId != currentUserId ||
            fallbackItem != fallbackPublication
        targetPublicationId = publicationId
        targetCurrentUserId = currentUserId
        fallbackItem = fallbackPublication
        if (changed || _uiState.value.publication == null) {
            refreshState()
        }
    }

    private fun refreshState() {
        val id = targetPublicationId ?: return
        val pub = PublicationsRepository.getById(id) ?: fallbackItem
        val next = buildPublicationCardUiState(pub, targetCurrentUserId)
        _uiState.update { prev ->
            next.copy(
                actionFeedbackMessage = prev.actionFeedbackMessage,
                isActionError = prev.isActionError,
                reactionSaveFailed = prev.reactionSaveFailed,
                isDeleteDialogVisible = prev.isDeleteDialogVisible
            )
        }
    }

    fun toggleLike() = saveReaction(PublicationsRepository::toggleLike)

    fun toggleDislike() = saveReaction(PublicationsRepository::toggleDislike)

    private fun saveReaction(toggle: (String, String?) -> Result<PublicationReaction>) {
        val id = targetPublicationId ?: return
        val result = toggle(id, targetCurrentUserId)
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
        val result = PublicationsRepository.withdrawPublication(id, targetCurrentUserId)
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
        val result = PublicationsRepository.deletePublication(id, targetCurrentUserId)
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
