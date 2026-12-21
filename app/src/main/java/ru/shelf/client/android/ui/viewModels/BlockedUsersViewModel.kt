package ru.shelf.client.android.ui.viewModels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.shelf.client.android.data.BlockedUsersRepository
import ru.shelf.client.android.data.UserListItem
import ru.shelf.client.android.network.NetworkClient
import ru.shelf.client.android.network.TokenManager

data class BlockedUsersUiState(
    val users: List<UserListItem> = emptyList(),
    val nextCursor: String? = null,
    val isLoadingMore: Boolean = false,
    val isLoadFailed: Boolean = false,
    val unblockFailedUser: UserListItem? = null
)

class BlockedUsersViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(BlockedUsersUiState())
    val uiState: StateFlow<BlockedUsersUiState> = _uiState.asStateFlow()

    init {
        loadBlockedUsers()
    }

    fun loadBlockedUsers() {
        viewModelScope.launch {
            try {
                val token = TokenManager.authHeader
                if (token != null) {
                    val response = NetworkClient.userServiceApi.getBlockedUsers(limit = 20, authHeader = token)
                    if (response.isSuccessful && response.body() != null) {
                        val body = response.body()!!
                        val items = body.items.map { dto ->
                            UserListItem(
                                id = dto.id,
                                name = dto.username,
                                initial = dto.username.take(1).uppercase(),
                                avatarUrl = dto.avatarUrl
                            )
                        }
                        _uiState.update {
                            it.copy(
                                users = items,
                                nextCursor = body.nextCursor,
                                isLoadFailed = false,
                                unblockFailedUser = null
                            )
                        }
                        return@launch
                    }
                }
            } catch (e: Exception) {
                // Fallback to local repository
            }

            try {
                val users = BlockedUsersRepository.getBlockedUsers()
                _uiState.update {
                    it.copy(
                        users = users,
                        isLoadFailed = false,
                        unblockFailedUser = null
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(isLoadFailed = true)
                }
            }
        }
    }

    fun loadMoreBlockedUsers() {
        val cursor = _uiState.value.nextCursor ?: return
        if (_uiState.value.isLoadingMore) return

        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingMore = true) }
            try {
                val token = TokenManager.authHeader
                if (token != null) {
                    val response = NetworkClient.userServiceApi.getBlockedUsers(limit = 20, cursor = cursor, authHeader = token)
                    if (response.isSuccessful && response.body() != null) {
                        val body = response.body()!!
                        val newItems = body.items.map { dto ->
                            UserListItem(
                                id = dto.id,
                                name = dto.username,
                                initial = dto.username.take(1).uppercase(),
                                avatarUrl = dto.avatarUrl
                            )
                        }
                        _uiState.update {
                            it.copy(
                                users = it.users + newItems,
                                nextCursor = body.nextCursor,
                                isLoadingMore = false
                            )
                        }
                        return@launch
                    }
                }
            } catch (e: Exception) {
                // Ignore
            }
            _uiState.update { it.copy(isLoadingMore = false) }
        }
    }

    fun unblock(user: UserListItem) {
        viewModelScope.launch {
            try {
                val token = TokenManager.authHeader
                if (token != null) {
                    val response = NetworkClient.userServiceApi.unblockUser(user.id, token)
                    if (response.isSuccessful) {
                        BlockedUsersRepository.unblockUser(user.id)
                        _uiState.update {
                            it.copy(
                                users = it.users.filterNot { blockedUser -> blockedUser.id == user.id },
                                unblockFailedUser = null
                            )
                        }
                        return@launch
                    }
                }
            } catch (e: Exception) {
                // Fallback
            }

            try {
                val isUnblocked = BlockedUsersRepository.unblockUser(user.id)
                if (isUnblocked) {
                    _uiState.update {
                        it.copy(
                            users = it.users.filterNot { blockedUser -> blockedUser.id == user.id },
                            unblockFailedUser = null
                        )
                    }
                } else {
                    _uiState.update { it.copy(unblockFailedUser = user) }
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(unblockFailedUser = user) }
            }
        }
    }

    fun retryUnblock() {
        _uiState.value.unblockFailedUser?.let(::unblock)
    }

    fun retryLoad() {
        loadBlockedUsers()
    }
}
