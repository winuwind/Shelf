package ru.shelf.client.android.ui.viewModels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.shelf.client.android.data.CURRENT_USER_ID
import ru.shelf.client.android.data.Friend
import ru.shelf.client.android.data.User
import ru.shelf.client.android.network.NetworkClient
import ru.shelf.client.android.network.TokenManager
import ru.shelf.client.android.ui.screens.users.FriendsErrorType

data class FriendsUiState(
    val user: User = User("", "", "", ""),
    val currentUserId: String = CURRENT_USER_ID,
    val selectedTab: Int = 0,
    val incomingRequests: List<Friend> = emptyList(),
    val outgoingRequests: List<Friend> = emptyList(),
    val friendsNextCursor: String? = null,
    val incomingNextCursor: String? = null,
    val outgoingNextCursor: String? = null,
    val isFriendsLoadingMore: Boolean = false,
    val isIncomingLoadingMore: Boolean = false,
    val isOutgoingLoadingMore: Boolean = false,
    val errorState: FriendsErrorType? = null,
    val bannerNotification: String? = null,
    val isLoading: Boolean = false
)

class FriendsViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(FriendsUiState())
    val uiState: StateFlow<FriendsUiState> = _uiState.asStateFlow()

    private var loadedUserId: String? = null

    fun loadUserById(userId: String) {
        loadedUserId = userId
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorState = null) }
            try {
                val token = TokenManager.authHeader
                val resProfile = NetworkClient.userServiceApi.getUserProfile(userId, token)
                if (resProfile.isSuccessful && resProfile.body() != null) {
                    val dto = resProfile.body()!!
                    val user = User(
                        id = userId,
                        name = dto.username,
                        avatarUrl = dto.avatarUrl,
                        coverUrl = dto.bannerUrl,
                        bio = dto.description ?: "",
                        isPrivate = dto.isPrivate,
                        isFriendsPrivate = dto.isPrivate
                    )
                    _uiState.update { it.copy(user = user, isLoading = false) }
                    refreshFriendsList()
                    refreshIncomingRequests()
                    refreshOutgoingRequests()
                    return@launch
                }
            } catch (e: Exception) {
                // Ignore
            }

            _uiState.update {
                it.copy(
                    isLoading = false,
                    errorState = FriendsErrorType.LOAD_FRIENDS_FAILED
                )
            }
        }
    }

    fun refreshFriendsList() {
        val userId = loadedUserId ?: return
        viewModelScope.launch {
            try {
                val token = TokenManager.authHeader
                val response = NetworkClient.userServiceApi.getUserFriends(userId, limit = 20, authHeader = token)
                if (response.isSuccessful && response.body() != null) {
                    val body = response.body()!!
                    val items = body.items.map { dto ->
                        Friend(
                            id = dto.id,
                            name = dto.username,
                            initial = dto.username.take(1).uppercase(),
                            avatarUrl = dto.avatarUrl
                        )
                    }
                    _uiState.update { state ->
                        state.copy(
                            user = state.user.copy(
                                friendsPreview = items,
                                friendsCount = items.size
                            ),
                            friendsNextCursor = body.nextCursor
                        )
                    }
                }
            } catch (e: Exception) {
                // Ignore
            }
            _uiState.update {
                it.copy(
                    isLoading = false,
                    errorState = FriendsErrorType.LOAD_FRIENDS_FAILED
                )
            }
        }
    }

    fun refreshIncomingRequests() {
        val token = TokenManager.authHeader ?: return
        viewModelScope.launch {
            try {
                val res = NetworkClient.userServiceApi.listFriendRequests(direction = "incoming", limit = 20, authHeader = token)
                if (res.isSuccessful && res.body() != null) {
                    val body = res.body()!!
                    val items = body.items.map { dto ->
                        Friend(
                            id = dto.user.id,
                            name = dto.user.username,
                            initial = dto.user.username.take(1).uppercase(),
                            avatarUrl = dto.user.avatarUrl,
                            requestId = dto.id
                        )
                    }
                    _uiState.update {
                        it.copy(
                            incomingRequests = items,
                            incomingNextCursor = body.nextCursor
                        )
                    }
                }
            } catch (e: Exception) {
                // Ignore
            }
            _uiState.update {
                it.copy(
                    isLoading = false,
                    errorState = FriendsErrorType.LOAD_INCOMING_FAILED
                )
            }
        }
    }

    fun refreshOutgoingRequests() {
        val token = TokenManager.authHeader ?: return
        viewModelScope.launch {
            try {
                val res = NetworkClient.userServiceApi.listFriendRequests(direction = "outgoing", limit = 20, authHeader = token)
                if (res.isSuccessful && res.body() != null) {
                    val body = res.body()!!
                    val items = body.items.map { dto ->
                        Friend(
                            id = dto.user.id,
                            name = dto.user.username,
                            initial = dto.user.username.take(1).uppercase(),
                            avatarUrl = dto.user.avatarUrl,
                            requestId = dto.id
                        )
                    }
                    _uiState.update {
                        it.copy(
                            outgoingRequests = items,
                            outgoingNextCursor = body.nextCursor
                        )
                    }
                }
            } catch (e: Exception) {
                // Ignore
            }
            _uiState.update {
                it.copy(
                    isLoading = false,
                    errorState = FriendsErrorType.LOAD_OUTGOING_FAILED
                )
            }
        }
    }

    fun loadMoreFriends() {
        val currentState = _uiState.value
        val cursor = currentState.friendsNextCursor ?: return
        if (currentState.isFriendsLoadingMore) return

        viewModelScope.launch {
            _uiState.update { it.copy(isFriendsLoadingMore = true) }
            try {
                val token = TokenManager.authHeader
                val response = NetworkClient.userServiceApi.getUserFriends(
                    userId = currentState.user.id,
                    limit = 20,
                    cursor = cursor,
                    authHeader = token
                )
                if (response.isSuccessful && response.body() != null) {
                    val body = response.body()!!
                    val newItems = body.items.map { dto ->
                        Friend(
                            id = dto.id,
                            name = dto.username,
                            initial = dto.username.take(1).uppercase(),
                            avatarUrl = dto.avatarUrl
                        )
                    }
                    val existingIds = currentState.user.friendsPreview.map { it.id }.toSet()
                    val uniqueNew = newItems.filter { it.id !in existingIds }
                    val updatedFriends = currentState.user.friendsPreview + uniqueNew
                    val updatedUser = currentState.user.copy(
                        friendsPreview = updatedFriends,
                        friendsCount = updatedFriends.size
                    )
                    _uiState.update {
                        it.copy(
                            user = updatedUser,
                            friendsNextCursor = body.nextCursor,
                            isFriendsLoadingMore = false
                        )
                    }
                    return@launch
                }
            } catch (e: Exception) {
                // Ignore
            }
            _uiState.update { it.copy(isFriendsLoadingMore = false) }
            _uiState.update {
                it.copy(
                    isLoading = false,
                    errorState = FriendsErrorType.LOAD_FRIENDS_FAILED
                )
            }
        }
    }

    fun loadMoreIncomingRequests() {
        val currentState = _uiState.value
        val cursor = currentState.incomingNextCursor ?: return
        if (currentState.isIncomingLoadingMore) return

        viewModelScope.launch {
            _uiState.update { it.copy(isIncomingLoadingMore = true) }
            try {
                val token = TokenManager.authHeader ?: return@launch
                val response = NetworkClient.userServiceApi.listFriendRequests(
                    direction = "incoming",
                    limit = 20,
                    cursor = cursor,
                    authHeader = token
                )
                if (response.isSuccessful && response.body() != null) {
                    val body = response.body()!!
                    val newItems = body.items.map { dto ->
                        Friend(
                            id = dto.user.id,
                            name = dto.user.username,
                            initial = dto.user.username.take(1).uppercase(),
                            avatarUrl = dto.user.avatarUrl,
                            requestId = dto.id
                        )
                    }
                    val existingIds = currentState.incomingRequests.map { it.id }.toSet()
                    val uniqueNew = newItems.filter { it.id !in existingIds }
                    _uiState.update {
                        it.copy(
                            incomingRequests = it.incomingRequests + uniqueNew,
                            incomingNextCursor = body.nextCursor,
                            isIncomingLoadingMore = false
                        )
                    }
                    return@launch
                }
            } catch (e: Exception) {
                // Ignore
            }
            _uiState.update { it.copy(isIncomingLoadingMore = false) }
            _uiState.update {
                it.copy(
                    isLoading = false,
                    errorState = FriendsErrorType.LOAD_INCOMING_FAILED
                )
            }
        }
    }

    fun loadMoreOutgoingRequests() {
        val currentState = _uiState.value
        val cursor = currentState.outgoingNextCursor ?: return
        if (currentState.isOutgoingLoadingMore) return

        viewModelScope.launch {
            _uiState.update { it.copy(isOutgoingLoadingMore = true) }
            try {
                val token = TokenManager.authHeader ?: return@launch
                val response = NetworkClient.userServiceApi.listFriendRequests(
                    direction = "outgoing",
                    limit = 20,
                    cursor = cursor,
                    authHeader = token
                )
                if (response.isSuccessful && response.body() != null) {
                    val body = response.body()!!
                    val newItems = body.items.map { dto ->
                        Friend(
                            id = dto.user.id,
                            name = dto.user.username,
                            initial = dto.user.username.take(1).uppercase(),
                            avatarUrl = dto.user.avatarUrl,
                            requestId = dto.id
                        )
                    }
                    val existingIds = currentState.outgoingRequests.map { it.id }.toSet()
                    val uniqueNew = newItems.filter { it.id !in existingIds }
                    _uiState.update {
                        it.copy(
                            outgoingRequests = it.outgoingRequests + uniqueNew,
                            outgoingNextCursor = body.nextCursor,
                            isOutgoingLoadingMore = false
                        )
                    }
                    return@launch
                }
            } catch (e: Exception) {
                // Ignore
            }
            _uiState.update { it.copy(isOutgoingLoadingMore = false) }
            _uiState.update {
                it.copy(
                    isLoading = false,
                    errorState = FriendsErrorType.LOAD_OUTGOING_FAILED
                )
            }
        }
    }

    fun setUser(user: User) {
        loadedUserId = user.id
        _uiState.update { it.copy(user = user, errorState = null) }
        refreshFriendsList()
        refreshIncomingRequests()
        refreshOutgoingRequests()
    }

    fun selectTab(index: Int) {
        _uiState.update { it.copy(selectedTab = index) }
    }

    fun acceptRequest(friend: Friend) {
        val reqId = friend.requestId ?: friend.id
        viewModelScope.launch {
            try {
                val token = TokenManager.authHeader
                if (token != null) {
                    val res = NetworkClient.userServiceApi.acceptFriendRequest(reqId, token)
                    if (res.isSuccessful) {
                        _uiState.update { it.copy(bannerNotification = "Заявка от ${friend.name} принята") }
                        refreshFriendsList()
                        refreshIncomingRequests()
                        return@launch
                    }
                }
            } catch (e: Exception) {
                // Ignore
            }
            _uiState.update { it.copy(bannerNotification = "Не удалось принять заявку") }
        }
    }

    fun declineRequest(friend: Friend) {
        val reqId = friend.requestId ?: friend.id
        viewModelScope.launch {
            try {
                val token = TokenManager.authHeader
                if (token != null) {
                    val res = NetworkClient.userServiceApi.declineOrCancelFriendRequest(reqId, token)
                    if (res.isSuccessful) {
                        _uiState.update { it.copy(bannerNotification = "Заявка от ${friend.name} отклонена") }
                        refreshIncomingRequests()
                        return@launch
                    }
                }
            } catch (e: Exception) {
                // Ignore
            }
            _uiState.update { it.copy(bannerNotification = "Не удалось отклонить заявку") }
        }
    }

    fun cancelRequest(friend: Friend) {
        val reqId = friend.requestId ?: friend.id
        viewModelScope.launch {
            try {
                val token = TokenManager.authHeader
                if (token != null) {
                    val res = NetworkClient.userServiceApi.declineOrCancelFriendRequest(reqId, token)
                    if (res.isSuccessful) {
                        _uiState.update { it.copy(bannerNotification = "Заявка для ${friend.name} отменена") }
                        refreshOutgoingRequests()
                        return@launch
                    }
                }
            } catch (e: Exception) {
                // Ignore
            }
            _uiState.update { it.copy(bannerNotification = "Не удалось отменить заявку") }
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
        }
    }
}
