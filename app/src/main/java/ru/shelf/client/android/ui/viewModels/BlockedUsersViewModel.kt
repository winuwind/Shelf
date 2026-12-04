
package ru.shelf.client.android.ui.viewModels

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import ru.shelf.client.android.data.BlockedUsersRepository
import ru.shelf.client.android.data.UserListItem

data class BlockedUsersUiState(
    val users: List<UserListItem> = emptyList(),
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

    fun unblock(user: UserListItem) {
        try {
            val isUnblocked = BlockedUsersRepository.unblockUser(user.id)

            if (isUnblocked) {
                _uiState.update {
                    it.copy(
                        users = it.users.filterNot { blockedUser ->
                            blockedUser.id == user.id
                        },
                        unblockFailedUser = null
                    )
                }
            } else {
                _uiState.update {
                    it.copy(unblockFailedUser = user)
                }
            }
        } catch (e: Exception) {
            _uiState.update {
                it.copy(unblockFailedUser = user)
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
