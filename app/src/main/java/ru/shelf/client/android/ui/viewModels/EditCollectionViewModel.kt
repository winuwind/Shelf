package ru.shelf.client.android.ui.viewModels

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import ru.shelf.client.android.data.CollectionsRepository
import ru.shelf.client.android.ui.screens.collections.validateCollectionDescription
import ru.shelf.client.android.ui.screens.collections.validateCollectionName

data class EditCollectionUiState(
    val name: String = "",
    val description: String = "",
    val nameError: String? = null,
    val descriptionError: String? = null,
    val isLoadFailed: Boolean = false,
    val isSaveFailed: Boolean = false
)

class EditCollectionViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(EditCollectionUiState())
    val uiState: StateFlow<EditCollectionUiState> = _uiState.asStateFlow()

    private var collectionId: String? = null
    private var isLoaded = false

    fun loadCollection(id: String) {
        if (collectionId == id && isLoaded) return

        collectionId = id
        reload()
    }

    fun retryLoad() {
        reload()
    }

    private fun reload() {
        val id = collectionId ?: return

        val collection = try {
            CollectionsRepository.getById(id)
        } catch (e: Exception) {
            null
        }

        if (collection == null) {
            isLoaded = false

            _uiState.update {
                it.copy(
                    isLoadFailed = true,
                    isSaveFailed = false
                )
            }
        } else {
            isLoaded = true

            _uiState.update {
                it.copy(
                    name = collection.name,
                    description = collection.description,
                    nameError = null,
                    descriptionError = null,
                    isLoadFailed = false,
                    isSaveFailed = false
                )
            }
        }
    }

    fun onNameChange(value: String) {
        _uiState.update {
            it.copy(
                name = value,
                nameError = null
            )
        }
    }

    fun onDescriptionChange(value: String) {
        _uiState.update {
            it.copy(
                description = value,
                descriptionError = null
            )
        }
    }

    fun saveCollection(onSaved: () -> Unit) {
        val id = collectionId ?: return
        val state = _uiState.value

        if (!isLoaded) return

        val nameError = validateCollectionName(state.name)
        val descriptionError = validateCollectionDescription(state.description)

        _uiState.update {
            it.copy(
                nameError = nameError,
                descriptionError = descriptionError,
                isSaveFailed = false
            )
        }

        if (nameError != null || descriptionError != null) return

        val isUpdated = try {
            CollectionsRepository.updateCollection(
                collectionId = id,
                name = state.name.trim(),
                description = state.description.trim()
            )
        } catch (e: Exception) {
            false
        }

        if (isUpdated) {
            _uiState.update {
                it.copy(isSaveFailed = false)
            }

            onSaved()
        } else {
            _uiState.update {
                it.copy(isSaveFailed = true)
            }
        }
    }
}