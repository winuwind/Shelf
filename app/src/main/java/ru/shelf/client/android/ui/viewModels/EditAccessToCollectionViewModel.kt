package ru.shelf.client.android.ui.viewModels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.shelf.client.android.data.CollectionVisibility
import ru.shelf.client.android.network.NetworkClient
import ru.shelf.client.android.network.TokenManager
import ru.shelf.client.android.ui.screens.collections.COLLECTION_VISIBILITY_ERROR

data class EditAccessToCollectionUiState(
    val collectionName: String = "",
    val visibility: CollectionVisibility? = null,
    val visibilityError: String? = null,
    val isLoadFailed: Boolean = false,
    val isSaveFailed: Boolean = false,
    val isLoading: Boolean = false
)

class EditAccessToCollectionViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(EditAccessToCollectionUiState())
    val uiState: StateFlow<EditAccessToCollectionUiState> = _uiState.asStateFlow()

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

        _uiState.update { it.copy(isLoading = true, isLoadFailed = false) }

        viewModelScope.launch {
            try {
                val numericId = id.toLongOrNull()
                val token = TokenManager.authHeader
                if (numericId != null) {
                    val response = NetworkClient.collectionServiceApi.getCollectionDetail(numericId, token)
                    if (response.isSuccessful && response.body() != null) {
                        val body = response.body()!!
                        isLoaded = true
                        val visibilityEnum = when (body.visibility.lowercase()) {
                            "public" -> CollectionVisibility.PUBLIC
                            "friends" -> CollectionVisibility.FRIENDS_ONLY
                            else -> CollectionVisibility.PRIVATE
                        }
                        _uiState.update {
                            it.copy(
                                collectionName = body.name,
                                visibility = visibilityEnum,
                                visibilityError = null,
                                isLoadFailed = false,
                                isSaveFailed = false,
                                isLoading = false
                            )
                        }
                        return@launch
                    }
                }
            } catch (e: Exception) {
                // Ignore
            }

            isLoaded = false
            _uiState.update {
                it.copy(isLoadFailed = true, isLoading = false)
            }
        }
    }

    fun onVisibilityChange(value: CollectionVisibility) {
        _uiState.update {
            it.copy(
                visibility = value,
                visibilityError = null,
                isSaveFailed = false
            )
        }
    }

    fun saveAccess(onSaved: () -> Unit) {
        val id = collectionId ?: return
        val state = _uiState.value

        if (!isLoaded || state.isLoading) return

        val visibility = state.visibility

        if (visibility == null) {
            _uiState.update {
                it.copy(visibilityError = COLLECTION_VISIBILITY_ERROR)
            }
            return
        }

        _uiState.update { it.copy(isLoading = true, isSaveFailed = false) }

        viewModelScope.launch {
            try {
                val numericId = id.toLongOrNull()
                val token = TokenManager.authHeader
                if (numericId != null && token != null) {
                    val response = NetworkClient.collectionServiceApi.updateCollection(
                        collectionId = numericId,
                        userBearerHeader = token,
                        visibility = visibility.name.lowercase()
                    )
                    if (response.isSuccessful) {
                        _uiState.update { it.copy(isSaveFailed = false, isLoading = false) }
                        onSaved()
                        return@launch
                    }
                }
            } catch (e: Exception) {
                // Ignore
            }

            _uiState.update {
                it.copy(isSaveFailed = true, isLoading = false)
            }
        }
    }
}
