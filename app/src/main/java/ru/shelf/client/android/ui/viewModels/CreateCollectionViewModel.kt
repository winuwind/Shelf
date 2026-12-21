package ru.shelf.client.android.ui.viewModels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.shelf.client.android.data.CollectionVisibility
import ru.shelf.client.android.data.CollectionsRepository
import ru.shelf.client.android.network.NetworkClient
import ru.shelf.client.android.network.TokenManager
import ru.shelf.client.android.network.collection.CreateCollectionDto
import ru.shelf.client.android.ui.screens.collections.COLLECTION_VISIBILITY_ERROR
import ru.shelf.client.android.ui.screens.collections.validateCollectionDescription
import ru.shelf.client.android.ui.screens.collections.validateCollectionName

data class CreateCollectionUiState(
    val name: String = "",
    val description: String = "",
    val visibility: CollectionVisibility? = CollectionVisibility.PRIVATE,
    val nameError: String? = null,
    val descriptionError: String? = null,
    val visibilityError: String? = null,
    val isCreateFailed: Boolean = false,
    val isLoading: Boolean = false
)

class CreateCollectionViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(CreateCollectionUiState())
    val uiState: StateFlow<CreateCollectionUiState> = _uiState.asStateFlow()

    fun onNameChange(value: String) {
        _uiState.update {
            it.copy(name = value, nameError = null, isCreateFailed = false)
        }
    }

    fun onDescriptionChange(value: String) {
        _uiState.update {
            it.copy(description = value, descriptionError = null, isCreateFailed = false)
        }
    }

    fun onVisibilityChange(value: CollectionVisibility) {
        _uiState.update {
            it.copy(visibility = value, visibilityError = null, isCreateFailed = false)
        }
    }

    fun createCollection(onCreated: (String) -> Unit) {
        val state = _uiState.value

        if (state.isLoading) return

        val nameError = validateCollectionName(state.name)
        val descriptionError = validateCollectionDescription(state.description)
        val visibility = state.visibility
        val visibilityError =
            if (visibility == null) COLLECTION_VISIBILITY_ERROR else null

        _uiState.update {
            it.copy(
                nameError = nameError,
                descriptionError = descriptionError,
                visibilityError = visibilityError,
                isCreateFailed = false
            )
        }

        if (nameError != null || descriptionError != null || visibility == null) {
            return
        }

        _uiState.update { it.copy(isLoading = true) }

        viewModelScope.launch {
            try {
                val token = TokenManager.authHeader
                if (token != null) {
                    val response = NetworkClient.collectionServiceApi.createCollection(
                        userBearerHeader = token,
                        body = CreateCollectionDto(
                            name = state.name.trim(),
                            description = state.description.trim().ifBlank { null },
                            visibility = visibility.name.lowercase()
                        )
                    )
                    if (response.isSuccessful && response.body() != null) {
                        val createdDto = response.body()!!
                        _uiState.update { it.copy(isLoading = false) }
                        onCreated(createdDto.id.toString())
                        return@launch
                    }
                }
            } catch (e: Exception) {
                // Fallback
            }

            try {
                val collection = CollectionsRepository.createCollection(
                    name = state.name.trim(),
                    description = state.description.trim(),
                    visibility = visibility
                )

                _uiState.update { it.copy(isLoading = false) }
                onCreated(collection.id)
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isCreateFailed = true
                    )
                }
            }
        }
    }
}
