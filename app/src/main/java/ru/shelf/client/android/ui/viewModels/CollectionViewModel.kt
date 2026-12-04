package ru.shelf.client.android.ui.viewModels

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import ru.shelf.client.android.data.Collection
import ru.shelf.client.android.data.CollectionsRepository
import ru.shelf.client.android.data.UsersRepository
import ru.shelf.client.android.ui.screens.collections.CollectionErrorType

data class CollectionUiState(
    val collection: Collection? = null,
    val ownerName: String = "",
    // null — гость (не авторизован)
    val currentUserId: String? = null,
    val query: String = "",
    val errorType: CollectionErrorType? = null,
    val isDeleteDialogVisible: Boolean = false,
    val isDeleteFailed: Boolean = false
) {
    val isOwner: Boolean
        get() = currentUserId != null &&
                collection?.ownerId == currentUserId
}

class CollectionViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(CollectionUiState())
    val uiState: StateFlow<CollectionUiState> = _uiState.asStateFlow()

    private var collectionId: String? = null

    fun loadCollection(id: String, viewerUserId: String?) {
        collectionId = id

        _uiState.update {
            it.copy(
                currentUserId = viewerUserId,
                query = "",
                isDeleteDialogVisible = false,
                isDeleteFailed = false
            )
        }

        syncFromRepository()
    }

    fun retry() {
        syncFromRepository()
    }

    private fun syncFromRepository() {
        val id = collectionId ?: return
        val viewerId = _uiState.value.currentUserId

        try {
            val collection = CollectionsRepository.getById(id)

            if (collection == null ||
                !CollectionsRepository.canView(collection, viewerId)
            ) {
                _uiState.update {
                    it.copy(
                        collection = null,
                        ownerName = "",
                        errorType = CollectionErrorType.NOT_FOUND
                    )
                }
                return
            }

            val ownerName = UsersRepository
                .getById(collection.ownerId)
                ?.name
                ?: "Неизвестный пользователь"

            _uiState.update {
                it.copy(
                    collection = collection,
                    ownerName = ownerName,
                    errorType = null
                )
            }

        } catch (e: Exception) {
            _uiState.update {
                it.copy(errorType = CollectionErrorType.LOAD_FAILED)
            }
        }
    }

    fun onQueryChange(query: String) {
        _uiState.update {
            it.copy(query = query)
        }
    }

    fun onDeleteClick() {
        _uiState.update {
            it.copy(
                isDeleteDialogVisible = true,
                isDeleteFailed = false
            )
        }
    }

    fun onDeleteDismiss() {
        _uiState.update {
            it.copy(isDeleteDialogVisible = false)
        }
    }

    fun confirmDelete(onDeleted: (String) -> Unit) {
        val collection = _uiState.value.collection ?: return

        val isDeleted = CollectionsRepository.deleteCollection(collection.id)

        if (isDeleted) {
            _uiState.update {
                it.copy(
                    collection = null,
                    isDeleteDialogVisible = false,
                    isDeleteFailed = false
                )
            }

            onDeleted(collection.name)
        } else {
            _uiState.update {
                it.copy(isDeleteFailed = true)
            }
        }
    }
}