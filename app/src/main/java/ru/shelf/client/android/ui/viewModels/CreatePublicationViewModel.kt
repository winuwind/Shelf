package ru.shelf.client.android.ui.viewModels

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import ru.shelf.client.android.data.CatalogObject
import ru.shelf.client.android.data.Category
import ru.shelf.client.android.data.Collection
import ru.shelf.client.android.data.CommunityValidation
import ru.shelf.client.android.data.PublicationRules
import ru.shelf.client.android.network.NetworkClient
import ru.shelf.client.android.network.TokenManager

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

class CreatePublicationViewModel : ViewModel() {
    private var authorId: String? = null

    private val _uiState = MutableStateFlow(CreatePublicationUiState())
    val uiState: StateFlow<CreatePublicationUiState> = _uiState.asStateFlow()

    fun load(communityId: String, isSuggestion: Boolean, currentUserId: String?) {
        authorId = currentUserId
        viewModelScope.launch {
            try {
                val token = TokenManager.authHeader
                val res = NetworkClient.communityServiceApi.getCommunityDetail(communityId, token)
                if (res.isSuccessful && res.body() != null) {
                    val dto = res.body()!!
                    _uiState.update {
                        it.copy(
                            communityId = communityId,
                            communityTitle = dto.name,
                            allowAnonymousOption = false,
                            isSuggestion = isSuggestion,
                            accessError = if (currentUserId == null) "Войдите, чтобы опубликовать запись" else null
                        )
                    }
                    return@launch
                }
            } catch (e: Exception) {
                // Ignore
            }

            _uiState.update {
                it.copy(
                    communityId = communityId,
                    communityTitle = "Сообщество",
                    isSuggestion = isSuggestion,
                    accessError = if (currentUserId == null) "Войдите, чтобы опубликовать запись" else null
                )
            }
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
                val imageError = error ?: if (state.imageUrls.isNotEmpty()) {
                    "Можно добавить не более 1 изображения"
                } else {
                    null
                }
                state.copy(
                    isCheckingImage = false,
                    imageError = imageError,
                    imageUrls = if (imageError == null) listOf(uri.toString()) else state.imageUrls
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
        _uiState.update { it.copy(catalogSearchQuery = query) }
        val trimmed = query.trim()
        if (trimmed.length < 2) {
            _uiState.update { it.copy(catalogSearchResults = emptyList(), isCatalogSearchActive = false) }
            return
        }

        viewModelScope.launch {
            try {
                val token = TokenManager.authHeader
                val response = NetworkClient.catalogServiceApi.getCatalogObjects(query = trimmed, limit = 20)
                if (response.isSuccessful && response.body() != null) {
                    val attachedIds = _uiState.value.attachedCatalogObjects.map { obj -> obj.id }.toSet()
                    val mapped = response.body()!!.items.map { dto ->
                        CatalogObject(
                            id = dto.id,
                            category = Category(id = dto.categoryId, name = "Категория"),
                            title = dto.title,
                            imageUrl = dto.imageUrl,
                            rating = dto.ratingSummary?.average,
                            ratingsCount = dto.ratingSummary?.count ?: 0
                        )
                    }.filter { it.id !in attachedIds }

                    _uiState.update {
                        it.copy(
                            catalogSearchResults = mapped,
                            isCatalogSearchActive = true
                        )
                    }
                    return@launch
                }
            } catch (e: Exception) {
                // Ignore
            }

            _uiState.update {
                it.copy(
                    catalogSearchResults = emptyList(),
                    isCatalogSearchActive = false
                )
            }
        }
    }

    fun onAttachCatalogObject(catalogObject: CatalogObject) {
        val current = _uiState.value.attachedCatalogObjects
        if (current.isNotEmpty()) {
            _uiState.update {
                it.copy(
                    catalogError = "Можно добавить не более 1 объекта",
                    catalogSearchQuery = "",
                    catalogSearchResults = emptyList(),
                    isCatalogSearchActive = false
                )
            }
            return
        }

        _uiState.update {
            it.copy(
                attachedCatalogObjects = listOf(catalogObject),
                catalogSearchQuery = "",
                catalogSearchResults = emptyList(),
                isCatalogSearchActive = false,
                catalogError = null
            )
        }
    }

    fun onRemoveCatalogObject(objectId: String) {
        _uiState.update {
            val nextList = it.attachedCatalogObjects.filterNot { obj -> obj.id.toString() == objectId }
            it.copy(
                attachedCatalogObjects = nextList,
                catalogError = null
            )
        }
    }

    fun toggleCollectionSelector(open: Boolean? = null) {
        _uiState.update {
            it.copy(
                collectionError = "Прикрепление коллекций не поддерживается",
                isCollectionSelectorOpen = false
            )
        }
    }

    fun onAttachCollection(collection: Collection) {
        _uiState.update {
            it.copy(
                collectionError = "Прикрепление коллекций не поддерживается",
                isCollectionSelectorOpen = false
            )
        }
    }

    fun onRemoveCollection(collectionId: String) {
        _uiState.update {
            val nextList = it.attachedCollections.filterNot { col -> col.id.toString() == collectionId }
            it.copy(
                attachedCollections = nextList,
                collectionError = null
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

    fun publish(context: Context, onSuccess: () -> Unit) {
        val state = _uiState.value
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
            try {
                val token = TokenManager.authHeader
                if (token != null) {
                    val textParam = state.text.trim().ifBlank { null }
                    val catalogObjectIdParam = state.attachedCatalogObjects.firstOrNull()?.id?.toString()

                    var imagePart: MultipartBody.Part? = null
                    val firstImageUri = state.imageUrls.firstOrNull()
                    if (firstImageUri != null) {
                        imagePart = prepareImagePart(context, firstImageUri)
                    }

                    val idempotencyKey = java.util.UUID.randomUUID().toString()

                    val response = NetworkClient.communityServiceApi.createPost(
                        communityId = state.communityId,
                        userBearerHeader = token,
                        idempotencyKey = idempotencyKey,
                        text = textParam,
                        catalogObjectId = catalogObjectIdParam,
                        image = imagePart
                    )

                    if (response.isSuccessful && response.body() != null) {
                        _uiState.update { s -> s.copy(isLoading = false, isSuccess = true) }
                        onSuccess()
                        return@launch
                    }
                }
            } catch (e: Exception) {
                // Ignore
            }

            _uiState.update { s ->
                s.copy(
                    isLoading = false,
                    generalError = "Не удалось опубликовать. Попробуйте позже"
                )
            }
        }
    }

    private fun prepareImagePart(context: Context, uriString: String): MultipartBody.Part? {
        return try {
            val uri = Uri.parse(uriString)
            val inputStream = context.contentResolver.openInputStream(uri) ?: return null
            val bytes = inputStream.readBytes()
            inputStream.close()
            val requestFile = bytes.toRequestBody("image/*".toMediaTypeOrNull())
            MultipartBody.Part.createFormData("image", "post_image.jpg", requestFile)
        } catch (e: Exception) {
            null
        }
    }
}
