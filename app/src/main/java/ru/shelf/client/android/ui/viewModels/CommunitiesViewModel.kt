package ru.shelf.client.android.ui.viewModels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.shelf.client.android.data.CURRENT_USER_ID
import ru.shelf.client.android.data.CommunitiesRepository
import ru.shelf.client.android.data.Community
import ru.shelf.client.android.data.User
import ru.shelf.client.android.data.mockUserAnna
import ru.shelf.client.android.data.mockUserMe
import ru.shelf.client.android.network.NetworkClient
import ru.shelf.client.android.network.TokenManager
import ru.shelf.client.android.ui.screens.communities.CommunitiesErrorType

data class CommunitiesUiState(
    val user: User = mockUserMe,
    val currentUserId: String = CURRENT_USER_ID,
    val errorState: CommunitiesErrorType? = null,
    val bannerNotification: String? = null,
    val isLoading: Boolean = false
)

class CommunitiesViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(CommunitiesUiState())
    val uiState: StateFlow<CommunitiesUiState> = _uiState.asStateFlow()

    private var activeUserId: String = CURRENT_USER_ID
    private var explicitUser: User? = null

    init {
        viewModelScope.launch {
            CommunitiesRepository.communities.collect {
                if (explicitUser == null) {
                    refreshFromRepository()
                }
            }
        }
    }

    fun loadUserById(userId: String) {
        explicitUser = null
        activeUserId = userId
        refreshFromRepository()
    }

    private fun refreshFromRepository() {
        viewModelScope.launch {
            try {
                val token = TokenManager.authHeader
                val response = NetworkClient.communityServiceApi.getUserCommunities(
                    userId = activeUserId,
                    limit = 20,
                    userBearerHeader = token
                )
                if (response.isSuccessful && response.body() != null) {
                    val remoteItems = response.body()!!.items.map { dto ->
                        Community(
                            id = dto.id,
                            name = dto.name,
                            imageUrl = dto.imageUrl
                        )
                    }
                    val base = when (activeUserId) {
                        CURRENT_USER_ID, mockUserMe.id -> mockUserMe
                        mockUserAnna.id -> mockUserAnna
                        else -> mockUserAnna.copy(id = activeUserId)
                    }
                    _uiState.update {
                        it.copy(
                            user = base.copy(
                                communitiesPreview = remoteItems,
                                communitiesCount = remoteItems.size
                            )
                        )
                    }
                    return@launch
                }
            } catch (e: Exception) {
                // Fallback to local repo
            }

            val base = when (activeUserId) {
                CURRENT_USER_ID, mockUserMe.id -> mockUserMe
                mockUserAnna.id -> mockUserAnna
                else -> mockUserAnna.copy(id = activeUserId)
            }
            val communities = CommunitiesRepository.getUserCommunities(activeUserId)
            _uiState.update {
                it.copy(
                    user = base.copy(
                        communitiesPreview = communities,
                        communitiesCount = communities.size
                    )
                )
            }
        }
    }

    fun setUser(user: User) {
        explicitUser = user
        _uiState.update { it.copy(user = user) }
    }

    fun leaveCommunity(community: Community) {
        viewModelScope.launch {
            try {
                val token = TokenManager.authHeader
                if (token != null) {
                    NetworkClient.communityServiceApi.leaveCommunity(community.id, token)
                }
            } catch (e: Exception) {
                // Fallback
            }
            CommunitiesRepository.unsubscribe(community.id)
            _uiState.update { currentState ->
                val updatedCommunities = currentState.user.communitiesPreview.filter { it.id != community.id }
                currentState.copy(
                    user = currentState.user.copy(
                        communitiesPreview = updatedCommunities,
                        communitiesCount = updatedCommunities.size
                    ),
                    bannerNotification = "Вы вышли из сообщества ${community.name}"
                )
            }
        }
    }

    fun dismissBanner() {
        _uiState.update { it.copy(bannerNotification = null) }
    }

    fun retryError() {
        _uiState.update { it.copy(errorState = null) }
    }
}
