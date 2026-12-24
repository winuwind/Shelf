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
import ru.shelf.client.android.data.CollectionVisibility
import ru.shelf.client.android.data.User
import ru.shelf.client.android.network.NetworkClient
import ru.shelf.client.android.network.TokenManager
import ru.shelf.client.android.ui.screens.collections.CollectionsErrorType

data class CollectionsUiState(
    val user: User = User("", "", "", ""),
    val currentUserId: String = CURRENT_USER_ID,
    val isLoading: Boolean = false,
    val errorState: CollectionsErrorType? = null,
    val bannerNotification: String? = null
)

class CollectionsViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(CollectionsUiState())
    val uiState: StateFlow<CollectionsUiState> = _uiState.asStateFlow()

    private var loadedUserId: String? = null

    fun loadUserById(userId: String) {
        loadedUserId = userId
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorState = null) }
            try {
                val token = TokenManager.authHeader
                val res = NetworkClient.userServiceApi.getUserProfile(userId, token)
                if (res.isSuccessful && res.body() != null) {
                    val userDto = res.body()!!
                    val user = User(
                        id = userId,
                        name = userDto.username,
                        bio = userDto.description ?: "",
                        avatarUrl = userDto.avatarUrl,
                        coverUrl = userDto.bannerUrl,
                        isPrivate = userDto.isPrivate,
                        isCollectionsPrivate = userDto.isPrivate
                    )
                    _uiState.update {
                        it.copy(user = user, isLoading = false, errorState = null)
                    }
                    refreshCollections()
                    return@launch
                }
            } catch (e: Exception) {
                // Ignore
            }

            _uiState.update {
                it.copy(
                    isLoading = false,
                    errorState = CollectionsErrorType.LOAD_COLLECTIONS_FAILED
                )
            }
        }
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
                val response = NetworkClient.collectionServiceApi.getUserCollections(userId, token)
                if (response.isSuccessful && response.body() != null) {
                    val previews = response.body()!!
                    val collections = previews.map { preview ->
                        val visibilityEnum = when (preview.visibility.lowercase()) {
                            "public" -> CollectionVisibility.PUBLIC
                            "friends" -> CollectionVisibility.FRIENDS_ONLY
                            else -> CollectionVisibility.PRIVATE
                        }
                        Collection(
                            id = preview.id,
                            name = preview.name,
                            visibility = visibilityEnum,
                            dateCreate = preview.createdAt ?: "",
                            countObject = preview.itemsCount,
                            ownerId = userId
                        )
                    }
                    _uiState.update { state ->
                        state.copy(
                            user = state.user.copy(
                                collectionsPreview = collections,
                                collectionsCount = collections.size
                            ),
                            errorState = null,
                            isLoading = false
                        )
                    }
                    return@launch
                } else if (response.code() == 403) {
                    _uiState.update { state ->
                        state.copy(
                            user = state.user.copy(
                                collectionsPreview = emptyList(),
                                collectionsCount = 0
                            ),
                            errorState = CollectionsErrorType.PRIVACY_RESTRICTED,
                            isLoading = false
                        )
                    }
                    return@launch
                }
            } catch (e: Exception) {
                // Ignore
            }

            _uiState.update { state ->
                state.copy(
                    user = state.user.copy(
                        collectionsPreview = emptyList(),
                        collectionsCount = 0
                    ),
                    errorState = CollectionsErrorType.LOAD_COLLECTIONS_FAILED,
                    isLoading = false
                )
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
        val userId = loadedUserId
        if (userId != null) {
            loadUserById(userId)
        } else {
            refreshCollections()
        }
    }
}
