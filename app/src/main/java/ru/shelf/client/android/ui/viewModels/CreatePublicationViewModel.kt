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
import ru.shelf.client.android.data.CURRENT_USER_ID
import ru.shelf.client.android.data.CatalogObject
import ru.shelf.client.android.data.Collection
import ru.shelf.client.android.data.CollectionsRepository
import ru.shelf.client.android.data.CommunityValidation
import ru.shelf.client.android.data.CommunitiesRepository
import ru.shelf.client.android.data.PublicationItem
import ru.shelf.client.android.data.PublicationsRepository
import ru.shelf.client.android.data.WhoCanPublishOption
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
    val generalError: String? = null,
    val isLoading: Boolean = false,
    val isSuccess: Boolean = false
) {
    val charCount: Int
        get() = text.length

    val canPublish: Boolean
        get() = (text.trim().isNotEmpty() || imageUrls.isNotEmpty()) &&
            textError == null && generalError == null && !isLoading && !isCheckingImage
}

class CreatePublicationViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(CreatePublicationUiState())
    val uiState: StateFlow<CreatePublicationUiState> = _uiState.asStateFlow()

    fun load(communityId: String, isSuggestion: Boolean = false) {
        val community = CommunitiesRepository.getById(communityId)
        val collections = CollectionsRepository.getByOwner(CURRENT_USER_ID, CURRENT_USER_ID)
        val isOwner = community?.ownerId == CURRENT_USER_ID || community?.isOwner == true

        val initialError = when {
            isSuggestion && community?.allowProposals == false ->
                "Предложение публикаций в этом сообществе отключено"
            isSuggestion && !isOwner && community?.isMember == false ->
                "Предлагать публикации могут только участники сообщества"
            isSuggestion && PublicationsRepository.getPendingProposalsForCommunity(communityId).count { it.authorId == CURRENT_USER_ID } >= 5 ->
                "У вас уже 5 публикаций на проверке в этом сообществе. Дождитесь их рассмотрения"
            !isSuggestion && (!isOwner && community?.whoCanPublish == WhoCanPublishOption.OWNER_ONLY) ->
                "У вас нет права публиковать в этом сообществе"
            else -> null
        }

        _uiState.update {
            it.copy(
                communityId = communityId,
                communityTitle = community?.title ?: "Сообщество",
                allowAnonymousOption = community?.allowAnonymous ?: false,
                isSuggestion = isSuggestion,
                availableUserCollections = collections,
                generalError = initialError
            )
        }
    }

    fun onTextChange(value: String) {
        val textErr = when {
            value.length > 10000 -> "Текст не должен превышать 10 000 символов"
            CommunityValidation.containsDisallowedChars(value) -> "Текст содержит недопустимые символы"
            else -> null
        }

        _uiState.update {
            it.copy(
                text = value,
                textError = textErr,
                generalError = if (it.generalError?.contains("право") == true || it.generalError?.contains("отключено") == true || it.generalError?.contains("проверке") == true) it.generalError else null
            )
        }
    }

    fun onImagePicked(context: Context, uri: Uri?) {
        if (uri == null || _uiState.value.isCheckingImage || _uiState.value.isLoading) return
        _uiState.update { it.copy(isCheckingImage = true) }

        viewModelScope.launch {
            val error = withContext(Dispatchers.IO) {
                try {
                    CommunityValidation.validatePickedImage(context.applicationContext, uri, maxSizeMb = 10)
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
        if (current.size >= 5) {
            _uiState.update {
                it.copy(
                    catalogError = "Можно добавить не более 5 объектов",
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
                    catalogError = if (nextList.size >= 5) "Можно добавить не более 5 объектов" else null
                )
            }
        }
    }

    fun onRemoveCatalogObject(objectId: String) {
        _uiState.update {
            val nextList = it.attachedCatalogObjects.filterNot { obj -> obj.id == objectId }
            it.copy(
                attachedCatalogObjects = nextList,
                catalogError = if (nextList.size >= 5) "Можно добавить не более 5 объектов" else null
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
        if (current.size >= 3) {
            _uiState.update {
                it.copy(
                    collectionError = "Можно добавить не более 3 коллекций",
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
                    collectionError = if (nextList.size >= 3) "Можно добавить не более 3 коллекций" else null
                )
            }
        }
    }

    fun onRemoveCollection(collectionId: String) {
        _uiState.update {
            val nextList = it.attachedCollections.filterNot { col -> col.id == collectionId }
            it.copy(
                attachedCollections = nextList,
                collectionError = if (nextList.size >= 3) "Can add max 3 collections" else null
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
        if (state.isCheckingImage || state.isLoading) return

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
            val result = PublicationsRepository.createPublication(
                communityId = state.communityId,
                authorId = CURRENT_USER_ID,
                text = state.text,
                imageUrls = state.imageUrls,
                catalogObjectIds = state.attachedCatalogObjects.map { it.id },
                collectionIds = state.attachedCollections.map { it.id },
                isAnonymous = state.isAnonymous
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
