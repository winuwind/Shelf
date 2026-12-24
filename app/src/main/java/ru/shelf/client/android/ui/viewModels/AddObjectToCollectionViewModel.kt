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
import ru.shelf.client.android.network.NetworkClient
import ru.shelf.client.android.network.TokenManager
import ru.shelf.client.android.network.collection.CreateCollectionItemDto
import ru.shelf.client.android.data.Collection
import ru.shelf.client.android.data.UserSessionManager

data class AddObjectToCollectionUiState(
    val collectionName: String = "",
    val ownerName: String = "",
    val isCollectionNotFound: Boolean = false,
    val alreadyAddedIds: Set<Long> = emptySet(),
    val catalog: List<CatalogObject> = emptyList(),
    val query: String = "",
    val selectedIds: Set<Long> = emptySet(),
    val isSearchFailed: Boolean = false,
    val isAddFailed: Boolean = false,
    val isLoadingMore: Boolean = false,
    val nextCursor: Long? = null,
    val isLastPage: Boolean = false
)

class AddObjectToCollectionViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(AddObjectToCollectionUiState())
    val uiState: StateFlow<AddObjectToCollectionUiState> = _uiState.asStateFlow()

    private var collectionId: Long? = null

    private val knownObjects = mutableMapOf<Long, CatalogObject>()
    private var cachedCategories: List<Category>? = null

    private var searchJob: Job? = null

    fun loadCollection(id: Long) {
        viewModelScope.launch {
            if (collectionId == id && !_uiState.value.isCollectionNotFound) return@launch

            collectionId = id

            val collection = try {
                val token = TokenManager.authHeader
                val categories = getCategories()

                val res = NetworkClient.collectionServiceApi.getCollectionDetail(id, token)
                if (res.isSuccessful && res.body() != null) {
                    val colDto = res.body()!!
                    Collection(
                        id = colDto.id,
                        name = colDto.name,
                        objects = colDto.items.map { dto ->
                            var status: String? = null
                            var rating: Int? = null
                            if (token != null) {
                                try {
                                    val resObj =
                                        NetworkClient.collectionServiceApi.getUserObjectInteraction(
                                            dto.id,
                                            token
                                        )
                                    if (resObj.isSuccessful && resObj.body() != null) {
                                        status = resObj.body()?.status
                                        rating = resObj.body()?.rating
                                    }
                                } catch (e: Exception) {
                                    // Ignore
                                }
                            }
                            CatalogObject(
                                id = dto.id,
                                category = categories.find { it.id == dto.categoryId }
                                    ?: Category(1, ""),
                                title = dto.title,
                                imageUrl = dto.imageUrl,
                                myRating = rating,
                                status = status,
                                ratingsCount = dto.ratingSummary?.count ?: 0,
                                rating = dto.ratingSummary?.average
                            )
                        }
                    )
                } else {
                    null
                }
            } catch (e: Exception) {
                null
            }

            if (collection == null) {
                _uiState.update {
                    it.copy(isCollectionNotFound = true)
                }
                return@launch
            }

            val ownerName = UserSessionManager.currentUserState.value?.name ?: ""

            _uiState.update {
                it.copy(
                    collectionName = collection.name,
                    ownerName = ownerName,
                    alreadyAddedIds = collection.objects.map { item -> item.id }.toSet(),
                    isCollectionNotFound = false
                )
            }

            search("")
        }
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
            } else {
                emptyList()
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun onQueryChange(query: String) {
        _uiState.update {
            it.copy(query = query)
        }
        search(query)
    }

    fun retrySearch() {
        search(_uiState.value.query)
    }

    private fun search(query: String) {
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isSearchFailed = false,
                    isLoadingMore = false,
                    isLastPage = false,
                    nextCursor = null
                )
            }

            try {
                val token = TokenManager.authHeader
                val categories = getCategories()

                val queryParam = query.trim().ifBlank { null }
                val res = NetworkClient.catalogServiceApi.getCatalogObjects(
                    query = queryParam,
                    limit = 20,
                    cursor = null
                )

                if (res.isSuccessful && res.body() != null) {
                    val responseDto = res.body()!!
                    val dtoList = responseDto.items
                    val nextCursor = responseDto.nextCursor

                    val foundObjects = dtoList.map { dto ->
                        var status: String? = null
                        var rating: Int? = null
                        if (token != null) {
                            try {
                                val resObj =
                                    NetworkClient.collectionServiceApi.getUserObjectInteraction(
                                        dto.id,
                                        token
                                    )
                                if (resObj.isSuccessful && resObj.body() != null) {
                                    status = resObj.body()?.status
                                    rating = resObj.body()?.rating
                                }
                            } catch (e: Exception) {
                                // Ignore
                            }
                        }
                        CatalogObject(
                            id = dto.id,
                            category = categories.find { it.id == dto.categoryId } ?: Category(
                                1,
                                ""
                            ),
                            title = dto.title,
                            imageUrl = dto.imageUrl,
                            myRating = rating,
                            status = status,
                            ratingsCount = dto.ratingSummary?.count ?: 0,
                            rating = dto.ratingSummary?.average
                        )
                    }

                    foundObjects.forEach { item ->
                        knownObjects[item.id] = item
                    }

                    _uiState.update {
                        it.copy(
                            catalog = foundObjects,
                            nextCursor = nextCursor,
                            isLastPage = nextCursor == null || dtoList.isEmpty(),
                            isSearchFailed = false
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            catalog = emptyList(),
                            isSearchFailed = false,
                            isLastPage = true
                        )
                    }
                }
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) throw e
                _uiState.update {
                    it.copy(isSearchFailed = true)
                }
                return@launch
            }
        }
    }

    fun loadNextPage() {
        val state = _uiState.value
        if (state.isLoadingMore || state.isLastPage || state.isSearchFailed) return
        val currentCursor = state.nextCursor ?: return

        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingMore = true) }

            try {
                val token = TokenManager.authHeader
                val categories = getCategories()

                val queryParam = state.query.trim().ifBlank { null }
                val res = NetworkClient.catalogServiceApi.getCatalogObjects(
                    query = queryParam,
                    limit = 20,
                    cursor = currentCursor
                )

                if (res.isSuccessful && res.body() != null) {
                    val responseDto = res.body()!!
                    val dtoList = responseDto.items
                    val nextCursor = responseDto.nextCursor

                    val newObjects = dtoList.map { dto ->
                        var status: String? = null
                        var rating: Int? = null
                        if (token != null) {
                            try {
                                val resObj =
                                    NetworkClient.collectionServiceApi.getUserObjectInteraction(
                                        dto.id,
                                        token
                                    )
                                if (resObj.isSuccessful && resObj.body() != null) {
                                    status = resObj.body()?.status
                                    rating = resObj.body()?.rating
                                }
                            } catch (e: Exception) {
                                // Ignore
                            }
                        }
                        CatalogObject(
                            id = dto.id,
                            category = categories.find { it.id == dto.categoryId } ?: Category(
                                1,
                                ""
                            ),
                            title = dto.title,
                            imageUrl = dto.imageUrl,
                            myRating = rating,
                            status = status,
                            ratingsCount = dto.ratingSummary?.count ?: 0,
                            rating = dto.ratingSummary?.average
                        )
                    }

                    newObjects.forEach { item ->
                        knownObjects[item.id] = item
                    }

                    _uiState.update { current ->
                        val existingIds = current.catalog.map { it.id }.toSet()
                        val uniqueNew = newObjects.filter { it.id !in existingIds }
                        current.copy(
                            catalog = current.catalog + uniqueNew,
                            nextCursor = nextCursor,
                            isLastPage = nextCursor == null || dtoList.isEmpty(),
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

    fun toggleObject(objectId: Long) {
        _uiState.update { state ->
            when {
                objectId in state.alreadyAddedIds -> state
                objectId in state.selectedIds ->
                    state.copy(selectedIds = state.selectedIds - objectId)

                else ->
                    state.copy(selectedIds = state.selectedIds + objectId)
            }
        }
    }

    fun addSelectedObjects(onAdded: () -> Unit) {
        val id = collectionId ?: return
        val selectedIds = _uiState.value.selectedIds

        if (selectedIds.isEmpty()) return

        val objects = selectedIds.mapNotNull { knownObjects[it] }

        if (objects.isEmpty()) return

        viewModelScope.launch {
            try {
                val token = TokenManager.authHeader
                if (token != null) {
                    for (obj in objects) {
                        val numericObjId = obj.id
                        val res = NetworkClient.collectionServiceApi.addCollectionItem(
                            collectionId = id,
                            userBearerHeader = token,
                            body = CreateCollectionItemDto(objectId = numericObjId)
                        )
                        if (res.isSuccessful) {
                            _uiState.update {
                                it.copy(
                                    selectedIds = it.selectedIds - numericObjId,
                                    alreadyAddedIds = it.alreadyAddedIds + numericObjId,
                                    isAddFailed = false
                                )
                            }
                        } else {
                            _uiState.update {
                                it.copy(
                                    isAddFailed = true
                                )
                            }
                            break
                        }
                    }
                    if (!_uiState.value.isAddFailed) {
                        onAdded()
                    }
                    return@launch
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isAddFailed = true
                    )
                }
            }
        }
    }
}
