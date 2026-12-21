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
import ru.shelf.client.android.data.mockUserAnna
import ru.shelf.client.android.data.mockUserMe
import ru.shelf.client.android.network.NetworkClient
import ru.shelf.client.android.network.TokenManager
import ru.shelf.client.android.ui.screens.users.FriendsErrorType

data class FriendsUiState(
    val user: User = mockUserMe,
    val currentUserId: String = CURRENT_USER_ID,
    val selectedTab: Int = 0,
    val incomingRequests: List<Friend> = listOf(
        Friend("1", "Лена", "Л", 0xFFD9E0E8),
        Friend("2", "Коля", "К", 0xFFF1D0C1),
        Friend("3", "Саша", "С", 0xFFDAE2D6)
    ),
    val outgoingRequests: List<Friend> = listOf(
        Friend("1", "Мирослава", "М", 0xFFE7DCEB),
        Friend("2", "Артём", "А", 0xFFE8D6C8),
        Friend("3", "Валерия", "В", 0xFFF1D0C1),
        Friend("4", "Никита", "Н", 0xFFDAE2D6)
    ),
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

    fun loadUserById(userId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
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
                    val currentUser = _uiState.value.user.copy(
                        id = userId,
                        friendsPreview = items,
                        friendsCount = items.size
                    )
                    _uiState.update {
                        it.copy(
                            user = currentUser,
                            friendsNextCursor = body.nextCursor,
                            isLoading = false
                        )
                    }
                    loadFriendRequests()
                    return@launch
                }
            } catch (e: Exception) {
                // Fallback to local
            }

            val loaded = when (userId) {
                CURRENT_USER_ID, mockUserMe.id -> mockUserMe
                mockUserAnna.id -> mockUserAnna
                else -> mockUserAnna.copy(id = userId)
            }
            setUser(loaded)
            _uiState.update { it.copy(isLoading = false) }
        }
    }

    private fun loadFriendRequests() {
        val token = TokenManager.authHeader ?: return
        viewModelScope.launch {
            try {
                val incomingRes = NetworkClient.userServiceApi.listFriendRequests(direction = "incoming", limit = 20, authHeader = token)
                val outgoingRes = NetworkClient.userServiceApi.listFriendRequests(direction = "outgoing", limit = 20, authHeader = token)

                val incomingBody = incomingRes.body()
                val incoming = if (incomingRes.isSuccessful && incomingBody != null) {
                    incomingBody.items.map { dto ->
                        Friend(id = dto.user.id, name = dto.user.username, initial = dto.user.username.take(1).uppercase(), avatarUrl = dto.user.avatarUrl)
                    }
                } else null

                val outgoingBody = outgoingRes.body()
                val outgoing = if (outgoingRes.isSuccessful && outgoingBody != null) {
                    outgoingBody.items.map { dto ->
                        Friend(id = dto.user.id, name = dto.user.username, initial = dto.user.username.take(1).uppercase(), avatarUrl = dto.user.avatarUrl)
                    }
                } else null

                _uiState.update { currentState ->
                    currentState.copy(
                        incomingRequests = incoming ?: currentState.incomingRequests,
                        incomingNextCursor = incomingBody?.nextCursor,
                        outgoingRequests = outgoing ?: currentState.outgoingRequests,
                        outgoingNextCursor = outgoingBody?.nextCursor
                    )
                }
            } catch (e: Exception) {
                // Keep local state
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
                    val updatedFriends = currentState.user.friendsPreview + newItems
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
                } else {
                    _uiState.update { it.copy(isFriendsLoadingMore = false) }
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(isFriendsLoadingMore = false) }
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
                            avatarUrl = dto.user.avatarUrl
                        )
                    }
                    _uiState.update {
                        it.copy(
                            incomingRequests = it.incomingRequests + newItems,
                            incomingNextCursor = body.nextCursor,
                            isIncomingLoadingMore = false
                        )
                    }
                } else {
                    _uiState.update { it.copy(isIncomingLoadingMore = false) }
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(isIncomingLoadingMore = false) }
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
                            avatarUrl = dto.user.avatarUrl
                        )
                    }
                    _uiState.update {
                        it.copy(
                            outgoingRequests = it.outgoingRequests + newItems,
                            outgoingNextCursor = body.nextCursor,
                            isOutgoingLoadingMore = false
                        )
                    }
                } else {
                    _uiState.update { it.copy(isOutgoingLoadingMore = false) }
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(isOutgoingLoadingMore = false) }
            }
        }
    }

    fun setUser(user: User) {
        _uiState.update { it.copy(user = user) }
    }

    fun selectTab(index: Int) {
        _uiState.update { it.copy(selectedTab = index) }
    }

    fun acceptRequest(friend: Friend) {
        viewModelScope.launch {
            val token = TokenManager.authHeader
            if (token != null) {
                try {
                    NetworkClient.userServiceApi.acceptFriendRequest(friend.id, token)
                } catch (e: Exception) {
                    // Fallback
                }
            }
            _uiState.update { currentState ->
                val updatedIncoming = currentState.incomingRequests.filter { it.id != friend.id }
                val updatedFriends = currentState.user.friendsPreview + friend
                currentState.copy(
                    incomingRequests = updatedIncoming,
                    user = currentState.user.copy(
                        friendsPreview = updatedFriends,
                        friendsCount = updatedFriends.size
                    ),
                    bannerNotification = "Заявка от ${friend.name} принята"
                )
            }
        }
    }

    fun declineRequest(friend: Friend) {
        viewModelScope.launch {
            val token = TokenManager.authHeader
            if (token != null) {
                try {
                    NetworkClient.userServiceApi.declineOrCancelFriendRequest(friend.id, token)
                } catch (e: Exception) {
                    // Fallback
                }
            }
            _uiState.update { currentState ->
                val updatedIncoming = currentState.incomingRequests.filter { it.id != friend.id }
                currentState.copy(
                    incomingRequests = updatedIncoming,
                    bannerNotification = "Заявка от ${friend.name} отклонена"
                )
            }
        }
    }

    fun cancelRequest(friend: Friend) {
        viewModelScope.launch {
            val token = TokenManager.authHeader
            if (token != null) {
                try {
                    NetworkClient.userServiceApi.declineOrCancelFriendRequest(friend.id, token)
                } catch (e: Exception) {
                    // Fallback
                }
            }
            _uiState.update { currentState ->
                val updatedOutgoing = currentState.outgoingRequests.filter { it.id != friend.id }
                currentState.copy(
                    outgoingRequests = updatedOutgoing,
                    bannerNotification = "Заявка для ${friend.name} отменена"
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
