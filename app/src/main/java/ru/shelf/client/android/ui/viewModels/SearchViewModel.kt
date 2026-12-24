package ru.shelf.client.android.ui.viewModels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.shelf.client.android.data.Community
import ru.shelf.client.android.data.User
import ru.shelf.client.android.network.NetworkClient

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
    val communitiesNextCursor: String? = null,
    val isLoadingMoreUsers: Boolean = false,
    val isLoadingMoreCommunities: Boolean = false,
    val isLoading: Boolean = false,
    val isError: Boolean = false
) {
    val isSearchStarted: Boolean
        get() = searchQuery.trim().length >= 2

    val isResultsEmpty: Boolean
        get() = isSearchStarted && !isLoading && ((selectedTab == SearchTab.USERS && usersResult.isEmpty()) ||
            (selectedTab == SearchTab.COMMUNITIES && communitiesResult.isEmpty()))
}

class SearchViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(SearchUiState())
    val uiState: StateFlow<SearchUiState> = _uiState.asStateFlow()

    private var searchJob: Job? = null

    fun onSearchQueryChange(query: String) {
        _uiState.update { it.copy(searchQuery = query, isError = false) }
        performSearch()
    }

    fun onTabSelect(tab: SearchTab) {
        if (_uiState.value.selectedTab == tab) return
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
        if (currentState.isLoadingMoreUsers || currentState.selectedTab != SearchTab.USERS) return

        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingMoreUsers = true) }
            try {
                val query = currentState.searchQuery.trim()
                val response = NetworkClient.userServiceApi.searchUsers(query = query, limit = 20, cursor = cursor)
                if (response.isSuccessful && response.body() != null) {
                    val body = response.body()!!
                    val newItems = body.items.map { card ->
                        User(
                            id = card.id,
                            name = card.username,
                            bio = "",
                            avatarUrl = card.avatarUrl
                        )
                    }
                    _uiState.update {
                        it.copy(
                            usersResult = it.usersResult + newItems,
                            usersNextCursor = body.nextCursor,
                            isLoadingMoreUsers = false
                        )
                    }
                    return@launch
                }
            } catch (e: Exception) {
                // Ignore
            }
            _uiState.update { it.copy(isLoadingMoreUsers = false) }
        }
    }

    fun loadMoreCommunities() {
        val currentState = _uiState.value
        val cursor = currentState.communitiesNextCursor ?: return
        if (currentState.isLoadingMoreCommunities || currentState.selectedTab != SearchTab.COMMUNITIES) return

        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingMoreCommunities = true) }
            try {
                val query = currentState.searchQuery.trim()
                val response = NetworkClient.communityServiceApi.getCommunities(query = query, limit = 20, cursor = cursor)
                if (response.isSuccessful && response.body() != null) {
                    val body = response.body()!!
                    val newItems = body.items.map { dto ->
                        Community(
                            id = dto.id,
                            name = dto.name,
                            imageUrl = dto.imageUrl
                        )
                    }
                    _uiState.update {
                        it.copy(
                            communitiesResult = it.communitiesResult + newItems,
                            communitiesNextCursor = body.nextCursor,
                            isLoadingMoreCommunities = false
                        )
                    }
                    return@launch
                }
            } catch (e: Exception) {
                // Ignore
            }
            _uiState.update { it.copy(isLoadingMoreCommunities = false) }
        }
    }

    private fun performSearch() {
        searchJob?.cancel()
        val query = _uiState.value.searchQuery.trim()

        if (query.length < 2) {
            _uiState.update {
                it.copy(
                    usersResult = emptyList(),
                    communitiesResult = emptyList(),
                    usersNextCursor = null,
                    communitiesNextCursor = null,
                    isLoading = false,
                    isError = false
                )
            }
            return
        }

        _uiState.update { it.copy(isLoading = true, isError = false) }

        searchJob = viewModelScope.launch {
            if (_uiState.value.selectedTab == SearchTab.USERS) {
                try {
                    val response = NetworkClient.userServiceApi.searchUsers(query = query, limit = 20)
                    if (response.isSuccessful && response.body() != null) {
                        val body = response.body()!!
                        val remoteUsers = body.items.map { card ->
                            User(
                                id = card.id,
                                name = card.username,
                                bio = "",
                                avatarUrl = card.avatarUrl
                            )
                        }
                        _uiState.update {
                            it.copy(
                                usersResult = remoteUsers,
                                usersNextCursor = body.nextCursor,
                                isLoading = false
                            )
                        }
                        return@launch
                    }
                } catch (e: Exception) {
                    // Error
                }
            } else {
                try {
                    val commResponse = NetworkClient.communityServiceApi.getCommunities(query = query, limit = 20)
                    if (commResponse.isSuccessful && commResponse.body() != null) {
                        val body = commResponse.body()!!
                        val remoteCommunities = body.items.map { dto ->
                            Community(
                                id = dto.id,
                                name = dto.name,
                                imageUrl = dto.imageUrl
                            )
                        }
                        _uiState.update {
                            it.copy(
                                communitiesResult = remoteCommunities,
                                communitiesNextCursor = body.nextCursor,
                                isLoading = false
                            )
                        }
                        return@launch
                    }
                } catch (e: Exception) {
                    // Error
                }
            }

            _uiState.update {
                it.copy(
                    isLoading = false,
                    isError = true
                )
            }
        }
    }
}
