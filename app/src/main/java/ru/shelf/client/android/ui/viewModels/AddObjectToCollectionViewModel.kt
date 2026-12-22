package ru.shelf.client.android.ui.viewModels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.shelf.client.android.data.CatalogObject
import ru.shelf.client.android.network.NetworkClient
import ru.shelf.client.android.network.TokenManager
import ru.shelf.client.android.network.collection.CreateCollectionItemDto
import ru.shelf.client.android.data.Collection

data class AddObjectToCollectionUiState(
    val collectionName: String = "",
    val ownerName: String = "",
    val isCollectionNotFound: Boolean = false,
    val alreadyAddedIds: Set<String> = emptySet(),
    val catalog: List<CatalogObject> = emptyList(),
    val query: String = "",
    val selectedIds: Set<String> = emptySet(),
    val isSearchFailed: Boolean = false,
    val isAddFailed: Boolean = false
)

class AddObjectToCollectionViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(AddObjectToCollectionUiState())
    val uiState: StateFlow<AddObjectToCollectionUiState> = _uiState.asStateFlow()

    private var collectionId: String? = null

    private val knownObjects = mutableMapOf<String, CatalogObject>()

    fun loadCollection(id: String) {
        if (collectionId == id && !_uiState.value.isCollectionNotFound) return

        collectionId = id

        val collection = try {
            Collection(id = "knc", name = "")
            //TODO: получить от сервиса данные
        } catch (e: Exception) {
            null
        }

        if (collection == null) {
            _uiState.update {
                it.copy(isCollectionNotFound = true)
            }
            return
        }

        val ownerName = "" //TODO: получить от сервиса данные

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
        val found = try {
            listOf<CatalogObject>()
            //TODO: взаимодействие
        } catch (e: Exception) {
            _uiState.update {
                it.copy(isSearchFailed = true)
            }
            return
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

    fun toggleObject(objectId: String) {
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
                val numericColId = id.toLongOrNull()
                val token = TokenManager.authHeader
                if (numericColId != null && token != null) {
                    for (obj in objects) {
                        val numericObjId = obj.id.toLongOrNull()
                        if (numericObjId != null) {
                            NetworkClient.collectionServiceApi.addCollectionItem(
                                collectionId = numericColId,
                                userBearerHeader = token,
                                body = CreateCollectionItemDto(objectId = numericObjId)
                            )
                        }
                    }
//                    CollectionsRepository.addObjects(id, objects) TODO: Взаимодействие
                    _uiState.update {
                        it.copy(
                            selectedIds = emptySet(),
                            alreadyAddedIds = it.alreadyAddedIds + objects.map { item -> item.id },
                            isAddFailed = false
                        )
                    }
                    onAdded()
                    return@launch
                }
            } catch (e: Exception) {
                // Fallback
            }

            val isAdded = try {
//                CollectionsRepository.addObjects(id, objects)  TODO: Взаимодействие
            } catch (e: Exception) {
                false
            }

//            if (isAdded) {
//                _uiState.update {
//                    it.copy(
//                        selectedIds = emptySet(),
//                        alreadyAddedIds = it.alreadyAddedIds + objects.map { item -> item.id },
//                        isAddFailed = false
//                    )
//                }
//                onAdded()
//            } else {
//                _uiState.update {
//                    it.copy(isAddFailed = true)
//                }
//            }  TODO: Взаимодействие
        }
    }
}
