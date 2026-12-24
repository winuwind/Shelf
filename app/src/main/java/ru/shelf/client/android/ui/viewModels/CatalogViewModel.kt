package ru.shelf.client.android.ui.viewModels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.shelf.client.android.data.CatalogObject
import ru.shelf.client.android.data.Category
import ru.shelf.client.android.network.NetworkClient

data class CatalogUiState(
    val categories: List<String> = emptyList(),
    val categoriesList: List<Category> = emptyList(),
    val selectedCategory: String = "Все разделы",
    val searchQuery: String = "",
    val objects: List<CatalogObject> = emptyList(),
    val currentPage: Int = 1,
    val nextCursor: Long? = null,
    val isLoadingMore: Boolean = false,
    val isLastPage: Boolean = false,
    val isObjectNotFound: Boolean = false,
    val errorMessage: String? = null
)

class CatalogViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(CatalogUiState())
    val uiState: StateFlow<CatalogUiState> = _uiState.asStateFlow()

    init {
        loadCategories()
        loadObjects()
    }

    private fun loadCategories() {
        viewModelScope.launch {
            fetchFreshCategories()
        }
    }

    private suspend fun fetchFreshCategories() {
        try {
            val response = NetworkClient.catalogServiceApi.getCategories()
            if (response.isSuccessful && response.body() != null) {
                val remoteCategories = response.body()!!.items
                val namesList = listOf("Все разделы") + remoteCategories.map { it.name }
                _uiState.update {
                    it.copy(
                        categories = namesList,
                        categoriesList = remoteCategories.map { dto ->
                            Category(
                                id = dto.id,
                                name = dto.name,
                                listAvailableStatus = dto.capabilities?.allowedStatuses
                                    ?: emptyList()
                            )
                        }
                    )
                }
            } else {
                _uiState.update {
                    it.copy(
                        errorMessage = "${response.code()}: ${response.message()}"
                    )
                }
            }
        } catch (e: Exception) {
            _uiState.update {
                it.copy(
                    errorMessage = e.message
                )
            }
        }
    }

    fun onCategorySelect(category: String) {
        _uiState.update {
            it.copy(
                selectedCategory = category,
                currentPage = 1,
                nextCursor = null,
                isLastPage = false,
                isObjectNotFound = false
            )
        }
        loadObjects()
    }

    fun onSearchQueryChange(query: String) {
        _uiState.update {
            it.copy(
                searchQuery = query,
                currentPage = 1,
                nextCursor = null,
                isLastPage = false,
                isObjectNotFound = false
            )
        }
        loadObjects()
    }

    fun loadNextPage() {
        val state = _uiState.value
        if (state.isLoadingMore || state.isLastPage) return
        val currentCursor = state.nextCursor ?: return

        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingMore = true) }
            fetchFreshCategories()
            try {
                val queryParam = state.searchQuery.ifBlank { null }
                val selectedCatDto = state.categoriesList.find {
                    it.name.equals(
                        state.selectedCategory,
                        ignoreCase = true
                    )
                }
                val response = NetworkClient.catalogServiceApi.getCatalogObjects(
                    query = queryParam,
                    categoryId = selectedCatDto?.id,
                    limit = 20,
                    cursor = currentCursor
                )
                if (response.isSuccessful && response.body() != null) {
                    val body = response.body()!!
                    val remoteObjects = body.items.map { dto ->
                        val matchedCat = _uiState.value.categoriesList.find { it.id == dto.categoryId }

                        CatalogObject(
                            id = dto.id,
                            category = matchedCat ?: Category(dto.categoryId, "Раздел ${dto.categoryId}"),
                            title = dto.title,
                            imageUrl = dto.imageUrl,
                            ratingsCount = dto.ratingSummary?.count ?: 0,
                            rating = dto.ratingSummary?.average
                        )
                    }

                    if (remoteObjects.isEmpty()) {
                        _uiState.update { it.copy(isLoadingMore = false, isLastPage = true) }
                    } else {
                        _uiState.update {
                            it.copy(
                                objects = it.objects + remoteObjects,
                                currentPage = it.currentPage + 1,
                                nextCursor = body.nextCursor,
                                isLastPage = body.nextCursor == null,
                                isLoadingMore = false
                            )
                        }
                    }
                    return@launch
                }
            } catch (e: Exception) {
                // Fail
            }
            _uiState.update { it.copy(isLoadingMore = false, isLastPage = true) }
        }
    }

    fun onObjectClick(objectId: Long, onNavigateToObject: (String) -> Unit) {
        val found = _uiState.value.objects.any { it.id == objectId }
        if (found) {
            onNavigateToObject(objectId.toString())
        } else {
            _uiState.update { it.copy(isObjectNotFound = true) }
        }
    }

    fun resetObjectNotFound() {
        _uiState.update { it.copy(isObjectNotFound = false) }
    }

    private fun loadObjects() {
        val category = _uiState.value.selectedCategory
        val query = _uiState.value.searchQuery

        viewModelScope.launch {
            fetchFreshCategories()
            try {
                val queryParam = query.ifBlank { null }
                val selectedCatDto =
                    _uiState.value.categoriesList.find { it.name.equals(category, ignoreCase = true) }
                val response = NetworkClient.catalogServiceApi.getCatalogObjects(
                    query = queryParam,
                    categoryId = selectedCatDto?.id,
                    limit = 20,
                    cursor = null
                )
                if (response.isSuccessful && response.body() != null) {
                    val body = response.body()!!
                    val remoteObjects = body.items.map { dto ->
                        val matchedCat = _uiState.value.categoriesList.find { it.id == dto.categoryId }
                        CatalogObject(
                            id = dto.id,
                            category = matchedCat ?: Category(dto.categoryId, "Раздел ${dto.categoryId}"),
                            title = dto.title,
                            imageUrl = dto.imageUrl,
                            rating = dto.ratingSummary?.average,
                            ratingsCount = dto.ratingSummary?.count ?: 0
                        )
                    }
                    _uiState.update {
                        it.copy(
                            objects = remoteObjects,
                            currentPage = 1,
                            nextCursor = body.nextCursor,
                            isLastPage = body.nextCursor == null || remoteObjects.isEmpty(),
                            isObjectNotFound = false
                        )
                    }
                    return@launch
                }
                _uiState.update { it.copy(errorMessage = "${response.code()}: ${response.message()}") }
            } catch (e: Exception) {
                _uiState.update { it.copy(errorMessage = e.message) }
            }
        }
    }
}
