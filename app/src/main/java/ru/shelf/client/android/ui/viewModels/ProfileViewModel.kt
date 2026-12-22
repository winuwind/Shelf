package ru.shelf.client.android.ui.viewModels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.shelf.client.android.data.CURRENT_USER_ID
import ru.shelf.client.android.data.FriendRequestStatus
import ru.shelf.client.android.data.User
import ru.shelf.client.android.data.UserSessionManager
import ru.shelf.client.android.data.toUser
import ru.shelf.client.android.data.mockUserAnna
import ru.shelf.client.android.data.mockUserMe
import ru.shelf.client.android.network.NetworkClient
import ru.shelf.client.android.network.TokenManager
import ru.shelf.client.android.ui.components.BannerType
import java.util.UUID

data class ProfileUiState(
    val user: User = mockUserMe,
    val currentUserId: String = CURRENT_USER_ID,
    val activeBanner: String? = null,
    val bannerType: BannerType = BannerType.Success,
    val showBlockDialog: Boolean = false,
    val isMenuExpanded: Boolean = false,
    val isLoading: Boolean = false
)

class ProfileViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(ProfileUiState())
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    fun loadUserById(userId: String, onNavigateToNotFound: () -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            try {
                val token = TokenManager.authHeader
                if (userId == CURRENT_USER_ID || userId == mockUserMe.id) {
                    val response = NetworkClient.userServiceApi.getOwnProfile(token ?: "")
                    if (response.isSuccessful && response.body() != null) {
                        val own = response.body()!!
                        UserSessionManager.updateFromOwnProfile(own)
                        val userObj = own.toUser()
                        _uiState.update { it.copy(user = userObj, isLoading = false) }
                        return@launch
                    }
                } else {
                    val response = NetworkClient.userServiceApi.getUserProfile(userId, token)
                    if (response.isSuccessful && response.body() != null) {
                        val pub = response.body()!!
                        val userObj = pub.toUser()
                        _uiState.update { it.copy(user = userObj, isLoading = false) }
                        return@launch
                    }
                }
            } catch (e: Exception) {
                // Fallback to repository
            }

            val loadedUser = fetchUserFromRepository(userId)
            _uiState.update { it.copy(user = loadedUser, isLoading = false) }
        }
    }

    private fun fetchUserFromRepository(userId: String): User {
        val base = ru.shelf.client.android.data.UsersRepository.getById(userId)
            ?: mockUserAnna.copy(id = userId)
        val collections = ru.shelf.client.android.data.CollectionsRepository.getByOwner(userId, CURRENT_USER_ID)
        return if (userId == CURRENT_USER_ID || userId == mockUserMe.id) {
            val myCommunities = ru.shelf.client.android.data.CommunitiesRepository.getUserCommunities(CURRENT_USER_ID)
            base.copy(
                collectionsPreview = collections,
                collectionsCount = collections.size,
                communitiesPreview = myCommunities,
                communitiesCount = myCommunities.size
            )
        } else {
            base.copy(
                collectionsPreview = collections,
                collectionsCount = collections.size
            )
        }
    }

    fun setUser(user: User) {
        _uiState.update { it.copy(user = user) }
    }

    fun showBlockDialog() {
        _uiState.update { it.copy(showBlockDialog = true) }
    }

    fun dismissBlockDialog() {
        _uiState.update { it.copy(showBlockDialog = false) }
    }

    fun confirmBlockUser() {
        viewModelScope.launch {
            val token = TokenManager.authHeader
            val targetUserId = _uiState.value.user.id
            if (token != null) {
                try {
                    NetworkClient.userServiceApi.blockUser(targetUserId, token)
                } catch (e: Exception) {
                    // Fallback
                }
            }
            _uiState.update { currentState ->
                currentState.copy(
                    showBlockDialog = false,
                    user = currentState.user.copy(isBlockedByMe = true),
                    activeBanner = "Пользователь заблокирован",
                    bannerType = BannerType.Blocked
                )
            }
        }
    }

    fun unblockUser() {
        viewModelScope.launch {
            val token = TokenManager.authHeader
            val targetUserId = _uiState.value.user.id
            if (token != null) {
                try {
                    NetworkClient.userServiceApi.unblockUser(targetUserId, token)
                } catch (e: Exception) {
                    // Fallback
                }
            }
            _uiState.update { currentState ->
                currentState.copy(
                    user = currentState.user.copy(isBlockedByMe = false),
                    activeBanner = "Пользователь разблокирован",
                    bannerType = BannerType.Success
                )
            }
        }
    }

    fun addFriend() {
        viewModelScope.launch {
            val token = TokenManager.authHeader
            val targetUserId = _uiState.value.user.id
            if (token != null) {
                try {
                    NetworkClient.userServiceApi.sendFriendRequest(
                        userId = targetUserId,
                        idempotencyKey = UUID.randomUUID().toString(),
                        authHeader = token
                    )
                } catch (e: Exception) {
                    // Fallback
                }
            }
            _uiState.update { currentState ->
                currentState.copy(
                    user = currentState.user.copy(friendRequestStatus = FriendRequestStatus.OUTGOING),
                    activeBanner = "Заявка в друзья отправлена",
                    bannerType = BannerType.Success
                )
            }
        }
    }

    fun removeFriend() {
        viewModelScope.launch {
            val token = TokenManager.authHeader
            val targetUserId = _uiState.value.user.id
            if (token != null) {
                try {
                    NetworkClient.userServiceApi.removeFriend(targetUserId, token)
                } catch (e: Exception) {
                    // Fallback
                }
            }
            _uiState.update { currentState ->
                currentState.copy(
                    user = currentState.user.copy(friendRequestStatus = FriendRequestStatus.NONE),
                    activeBanner = "Пользователь удален из друзей",
                    bannerType = BannerType.Success
                )
            }
        }
    }

    fun dismissBanner() {
        _uiState.update { it.copy(activeBanner = null) }
    }
}
