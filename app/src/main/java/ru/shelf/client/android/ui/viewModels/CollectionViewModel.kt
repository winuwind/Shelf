package ru.shelf.client.android.ui.viewModels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.shelf.client.android.data.CatalogObject
import ru.shelf.client.android.data.Category
import ru.shelf.client.android.data.Collection
import ru.shelf.client.android.data.CollectionVisibility
import ru.shelf.client.android.network.NetworkClient
import ru.shelf.client.android.network.TokenManager
import ru.shelf.client.android.ui.screens.collections.CollectionErrorType

data class CollectionUiState(
    val collection: Collection? = null,
    val ownerName: String = "",
    val currentUserId: String? = null,
    val query: String = "",
    val errorType: CollectionErrorType? = null,
    val isDeleteDialogVisible: Boolean = false,
    val isDeleteFailed: Boolean = false,
    val isLoadingMore: Boolean = false,
    val nextCursor: Long? = null,
    val isLastPage: Boolean = false
) {
    val isOwner: Boolean
        get() = currentUserId != null &&
                collection?.ownerId == currentUserId
}

class CollectionViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(CollectionUiState())
    val uiState: StateFlow<CollectionUiState> = _uiState.asStateFlow()

    private var collectionId: String? = null
    private var cachedCategories: List<Category>? = null
    private var loadJob: Job? = null

    fun loadCollection(id: String, viewerUserId: String?) {
        collectionId = id

        _uiState.update {
            it.copy(
                currentUserId = viewerUserId,
                query = "",
                isDeleteDialogVisible = false,
                isDeleteFailed = false,
                nextCursor = null,
                isLastPage = false,
                isLoadingMore = false
            )
        }

        loadCollectionFromNetwork(query = "")
    }

    fun retry() {
        loadCollectionFromNetwork(query = _uiState.value.query)
    }

    private suspend fun getCategories(): List<Category> {
        cachedCategories?.let { return it }
        return try {
            val resCat = NetworkClient.catalogServiceApi.getCategories()
            if (resCat.isSuccessful && resCat.body() != null) {
                resCat.body()!!.items.map { dto ->
                    Category(
                        id = dto.id,
                        name = dto.name,
                        listAvailableStatus = dto.capabilities?.allowedStatuses ?: emptyList()
                    )
                }.also { cachedCategories = it }
            } else emptyList()
        } catch (e: Exception) {
            emptyList()
        }
    }

    private fun loadCollectionFromNetwork(query: String) {
        val id = collectionId ?: return
        val numericId = id.toLongOrNull()

        if (numericId == null) {
            _uiState.update {
                it.copy(
                    collection = null,
                    ownerName = "",
                    errorType = CollectionErrorType.NOT_FOUND
                )
            }
            return
        }

        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            try {
                val token = TokenManager.authHeader
                val categories = getCategories()

                val queryParam = query.trim().ifBlank { null }
                val response = NetworkClient.collectionServiceApi.getCollectionDetail(
                    collectionId = numericId,
                    userBearerHeader = token,
                    limit = 20,
                    cursor = null,
                    q = queryParam
                )

                if (response.isSuccessful && response.body() != null) {
                    val body = response.body()!!

                    var ownerName = _uiState.value.ownerName
                    if (ownerName.isBlank() || ownerName == "Пользователь") {
                        if (!body.ownerId.isNullOrBlank()) {
                            try {
                                val userRes = NetworkClient.userServiceApi.getUserProfile(body.ownerId, token)
                                if (userRes.isSuccessful && userRes.body() != null) {
                                    ownerName = userRes.body()!!.username
                                }
                            } catch (e: Exception) {
                                ownerName = "Пользователь"
                            }
                        }
                    }

                    val itemsContainer = body.items
                    val itemsList = itemsContainer.items
                    val nextCursor = itemsContainer.nextCursor

                    val catalogObjects = itemsList.map { item ->
                        val objData = item.objectData
                        val catId = item.categoryId
                        val matchedCat = categories.find { it.id == catId }
                        CatalogObject(
                            id = objData?.id ?: item.id,
                            category = matchedCat ?: Category(catId, "Раздел $catId"),
                            title = item.title,
                            imageUrl = item.imageUrl,
                            status = item.status,
                            myRating = item.rating,
                            rating = item.ratingSummary?.average,
                            ratingsCount = item.ratingSummary?.count ?: 0
                        )
                    }

                    val visibilityEnum = when (body.visibility.lowercase()) {
                        "public" -> CollectionVisibility.PUBLIC
                        "friends" -> CollectionVisibility.FRIENDS_ONLY
                        else -> CollectionVisibility.PRIVATE
                    }

                    val remoteCollection = Collection(
                        id = body.id,
                        name = body.name,
                        description = body.description ?: "",
                        visibility = visibilityEnum,
                        objects = catalogObjects,
                        countObject = catalogObjects.size,
                        ownerId = body.ownerId ?: ""
                    )

                    _uiState.update {
                        it.copy(
                            collection = remoteCollection,
                            ownerName = ownerName,
                            errorType = null,
                            nextCursor = nextCursor,
                            isLastPage = nextCursor == null || itemsList.isEmpty(),
                            isLoadingMore = false
                        )
                    }
                    return@launch
                } else {
                    val err = if (response.code() == 404) CollectionErrorType.NOT_FOUND else CollectionErrorType.LOAD_FAILED
                    _uiState.update {
                        it.copy(
                            collection = null,
                            ownerName = "",
                            errorType = err
                        )
                    }
                    return@launch
                }
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) throw e
                _uiState.update {
                    it.copy(
                        collection = null,
                        ownerName = "",
                        errorType = CollectionErrorType.LOAD_FAILED
                    )
                }
            }
        }
    }

    fun loadNextPage() {
        val state = _uiState.value
        if (state.isLoadingMore || state.isLastPage) return
        val currentCursor = state.nextCursor ?: return
        val id = collectionId ?: return
        val numericId = id.toLongOrNull() ?: return

        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingMore = true) }

            try {
                val token = TokenManager.authHeader
                val categories = getCategories()

                val queryParam = state.query.trim().ifBlank { null }
                val response = NetworkClient.collectionServiceApi.getCollectionDetail(
                    collectionId = numericId,
                    userBearerHeader = token,
                    limit = 20,
                    cursor = currentCursor,
                    q = queryParam
                )

                if (response.isSuccessful && response.body() != null) {
                    val body = response.body()!!
                    val itemsContainer = body.items
                    val itemsList = itemsContainer.items
                    val nextCursor = itemsContainer.nextCursor

                    val newCatalogObjects = itemsList.map { item ->
                        val objData = item.objectData
                        val catId = item.categoryId
                        val matchedCat = categories.find { it.id == catId }
                        CatalogObject(
                            id = objData?.id ?: item.id,
                            category = matchedCat ?: Category(catId, "Раздел $catId"),
                            title = item.title,
                            imageUrl = item.imageUrl,
                            status = item.status,
                            myRating = item.rating,
                            rating = item.ratingSummary?.average,
                            ratingsCount = item.ratingSummary?.count ?: 0
                        )
                    }

                    _uiState.update { current ->
                        val currentCollection = current.collection ?: return@update current
                        val existingIds = currentCollection.objects.map { it.id }.toSet()
                        val uniqueNew = newCatalogObjects.filter { it.id !in existingIds }
                        val updatedObjects = currentCollection.objects + uniqueNew

                        current.copy(
                            collection = currentCollection.copy(
                                objects = updatedObjects,
                                countObject = updatedObjects.size
                            ),
                            nextCursor = nextCursor,
                            isLastPage = nextCursor == null || itemsList.isEmpty(),
                            isLoadingMore = false
                        )
                    }
                } else {
                    _uiState.update { it.copy(isLoadingMore = false, isLastPage = true) }
                }
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) throw e
                _uiState.update { it.copy(isLoadingMore = false) }
            }
        }
    }

    fun onQueryChange(query: String) {
        _uiState.update {
            it.copy(query = query)
        }
        loadCollectionFromNetwork(query = query)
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

        viewModelScope.launch {
            try {
                val token = TokenManager.authHeader
                if (token != null) {
                    val response = NetworkClient.collectionServiceApi.deleteCollection(collection.id, token)
                    if (response.isSuccessful) {
                        _uiState.update {
                            it.copy(
                                collection = null,
                                isDeleteDialogVisible = false,
                                isDeleteFailed = false
                            )
                        }
                        onDeleted(collection.name)
                        return@launch
                    }
                }
            } catch (e: Exception) {
                // Ignore
            }

            _uiState.update {
                it.copy(isDeleteFailed = true)
            }
        }
    }
}
