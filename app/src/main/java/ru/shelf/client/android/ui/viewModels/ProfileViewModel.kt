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
import ru.shelf.client.android.data.Community
import ru.shelf.client.android.data.Friend
import ru.shelf.client.android.data.FriendRequestStatus
import ru.shelf.client.android.data.User
import ru.shelf.client.android.data.UserSessionManager
import ru.shelf.client.android.data.toUser
import ru.shelf.client.android.network.NetworkClient
import ru.shelf.client.android.network.TokenManager
import ru.shelf.client.android.ui.components.BannerType
import java.util.UUID

data class ProfileUiState(
    val user: User = User("", "", "", ""),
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

    private var targetUserId: String? = null
    private var activeIncomingRequestId: String? = null
    private var activeOutgoingRequestId: String? = null

    fun loadUserById(userId: String, onNavigateToNotFound: () -> Unit = {}) {
        targetUserId = userId
        val sessionUser = UserSessionManager.currentUserState.value
        val myId = sessionUser?.id ?: CURRENT_USER_ID
        _uiState.update { it.copy(currentUserId = myId, isLoading = true) }

        viewModelScope.launch {
            val token = TokenManager.authHeader
            val isOwn = (userId == myId || userId == CURRENT_USER_ID)

            var userObj: User? = null

            try {
                if (isOwn) {
                    val response = NetworkClient.userServiceApi.getOwnProfile(token ?: "")
                    if (response.isSuccessful && response.body() != null) {
                        val own = response.body()!!
                        UserSessionManager.updateFromOwnProfile(own)
                        userObj = own.toUser()
                    }
                } else {
                    val response = NetworkClient.userServiceApi.getUserProfile(userId, token)
                    if (response.code() == 404) {
                        _uiState.update { it.copy(isLoading = false) }
                        onNavigateToNotFound()
                        return@launch
                    }
                    if (response.isSuccessful && response.body() != null) {
                        val pub = response.body()!!
                        userObj = pub.toUser().copy(
                            isFriend = pub.relationship?.isFriend == true,
                            isBlockedByMe = pub.relationship?.blockedByMe == true,
                            isBlockedMe = pub.relationship?.blockedMe == true
                        )
                    }
                }
            } catch (e: Exception) {
                // Ignore
            }

            if (userObj == null) {
                _uiState.update { it.copy(isLoading = false) }
                onNavigateToNotFound()
                return@launch
            }

            // Fetch Friends Preview (10)
            try {
                val friendsRes = NetworkClient.userServiceApi.getUserFriends(userId = userId, limit = 10, authHeader = token)
                if (friendsRes.isSuccessful && friendsRes.body() != null) {
                    val body = friendsRes.body()!!
                    val friendsList = body.items.map { dto ->
                        Friend(
                            id = dto.id,
                            name = dto.username,
                            initial = dto.username.take(1).uppercase(),
                            avatarUrl = dto.avatarUrl
                        )
                    }
                    val updatedCount = if (userObj.friendsCount > 0) userObj.friendsCount else friendsList.size
                    userObj = userObj.copy(friendsPreview = friendsList, friendsCount = updatedCount)
                }
            } catch (e: Exception) {
                // Ignore
            }

            // Fetch Communities Preview (3)
            try {
                val commRes = NetworkClient.communityServiceApi.getUserCommunities(userId = userId, limit = 10000, userBearerHeader = token)
                if (commRes.isSuccessful && commRes.body() != null) {
                    val body = commRes.body()!!
                    val commList = body.items.map { dto ->
                        Community(
                            id = dto.id,
                            name = dto.name,
                            imageUrl = dto.imageUrl
                        )
                    }
                    userObj = userObj.copy(communitiesPreview = commList.take(3), communitiesCount = commList.size)
                } else if (commRes.code() == 403) {
                    userObj = userObj.copy(isCommunitiesPrivate = true, communitiesPreview = emptyList(), communitiesCount = 0)
                }
            } catch (e: Exception) {
                // Ignore
            }

            // Fetch Collections Preview (5)
            try {
                val colRes = NetworkClient.collectionServiceApi.getUserCollections(userId, token)
                if (colRes.isSuccessful && colRes.body() != null) {
                    val previews = colRes.body()!!
                    val collections = previews.map { dto ->
                        val visibilityEnum = when (dto.visibility.lowercase()) {
                            "public" -> CollectionVisibility.PUBLIC
                            "friends" -> CollectionVisibility.FRIENDS_ONLY
                            else -> CollectionVisibility.PRIVATE
                        }
                        Collection(
                            id = dto.id,
                            name = dto.name,
                            visibility = visibilityEnum,
                            countObject = dto.itemsCount,
                            ownerId = userId
                        )
                    }
                    userObj = userObj.copy(collectionsPreview = collections.take(5), collectionsCount = collections.size)
                } else if (colRes.code() == 403) {
                    userObj = userObj.copy(isCollectionsPrivate = true, collectionsPreview = emptyList(), collectionsCount = 0)
                }
            } catch (e: Exception) {
                // Ignore
            }

            // Check friend request status for non-own, non-friend, non-blocked users
            activeIncomingRequestId = null
            activeOutgoingRequestId = null
            if (!isOwn && !userObj.isBlockedByMe && !userObj.isFriend && token != null) {
                try {
                    val incomingRes = NetworkClient.userServiceApi.listFriendRequests(direction = "incoming", limit = 10000, authHeader = token)
                    if (incomingRes.isSuccessful && incomingRes.body() != null) {
                        val match = incomingRes.body()!!.items.find { it.user.id == userId }
                        if (match != null) {
                            activeIncomingRequestId = match.id
                            userObj = userObj.copy(friendRequestStatus = FriendRequestStatus.INCOMING)
                        }
                    }
                    if (userObj.friendRequestStatus == FriendRequestStatus.NONE) {
                        val outgoingRes = NetworkClient.userServiceApi.listFriendRequests(direction = "outgoing", limit = 10000, authHeader = token)
                        if (outgoingRes.isSuccessful && outgoingRes.body() != null) {
                            val match = outgoingRes.body()!!.items.find { it.user.id == userId }
                            if (match != null) {
                                activeOutgoingRequestId = match.id
                                userObj = userObj.copy(friendRequestStatus = FriendRequestStatus.OUTGOING)
                            }
                        }
                    }
                } catch (e: Exception) {
                    // Ignore
                }
            }

            _uiState.update { it.copy(user = userObj!!, isLoading = false) }
        }
    }

    fun refreshCurrentProfile(onNavigateToNotFound: () -> Unit = {}) {
        val uid = targetUserId ?: return
        loadUserById(uid, onNavigateToNotFound)
    }

    fun setUser(user: User) {
        targetUserId = user.id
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
            val uid = targetUserId ?: _uiState.value.user.id
            if (token != null) {
                try {
                    val res = NetworkClient.userServiceApi.blockUser(uid, token)
                    if (res.isSuccessful) {
                        _uiState.update { currentState ->
                            currentState.copy(
                                showBlockDialog = false,
                                user = currentState.user.copy(isBlockedByMe = true, isFriend = false, friendRequestStatus = FriendRequestStatus.NONE),
                                activeBanner = "Пользователь заблокирован",
                                bannerType = BannerType.Blocked
                            )
                        }
                        refreshCurrentProfile()
                        return@launch
                    }
                } catch (e: Exception) {
                    // Ignore
                }
            }
            _uiState.update { it.copy(activeBanner = "Не удалось заблокировать пользователя", bannerType = BannerType.Failed) }
        }
    }

    fun unblockUser() {
        viewModelScope.launch {
            val token = TokenManager.authHeader
            val uid = targetUserId ?: _uiState.value.user.id
            if (token != null) {
                try {
                    val res = NetworkClient.userServiceApi.unblockUser(uid, token)
                    if (res.isSuccessful) {
                        _uiState.update { currentState ->
                            currentState.copy(
                                user = currentState.user.copy(isBlockedByMe = false),
                                activeBanner = "Пользователь разблокирован",
                                bannerType = BannerType.Success
                            )
                        }
                        refreshCurrentProfile()
                        return@launch
                    }
                } catch (e: Exception) {
                    // Ignore
                }
            }
            _uiState.update { it.copy(activeBanner = "Не удалось разблокировать пользователя", bannerType = BannerType.Failed) }
        }
    }

    fun addFriend() {
        viewModelScope.launch {
            val token = TokenManager.authHeader
            val uid = targetUserId ?: _uiState.value.user.id
            if (token != null) {
                try {
                    val res = NetworkClient.userServiceApi.sendFriendRequest(
                        userId = uid,
                        idempotencyKey = UUID.randomUUID().toString(),
                        authHeader = token
                    )
                    if (res.isSuccessful) {
                        _uiState.update { currentState ->
                            currentState.copy(
                                user = currentState.user.copy(friendRequestStatus = FriendRequestStatus.OUTGOING),
                                activeBanner = "Заявка в друзья отправлена",
                                bannerType = BannerType.Success
                            )
                        }
                        refreshCurrentProfile()
                        return@launch
                    }
                } catch (e: Exception) {
                    // Ignore
                }
            }
            _uiState.update { it.copy(activeBanner = "Не удалось отправить заявку в друзья", bannerType = BannerType.Failed) }
        }
    }

    fun acceptFriendRequest() {
        viewModelScope.launch {
            val token = TokenManager.authHeader
            val reqId = activeIncomingRequestId
            if (token != null && reqId != null) {
                try {
                    val res = NetworkClient.userServiceApi.acceptFriendRequest(reqId, token)
                    if (res.isSuccessful) {
                        _uiState.update { currentState ->
                            currentState.copy(
                                user = currentState.user.copy(isFriend = true, friendRequestStatus = FriendRequestStatus.NONE),
                                activeBanner = "Заявка в друзья принята",
                                bannerType = BannerType.Success
                            )
                        }
                        refreshCurrentProfile()
                        return@launch
                    }
                } catch (e: Exception) {
                    // Ignore
                }
            }
            _uiState.update { it.copy(activeBanner = "Не удалось принять заявку", bannerType = BannerType.Failed) }
        }
    }

    fun declineFriendRequest() {
        viewModelScope.launch {
            val token = TokenManager.authHeader
            val reqId = activeIncomingRequestId
            if (token != null && reqId != null) {
                try {
                    val res = NetworkClient.userServiceApi.declineOrCancelFriendRequest(reqId, token)
                    if (res.isSuccessful) {
                        _uiState.update { currentState ->
                            currentState.copy(
                                user = currentState.user.copy(friendRequestStatus = FriendRequestStatus.NONE),
                                activeBanner = "Заявка в друзья отклонена",
                                bannerType = BannerType.Success
                            )
                        }
                        refreshCurrentProfile()
                        return@launch
                    }
                } catch (e: Exception) {
                    // Ignore
                }
            }
            _uiState.update { it.copy(activeBanner = "Не удалось отклонить заявку", bannerType = BannerType.Failed) }
        }
    }

    fun cancelFriendRequest() {
        viewModelScope.launch {
            val token = TokenManager.authHeader
            val reqId = activeOutgoingRequestId
            if (token != null && reqId != null) {
                try {
                    val res = NetworkClient.userServiceApi.declineOrCancelFriendRequest(reqId, token)
                    if (res.isSuccessful) {
                        _uiState.update { currentState ->
                            currentState.copy(
                                user = currentState.user.copy(friendRequestStatus = FriendRequestStatus.NONE),
                                activeBanner = "Заявка в друзья отменена",
                                bannerType = BannerType.Success
                            )
                        }
                        refreshCurrentProfile()
                        return@launch
                    }
                } catch (e: Exception) {
                    // Ignore
                }
            }
            _uiState.update { it.copy(activeBanner = "Не удалось отменить заявку", bannerType = BannerType.Failed) }
        }
    }

    fun removeFriend() {
        viewModelScope.launch {
            val token = TokenManager.authHeader
            val uid = targetUserId ?: _uiState.value.user.id
            if (token != null) {
                try {
                    val res = NetworkClient.userServiceApi.removeFriend(uid, token)
                    if (res.isSuccessful) {
                        _uiState.update { currentState ->
                            currentState.copy(
                                user = currentState.user.copy(isFriend = false, friendRequestStatus = FriendRequestStatus.NONE),
                                activeBanner = "Пользователь удален из друзей",
                                bannerType = BannerType.Success
                            )
                        }
                        refreshCurrentProfile()
                        return@launch
                    }
                } catch (e: Exception) {
                    // Ignore
                }
            }
            _uiState.update { it.copy(activeBanner = "Не удалось удалить из друзей", bannerType = BannerType.Failed) }
        }
    }

    fun dismissBanner() {
        _uiState.update { it.copy(activeBanner = null) }
    }
}
