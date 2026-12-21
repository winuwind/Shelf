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
import ru.shelf.client.android.data.mockCatalogObjects
import ru.shelf.client.android.network.NetworkClient
import ru.shelf.client.android.network.catalog.CategoryDto

data class CatalogUiState(
    val categories: List<String> = listOf("Все разделы", "Книги", "Манга", "Мультфильмы", "Фильмы", "Аниме", "Видеоигры", "Фигурки", "Сериалы"),
    val categoriesList: List<CategoryDto> = emptyList(),
    val selectedCategory: String = "Все разделы",
    val searchQuery: String = "",
    val objects: List<CatalogObject> = emptyList(),
    val currentPage: Int = 1,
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

    private suspend fun fetchFreshCategories(): List<CategoryDto> {
        try {
            val response = NetworkClient.catalogServiceApi.getCategories()
            if (response.isSuccessful && response.body() != null) {
                val remoteCategories = response.body()!!.items
                if (remoteCategories.isNotEmpty()) {
                    val namesList = listOf("Все разделы") + remoteCategories.map { it.name }
                    _uiState.update { it.copy(categories = namesList, categoriesList = remoteCategories) }
                    return remoteCategories
                }
            }
        } catch (e: Exception) {
            // Fallback
        }
        return _uiState.value.categoriesList
    }

    fun onCategorySelect(category: String) {
        _uiState.update { it.copy(selectedCategory = category, currentPage = 1, isObjectNotFound = false) }
        loadObjects()
    }

    fun onSearchQueryChange(query: String) {
        _uiState.update { it.copy(searchQuery = query, currentPage = 1, isObjectNotFound = false) }
        loadObjects()
    }

    fun loadNextPage() {
        val state = _uiState.value
        if (state.isLoadingMore || state.isLastPage) return

        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingMore = true) }
            val freshCategories = fetchFreshCategories()
            val nextPage = state.currentPage + 1
            try {
                val queryParam = state.searchQuery.ifBlank { null }
                val selectedCatDto = freshCategories.find { it.name.equals(state.selectedCategory, ignoreCase = true) }
                val response = NetworkClient.catalogServiceApi.getCatalogObjects(
                    query = queryParam,
                    categoryId = selectedCatDto?.id,
                    page = nextPage
                )
                if (response.isSuccessful && response.body() != null) {
                    val remoteObjects = response.body()!!.map { dto ->
                        val matchedCat = freshCategories.find { it.id == dto.categoryId }
                        val catName = matchedCat?.name ?: if (state.selectedCategory != "Все разделы") state.selectedCategory else "Раздел ${dto.categoryId}"
                        CatalogObject(
                            id = dto.id.toString(),
                            category = Category(
                                id = dto.categoryId.toString(),
                                name = catName,
                                listAvailableStatus = matchedCat?.capabilities?.allowedStatuses ?: emptyList(),
                                isProgressAvailable = matchedCat?.capabilities?.supportsStatus ?: false
                            ),
                            title = dto.title,
                            imageUrl = dto.imageUrl,
                            rating = dto.ratingSummary?.average,
                            ratingsCount = dto.ratingSummary?.count ?: 0
                        )
                    }
                    if (remoteObjects.isEmpty()) {
                        _uiState.update { it.copy(isLoadingMore = false, isLastPage = true) }
                    } else {
                        _uiState.update {
                            it.copy(
                                objects = it.objects + remoteObjects,
                                currentPage = nextPage,
                                isLoadingMore = false
                            )
                        }
                    }
                    return@launch
                }
            } catch (e: Exception) {
                // Fallback
            }
            _uiState.update { it.copy(isLoadingMore = false, isLastPage = true) }
        }
    }

    fun onObjectClick(objectId: String, onNavigateToObject: (String) -> Unit) {
        val found = _uiState.value.objects.any { it.id == objectId }
        if (found) {
            onNavigateToObject(objectId)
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
            val freshCategories = fetchFreshCategories()
            try {
                val queryParam = query.ifBlank { null }
                val selectedCatDto = freshCategories.find { it.name.equals(category, ignoreCase = true) }
                val response = NetworkClient.catalogServiceApi.getCatalogObjects(
                    query = queryParam,
                    categoryId = selectedCatDto?.id,
                    page = 1
                )
                if (response.isSuccessful && response.body() != null) {
                    val remoteObjects = response.body()!!.map { dto ->
                        val matchedCat = freshCategories.find { it.id == dto.categoryId }
                        val catName = matchedCat?.name ?: if (category != "Все разделы") category else "Раздел ${dto.categoryId}"
                        CatalogObject(
                            id = dto.id.toString(),
                            category = Category(
                                id = dto.categoryId.toString(),
                                name = catName,
                                listAvailableStatus = matchedCat?.capabilities?.allowedStatuses ?: emptyList(),
                                isProgressAvailable = matchedCat?.capabilities?.supportsStatus ?: false
                            ),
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
                            isLastPage = remoteObjects.isEmpty(),
                            isObjectNotFound = false
                        )
                    }
                    return@launch
                }
            } catch (e: Exception) {
                // Fallback to local filtering
            }

            val all = mockCatalogObjects
            val filtered = all.filter { item ->
                (category == "Все разделы" || item.category.name.equals(category, ignoreCase = true)) &&
                (query.isBlank() || item.title.contains(query, ignoreCase = true))
            }

            _uiState.update { it.copy(objects = filtered, isObjectNotFound = false) }
        }
    }
}
