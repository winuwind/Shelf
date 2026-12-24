package ru.shelf.client.android.ui.viewModels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.shelf.client.android.data.CURRENT_USER_ID
import ru.shelf.client.android.data.Community
import ru.shelf.client.android.data.User
import ru.shelf.client.android.network.NetworkClient
import ru.shelf.client.android.network.TokenManager
import ru.shelf.client.android.ui.screens.communities.CommunitiesErrorType

data class CommunitiesUiState(
    val user: User = User("", "", "", ""),
    val currentUserId: String = CURRENT_USER_ID,
    val errorState: CommunitiesErrorType? = null,
    val bannerNotification: String? = null,
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val nextCursor: String? = null,
    val isLastPage: Boolean = false
)

class CommunitiesViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(CommunitiesUiState())
    val uiState: StateFlow<CommunitiesUiState> = _uiState.asStateFlow()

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
                        isCommunitiesPrivate = userDto.isPrivate
                    )
                    _uiState.update {
                        it.copy(user = user, isLoading = false, errorState = null)
                    }
                    refreshCommunities()
                    return@launch
                }
            } catch (e: Exception) {
                // Ignore
            }

            _uiState.update {
                it.copy(
                    isLoading = false,
                    errorState = CommunitiesErrorType.LOAD_COMMUNITIES_FAILED
                )
            }
        }
    }

    fun setUser(user: User) {
        loadedUserId = user.id
        _uiState.update { it.copy(user = user, errorState = null) }
        refreshCommunities()
    }

    fun refreshCommunities() {
        val userId = loadedUserId ?: return

        viewModelScope.launch {
            try {
                val token = TokenManager.authHeader
                val response = NetworkClient.communityServiceApi.getUserCommunities(
                    userId = userId,
                    limit = 20,
                    cursor = null,
                    userBearerHeader = token
                )
                if (response.isSuccessful && response.body() != null) {
                    val body = response.body()!!
                    val remoteItems = body.items.map { dto ->
                        Community(
                            id = dto.id,
                            name = dto.name,
                            imageUrl = dto.imageUrl
                        )
                    }
                    val nextCursor = body.nextCursor
                    _uiState.update { state ->
                        state.copy(
                            user = state.user.copy(
                                communitiesPreview = remoteItems,
                                communitiesCount = remoteItems.size
                            ),
                            errorState = null,
                            isLoading = false,
                            nextCursor = nextCursor,
                            isLastPage = nextCursor == null || remoteItems.isEmpty()
                        )
                    }
                    return@launch
                } else if (response.code() == 403) {
                    _uiState.update { state ->
                        state.copy(
                            user = state.user.copy(
                                isCommunitiesPrivate = true,
                                communitiesPreview = emptyList(),
                                communitiesCount = 0
                            ),
                            errorState = null,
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
                        communitiesPreview = emptyList(),
                        communitiesCount = 0
                    ),
                    errorState = CommunitiesErrorType.LOAD_COMMUNITIES_FAILED,
                    isLoading = false
                )
            }
        }
    }

    fun loadNextPage() {
        val state = _uiState.value
        if (state.isLoadingMore || state.isLastPage) return
        val cursor = state.nextCursor ?: return
        val userId = loadedUserId ?: return

        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingMore = true) }
            try {
                val token = TokenManager.authHeader
                val response = NetworkClient.communityServiceApi.getUserCommunities(
                    userId = userId,
                    limit = 20,
                    cursor = cursor,
                    userBearerHeader = token
                )
                if (response.isSuccessful && response.body() != null) {
                    val body = response.body()!!
                    val remoteItems = body.items.map { dto ->
                        Community(
                            id = dto.id,
                            name = dto.name,
                            imageUrl = dto.imageUrl
                        )
                    }
                    val nextCursor = body.nextCursor
                    _uiState.update { current ->
                        val existingIds = current.user.communitiesPreview.map { it.id }.toSet()
                        val uniqueNew = remoteItems.filter { it.id !in existingIds }
                        val updatedList = current.user.communitiesPreview + uniqueNew
                        current.copy(
                            user = current.user.copy(
                                communitiesPreview = updatedList,
                                communitiesCount = updatedList.size
                            ),
                            nextCursor = nextCursor,
                            isLastPage = nextCursor == null || remoteItems.isEmpty(),
                            isLoadingMore = false
                        )
                    }
                    return@launch
                }
            } catch (e: Exception) {
                // Ignore
            }
            _uiState.update { it.copy(isLoadingMore = false) }
        }
    }

    fun dismissBanner() {
        _uiState.update { it.copy(bannerNotification = null) }
    }

    fun retryError() {
        _uiState.update { it.copy(errorState = null) }
        val userId = loadedUserId
        if (userId != null) {
            loadUserById(userId)
        } else {
            refreshCommunities()
        }
    }
}
