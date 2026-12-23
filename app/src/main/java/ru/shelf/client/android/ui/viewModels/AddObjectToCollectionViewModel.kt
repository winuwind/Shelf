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
    val page: Int = 1
)

class AddObjectToCollectionViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(AddObjectToCollectionUiState())
    val uiState: StateFlow<AddObjectToCollectionUiState> = _uiState.asStateFlow()

    private var collectionId: Long? = null

    private val knownObjects = mutableMapOf<Long, CatalogObject>()

    fun loadCollection(id: Long) {
        viewModelScope.launch {
            if (collectionId == id && !_uiState.value.isCollectionNotFound) return@launch

            collectionId = id

            val collection = try {
                val token = TokenManager.authHeader
                if(token != null){
                    val resCat = NetworkClient.catalogServiceApi.getCategories()
                    val categories = if(resCat.isSuccessful && resCat.body() != null){
                        val catDto = resCat.body()
                        catDto!!.items.map { dto ->
                            Category(
                                id = dto.id,
                                name = dto.name,
                                listAvailableStatus = dto.capabilities?.allowedStatuses ?: emptyList()
                            )
                        }
                    }
                    else{
                        emptyList()
                    }

                    val res = NetworkClient.collectionServiceApi.getCollectionDetail(id, token)
                    if(res.isSuccessful && res.body() != null){
                        val colDto = res.body()
                        Collection(
                            id = colDto?.id ?: id,
                            name = colDto?.name ?: "Unknown",
                            objects = colDto?.items?.map { dto ->
                                val resObj = NetworkClient.collectionServiceApi.getUserObjectInteraction(dto.id, token)
                                var status = "" ?: null
                                var rating = 0 ?: null
                                if(resObj.isSuccessful && resObj.body() != null){
                                    status = resObj.body()?.status
                                    rating = resObj.body()?.rating
                                }
                                CatalogObject(
                                    id = dto.id,
                                    category = categories.find { it.id == dto.categoryId } ?: Category(1, ""),
                                    title = dto.title,
                                    imageUrl = dto.imageUrl,
                                    myRating = rating,
                                    status = status,
                                    ratingsCount = dto.ratingSummary?.count ?: 0,
                                    rating = dto.ratingSummary?.average
                                )
                            } ?: emptyList()
                        )
                    }
                    else{
                        null
                    }
                }
                else{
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

    fun onQueryChange(query: String) {
        _uiState.update {
            it.copy(query = query, )
        }
        search(query)
    }

    fun retrySearch() {
        search(_uiState.value.query)
    }

    private fun search(query: String) {
        viewModelScope.launch {
            val found = try {
                val token = TokenManager.authHeader
                if (token != null) {
                    val resCat = NetworkClient.catalogServiceApi.getCategories()
                    val categories = if (resCat.isSuccessful && resCat.body() != null) {
                        val catDto = resCat.body()
                        catDto!!.items.map { dto ->
                            Category(
                                id = dto.id,
                                name = dto.name,
                                listAvailableStatus = dto.capabilities?.allowedStatuses
                                    ?: emptyList()
                            )
                        }
                    } else {
                        emptyList()
                    }

                    val res = NetworkClient.catalogServiceApi.getCatalogObjects(query = query)
                    if(res.isSuccessful && res.body() != null){
                        res.body()!!.map { dto ->
                            val resObj = NetworkClient.collectionServiceApi.getUserObjectInteraction(dto.id, token)
                            var status = "" ?: null
                            var rating = 0 ?: null
                            if(resObj.isSuccessful && resObj.body() != null){
                                status = resObj.body()?.status
                                rating = resObj.body()?.rating
                            }
                            CatalogObject(
                                id = dto.id,
                                category = categories.find { it.id == dto.categoryId } ?: Category(1, ""),
                                title = dto.title,
                                imageUrl = dto.imageUrl,
                                myRating = rating,
                                status = status,
                                ratingsCount = dto.ratingSummary?.count ?: 0,
                                rating = dto.ratingSummary?.average
                            )
                        }
                    }
                    else{
                        emptyList()
                    }
                } else {
                    emptyList()
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(isSearchFailed = true)
                }
                return@launch
            }

            found.forEach { item ->
                knownObjects[item.id] = item
            }

            _uiState.update {
                it.copy(
                    catalog = found,
                    isSearchFailed = false
                )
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
                        if(res.isSuccessful){
                            _uiState.update {
                                it.copy(
                                    selectedIds = it.selectedIds - numericObjId,
                                    alreadyAddedIds = it.alreadyAddedIds + numericObjId,
                                    isAddFailed = false
                                )
                            }
                        }
                        else{
                            _uiState.update {
                                it.copy(
                                    isAddFailed = true
                                )
                            }
                            break
                        }
                    }
                    if(!_uiState.value.isAddFailed){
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
