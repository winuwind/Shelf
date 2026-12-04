package ru.shelf.client.android.ui.viewModels

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import ru.shelf.client.android.data.CURRENT_USER_ID
import ru.shelf.client.android.data.FriendRequestStatus
import ru.shelf.client.android.data.User
import ru.shelf.client.android.data.mockUserAnna
import ru.shelf.client.android.data.mockUserMe
import ru.shelf.client.android.ui.components.BannerType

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

    fun loadUserById(userId: String) {
        _uiState.update { it.copy(isLoading = true) }
        val loadedUser = fetchUserFromRepository(userId)
        _uiState.update { it.copy(user = loadedUser, isLoading = false) }
    }

    private fun fetchUserFromRepository(userId: String): User {
        val base = ru.shelf.client.android.data.UsersRepository.getById(userId)
            ?: mockUserAnna.copy(id = userId)
        val collections = ru.shelf.client.android.data.CollectionsRepository.getByOwner(userId, CURRENT_USER_ID)
        val withCollections = base.copy(
            collectionsPreview = collections,
            collectionsCount = collections.size
        )
        return if (userId == CURRENT_USER_ID || userId == mockUserMe.id) {

            val myCommunities = ru.shelf.client.android.data.CommunitiesRepository.getUserCommunities(CURRENT_USER_ID)
            base.copy(
                communitiesPreview = myCommunities,
                communitiesCount = myCommunities.size
            )
        } else {
            base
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
        _uiState.update { currentState ->
            currentState.copy(
                showBlockDialog = false,
                user = currentState.user.copy(isBlockedByMe = true),
                activeBanner = "Пользователь заблокирован",
                bannerType = BannerType.Blocked
            )
        }
    }

    fun unblockUser() {
        _uiState.update { currentState ->
            currentState.copy(
                user = currentState.user.copy(isBlockedByMe = false),
                activeBanner = "Пользователь разблокирован",
                bannerType = BannerType.Success
            )
        }
    }

    fun addFriend() {
        _uiState.update { currentState ->
            currentState.copy(
                user = currentState.user.copy(friendRequestStatus = FriendRequestStatus.OUTGOING),
                activeBanner = "Заявка в друзья отправлена",
                bannerType = BannerType.Success
            )
        }
    }

    fun removeFriend() {
        _uiState.update { currentState ->
            currentState.copy(
                user = currentState.user.copy(friendRequestStatus = FriendRequestStatus.NONE),
                activeBanner = "Пользователь удален из друзей",
                bannerType = BannerType.Success
            )
        }
    }

    fun dismissBanner() {
        _uiState.update { it.copy(activeBanner = null) }
    }
}
