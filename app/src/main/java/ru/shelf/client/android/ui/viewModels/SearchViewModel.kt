package ru.shelf.client.android.ui.viewModels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.shelf.client.android.data.CommunitiesRepository
import ru.shelf.client.android.data.Community
import ru.shelf.client.android.data.Friend
import ru.shelf.client.android.data.User
import ru.shelf.client.android.data.mockUserAnna
import ru.shelf.client.android.data.mockUserMaksimOutgoing
import ru.shelf.client.android.network.NetworkClient

val mockSearchUsers = listOf(
    mockUserAnna,
    mockUserMaksimOutgoing,
    User(
        id = "user_3",
        name = "Екатерина Смирнова",
        bio = "Люблю классическую литературу и кино 60-х.",
        friendsPreview = listOf(Friend("1", "M", "M"))
    ),
    User(
        id = "user_4",
        name = "Иван Петров",
        bio = "Геймер, анимешник, коллекционирую фигурки.",
        friendsPreview = emptyList()
    )
)

enum class SearchTab(val title: String) {
    USERS("Пользователи"),
    COMMUNITIES("Сообщества")
}

data class SearchUiState(
    val selectedTab: SearchTab = SearchTab.USERS,
    val searchQuery: String = "",
    val usersResult: List<User> = emptyList(),
    val communitiesResult: List<Community> = emptyList(),
    val usersNextCursor: String? = null,
    val isLoadingMore: Boolean = false,
    val isLoading: Boolean = false,
    val isError: Boolean = false
) {
    val isSearchStarted: Boolean
        get() = searchQuery.trim().length >= 2

    val isResultsEmpty: Boolean
        get() = isSearchStarted && ((selectedTab == SearchTab.USERS && usersResult.isEmpty()) ||
            (selectedTab == SearchTab.COMMUNITIES && communitiesResult.isEmpty()))
}

class SearchViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(SearchUiState())
    val uiState: StateFlow<SearchUiState> = _uiState.asStateFlow()

    init {
        performSearch()
        viewModelScope.launch {
            CommunitiesRepository.communities.collect {
                performSearch()
            }
        }
    }

    fun onSearchQueryChange(query: String) {
        _uiState.update { it.copy(searchQuery = query, isError = false) }
        performSearch()
    }

    fun onTabSelect(tab: SearchTab) {
        _uiState.update { it.copy(selectedTab = tab, isError = false) }
        performSearch()
    }

    fun clearSearchQuery() {
        _uiState.update { it.copy(searchQuery = "", isError = false) }
        performSearch()
    }

    fun retrySearch() {
        _uiState.update { it.copy(isError = false) }
        performSearch()
    }

    fun loadMoreUsers() {
        val currentState = _uiState.value
        val cursor = currentState.usersNextCursor ?: return
        if (currentState.isLoadingMore || currentState.selectedTab != SearchTab.USERS) return

        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingMore = true) }
            try {
                val query = currentState.searchQuery.trim()
                val response = NetworkClient.userServiceApi.searchUsers(query = query, limit = 20, cursor = cursor)
                if (response.isSuccessful && response.body() != null) {
                    val body = response.body()!!
                    val newItems = body.items.map { card ->
                        User(
                            id = card.id,
                            name = card.username,
                            avatarUrl = card.avatarUrl,
                            bio = "Пользователь «Полка»"
                        )
                    }
                    _uiState.update {
                        it.copy(
                            usersResult = it.usersResult + newItems,
                            usersNextCursor = body.nextCursor,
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

    private fun performSearch() {
        val query = _uiState.value.searchQuery.trim()

        if (query.length < 2) {
            _uiState.update {
                it.copy(
                    usersResult = emptyList(),
                    communitiesResult = emptyList(),
                    usersNextCursor = null
                )
            }
            return
        }

        viewModelScope.launch {
            try {
                val commResponse = NetworkClient.communityServiceApi.getCommunities(query = query, limit = 20)
                if (commResponse.isSuccessful && commResponse.body() != null) {
                    val remoteCommunities = commResponse.body()!!.items.map { dto ->
                        Community(
                            id = dto.id,
                            name = dto.name,
                            imageUrl = dto.imageUrl
                        )
                    }
                    if (remoteCommunities.isNotEmpty()) {
                        _uiState.update { it.copy(communitiesResult = remoteCommunities) }
                    }
                }
            } catch (e: Exception) {
                // Fallback
            }

            try {
                val response = NetworkClient.userServiceApi.searchUsers(query = query, limit = 20)
                if (response.isSuccessful && response.body() != null) {
                    val body = response.body()!!
                    val remoteUsers = body.items.map { card ->
                        User(
                            id = card.id,
                            name = card.username,
                            avatarUrl = card.avatarUrl,
                            bio = "Пользователь «Полка»"
                        )
                    }
                    _uiState.update {
                        it.copy(
                            usersResult = remoteUsers.ifEmpty {
                                mockSearchUsers.filter { user ->
                                    user.name.contains(query, ignoreCase = true) || user.bio.contains(query, ignoreCase = true)
                                }
                            },
                            usersNextCursor = body.nextCursor
                        )
                    }
                    return@launch
                }
            } catch (e: Exception) {
                // Fallback to local filtering
            }

            val filteredUsers = mockSearchUsers.filter {
                it.name.contains(query, ignoreCase = true) || it.bio.contains(query, ignoreCase = true)
            }
            val filteredCommunities = CommunitiesRepository.getSearchCommunities(query)

            _uiState.update {
                it.copy(
                    usersResult = filteredUsers,
                    communitiesResult = filteredCommunities,
                    usersNextCursor = null
                )
            }
        }
    }
}
