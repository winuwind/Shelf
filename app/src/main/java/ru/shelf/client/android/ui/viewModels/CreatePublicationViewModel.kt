package ru.shelf.client.android.ui.viewModels

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import kotlinx.coroutines.Dispatchers
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ru.shelf.client.android.data.CatalogObject
import ru.shelf.client.android.data.Collection
import ru.shelf.client.android.data.CollectionsRepository
import ru.shelf.client.android.data.CommunityValidation
import ru.shelf.client.android.data.CommunitiesRepository
import ru.shelf.client.android.data.PublicationItem
import ru.shelf.client.android.data.PublicationsRepository
import ru.shelf.client.android.data.PublicationDataSource
import ru.shelf.client.android.data.PublicationDraft
import ru.shelf.client.android.data.PublicationMode
import ru.shelf.client.android.data.PublicationRules
import ru.shelf.client.android.data.publicationModeFor
import ru.shelf.client.android.data.mockCatalogObjects

data class CreatePublicationUiState(
    val communityId: String = "",
    val communityTitle: String = "",
    val allowAnonymousOption: Boolean = false,
    val isSuggestion: Boolean = false,
    val text: String = "",
    val textError: String? = null,
    val imageUrls: List<String> = emptyList(),
    val attachedCatalogObjects: List<CatalogObject> = emptyList(),
    val attachedCollections: List<Collection> = emptyList(),
    val unavailableObjectError: Boolean = false,
    val unavailableCollectionError: Boolean = false,
    val isAnonymous: Boolean = false,
    val catalogSearchQuery: String = "",
    val catalogSearchResults: List<CatalogObject> = emptyList(),
    val isCatalogSearchActive: Boolean = false,
    val availableUserCollections: List<Collection> = emptyList(),
    val isCollectionSelectorOpen: Boolean = false,
    val isCancelDialogVisible: Boolean = false,
    val isCheckingImage: Boolean = false,
    val imageError: String? = null,
    val imageErrorsList: List<String> = emptyList(),
    val catalogError: String? = null,
    val collectionError: String? = null,
    val accessError: String? = null,
    val generalError: String? = null,
    val isLoading: Boolean = false,
    val isSuccess: Boolean = false
) {
    val charCount: Int
        get() = text.length

    val canPublish: Boolean
        get() = (text.trim().isNotEmpty() || imageUrls.isNotEmpty()) &&
            textError == null && accessError == null && !isLoading && !isCheckingImage
}

