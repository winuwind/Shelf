package ru.shelf.client.android.ui.viewModels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.shelf.client.android.data.CURRENT_USER_ID
import ru.shelf.client.android.data.Collection
import ru.shelf.client.android.data.CollectionsRepository
import ru.shelf.client.android.data.User
import ru.shelf.client.android.data.UsersRepository
import ru.shelf.client.android.data.mockUserAnna
import ru.shelf.client.android.data.mockUserMe
import ru.shelf.client.android.network.NetworkClient
import ru.shelf.client.android.network.TokenManager
import ru.shelf.client.android.ui.screens.collections.CollectionsErrorType

data class CollectionsUiState(
    val user: User = mockUserMe,
    val currentUserId: String = CURRENT_USER_ID,
    val errorState: CollectionsErrorType? = null,
    val bannerNotification: String? = null
)

class CollectionsViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(CollectionsUiState())
    val uiState: StateFlow<CollectionsUiState> = _uiState.asStateFlow()

    private var loadedUserId: String? = null

    fun loadUserById(userId: String) {
        val loadedUser = UsersRepository.getById(userId)
            ?: mockUserAnna.copy(id = userId)

        setUser(loadedUser)
    }

    fun setUser(user: User) {
        loadedUserId = user.id

        _uiState.update {
            it.copy(
                user = user,
                errorState = null
            )
        }

        refreshCollections()
    }

    fun refreshCollections() {
        val userId = loadedUserId ?: return

        viewModelScope.launch {
            try {
                val token = TokenManager.authHeader
                if (token != null) {
                    val response = NetworkClient.collectionServiceApi.getUserCollections(userId, token)
                    if (response.isSuccessful && response.body() != null) {
                        val previews = response.body()!!
                        val collections = previews.map { preview ->
                            Collection(
                                id = preview.id.toString(),
                                name = preview.name,
                                ownerId = userId
                            )
                        }
                        _uiState.update { state ->
                            state.copy(
                                user = state.user.copy(
                                    collectionsPreview = collections,
                                    collectionsCount = collections.size
                                ),
                                errorState = null
                            )
                        }
                        return@launch
                    }
                }
            } catch (e: Exception) {
                // Fallback
            }

            try {
                val collections = CollectionsRepository.getByOwner(
                    ownerId = userId,
                    viewerUserId = _uiState.value.currentUserId
                )
                _uiState.update { state ->
                    state.copy(
                        user = state.user.copy(
                            collectionsPreview = collections,
                            collectionsCount = collections.size
                        ),
                        errorState = null
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(errorState = CollectionsErrorType.LOAD_COLLECTIONS_FAILED)
                }
            }
        }
    }

    fun dismissBanner() {
        _uiState.update {
            it.copy(bannerNotification = null)
        }
    }

    fun retryError() {
        _uiState.update {
            it.copy(errorState = null)
        }

        refreshCollections()
    }
}