class CreatePublicationViewModel(
    private val publications: PublicationDataSource = PublicationsRepository
) : ViewModel() {
    private var authorId: String? = null

    private val _uiState = MutableStateFlow(CreatePublicationUiState())
    val uiState: StateFlow<CreatePublicationUiState> = _uiState.asStateFlow()

    fun load(communityId: String, isSuggestion: Boolean, currentUserId: String?) {
        authorId = currentUserId
        val community = CommunitiesRepository.getById(communityId)
        val mode = if (isSuggestion) PublicationMode.Proposal else PublicationMode.Direct
        val accessError = when {
            currentUserId == null -> "Войдите, чтобы опубликовать запись"
            community == null -> "Сообщество не найдено"
            community.publicationModeFor(currentUserId) != mode -> "У вас нет права публиковать в этом режиме"
            isSuggestion && publications.getPendingProposalsForCommunity(communityId).count { it.authorId == currentUserId } >=
                PublicationRules.MAX_PENDING_PROPOSALS ->
                "В этом сообществе уже ${PublicationRules.MAX_PENDING_PROPOSALS} ваших публикаций на проверке"
            else -> null
        }

        _uiState.update {
            it.copy(
                communityId = communityId,
                communityTitle = community?.title ?: "Сообщество",
                allowAnonymousOption = community?.allowAnonymous ?: false,
                isSuggestion = isSuggestion,
                availableUserCollections = currentUserId?.let { id -> CollectionsRepository.getByOwner(id, id) }.orEmpty(),
                accessError = accessError
            )
        }
    }

    fun onTextChange(value: String) {
        _uiState.update { it.copy(text = value, textError = PublicationRules.textError(value), generalError = null) }
    }

    fun onImagePicked(context: Context, uri: Uri?) {
        if (uri == null || _uiState.value.isCheckingImage || _uiState.value.isLoading) return
        _uiState.update { it.copy(isCheckingImage = true) }

        viewModelScope.launch {
            val error = withContext(Dispatchers.IO) {
                try {
                    CommunityValidation.validatePickedImage(context.applicationContext, uri, maxSizeMb = PublicationRules.MAX_IMAGE_SIZE_MB)
                } catch (_: SecurityException) {
                    "Не удалось открыть выбранное изображение"
                }
            }

            _uiState.update { state ->
                val imageError = error ?: if (state.imageUrls.size >= PublicationItem.MAX_IMAGES) {
                    "Можно добавить не более ${PublicationItem.MAX_IMAGES} изображений"
                } else {
                    null
                }
                state.copy(
                    isCheckingImage = false,
                    imageError = imageError,
                    imageUrls = if (imageError == null) state.imageUrls + uri.toString() else state.imageUrls
                )
            }
        }
    }

    fun onRemoveImage(index: Int) {
        val current = _uiState.value.imageUrls
        if (index in current.indices) {
            _uiState.update {
                it.copy(
                    imageUrls = current.toMutableList().apply { removeAt(index) },
                    imageError = null
                )
            }
        }
    }

    fun onCatalogSearchQueryChange(query: String) {
        val trimmed = query.trim()
        val results = if (trimmed.length >= 2) {
            val attachedIds = _uiState.value.attachedCatalogObjects.map { obj -> obj.id }
            mockCatalogObjects.filter { obj ->
                obj.id !in attachedIds &&
                    (obj.title.contains(trimmed, ignoreCase = true) ||
                        obj.description.contains(trimmed, ignoreCase = true) ||
                        obj.category.name.contains(trimmed, ignoreCase = true))
            }
        } else {
            emptyList()
        }

        _uiState.update {
            it.copy(
                catalogSearchQuery = query,
                catalogSearchResults = results,
                isCatalogSearchActive = trimmed.length >= 2
            )
        }
    }

    fun onAttachCatalogObject(catalogObject: CatalogObject) {
        val current = _uiState.value.attachedCatalogObjects
        if (current.size >= PublicationItem.MAX_CATALOG_OBJECTS) {
            _uiState.update {
                it.copy(
                    catalogError = "Можно добавить не более ${PublicationItem.MAX_CATALOG_OBJECTS} объектов",
                    catalogSearchQuery = "",
                    catalogSearchResults = emptyList(),
                    isCatalogSearchActive = false
                )
            }
            return
        }

        if (current.none { it.id == catalogObject.id }) {
            val nextList = current + catalogObject
            _uiState.update {
                it.copy(
                    attachedCatalogObjects = nextList,
                    catalogSearchQuery = "",
                    catalogSearchResults = emptyList(),
                    isCatalogSearchActive = false,
                    catalogError = if (nextList.size >= PublicationItem.MAX_CATALOG_OBJECTS) "Можно добавить не более ${PublicationItem.MAX_CATALOG_OBJECTS} объектов" else null
                )
            }
        }
    }

    fun onRemoveCatalogObject(objectId: String) {
        _uiState.update {
            val nextList = it.attachedCatalogObjects.filterNot { obj -> obj.id == objectId }
            it.copy(
                attachedCatalogObjects = nextList,
                catalogError = if (nextList.size >= PublicationItem.MAX_CATALOG_OBJECTS) "Можно добавить не более ${PublicationItem.MAX_CATALOG_OBJECTS} объектов" else null
            )
        }
    }

    fun toggleCollectionSelector(open: Boolean? = null) {
        _uiState.update {
            it.copy(isCollectionSelectorOpen = open ?: !it.isCollectionSelectorOpen)
        }
    }

    fun onAttachCollection(collection: Collection) {
        val current = _uiState.value.attachedCollections
        if (current.size >= PublicationItem.MAX_COLLECTIONS) {
            _uiState.update {
                it.copy(
                    collectionError = "Можно добавить не более ${PublicationItem.MAX_COLLECTIONS} коллекций",
                    isCollectionSelectorOpen = false
                )
            }
            return
        }

        if (current.none { it.id == collection.id }) {
            val nextList = current + collection
            _uiState.update {
                it.copy(
                    attachedCollections = nextList,
                    isCollectionSelectorOpen = false,
                    collectionError = if (nextList.size >= PublicationItem.MAX_COLLECTIONS) "Можно добавить не более ${PublicationItem.MAX_COLLECTIONS} коллекций" else null
                )
            }
        }
    }

    fun onRemoveCollection(collectionId: String) {
        _uiState.update {
            val nextList = it.attachedCollections.filterNot { col -> col.id == collectionId }
            it.copy(
                attachedCollections = nextList,
                collectionError = if (nextList.size >= PublicationItem.MAX_COLLECTIONS) "Можно добавить не более ${PublicationItem.MAX_COLLECTIONS} коллекций" else null
            )
        }
    }

    fun onAnonymousToggle(isAnonymous: Boolean) {
        _uiState.update {
            it.copy(isAnonymous = isAnonymous)
        }
    }

    fun showCancelDialog(show: Boolean) {
        _uiState.update { it.copy(isCancelDialogVisible = show) }
    }

    fun publish(onSuccess: () -> Unit) {
        val state = _uiState.value
        val userId = authorId ?: return
        if (state.accessError != null || state.isCheckingImage || state.isLoading) return

        if (state.text.trim().isEmpty() && state.imageUrls.isEmpty()) {
            _uiState.update {
                it.copy(
                    textError = "Добавьте текст",
                    generalError = "Добавьте текст или хотя бы одно изображение"
                )
            }
            return
        }

        if (state.textError != null) return

        _uiState.update { it.copy(isLoading = true, generalError = null) }

        viewModelScope.launch {
            val result = publications.createPublication(
                PublicationDraft(
                    communityId = state.communityId,
                    authorId = userId,
                    mode = if (state.isSuggestion) PublicationMode.Proposal else PublicationMode.Direct,
                    text = state.text,
                    imageUrls = state.imageUrls,
                    catalogObjectIds = state.attachedCatalogObjects.map { it.id },
                    collectionIds = state.attachedCollections.map { it.id },
                    isAnonymous = state.isAnonymous
                )
            )

            result.onSuccess {
                _uiState.update { s -> s.copy(isLoading = false, isSuccess = true) }
                onSuccess()
            }.onFailure { err ->
                _uiState.update { s ->
                    s.copy(
                        isLoading = false,
                        generalError = err.message ?: "Не удалось опубликовать. Попробуйте позже"
                    )
                }
            }
        }
    }
}
