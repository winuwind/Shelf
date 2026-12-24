package ru.shelf.client.android.ui.viewModels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.shelf.client.android.data.PublicationItem
import ru.shelf.client.android.data.PublicationStatus
import ru.shelf.client.android.data.UserSessionManager
import ru.shelf.client.android.network.NetworkClient
import ru.shelf.client.android.network.TokenManager
import ru.shelf.client.android.network.community.PostResponseDto

enum class FeedMode(val title: String) {
    NEW("Новые"),
    POPULAR("Популярные"),
    RECOMMENDED("Рекомендованные")
}

data class FeedItem(
    val publication: PublicationItem,
    val recommendationLabel: String? = null
)

data class FeedUiState(
    val selectedMode: FeedMode = FeedMode.NEW,
    val items: List<FeedItem> = emptyList(),
    val nextCursor: String? = null,
    val isLoading: Boolean = true,
    val isLoadingMore: Boolean = false,
    val errorMessage: String? = null
)

class FeedViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(FeedUiState())
    val uiState: StateFlow<FeedUiState> = _uiState.asStateFlow()

    private var currentUserId: String? = null
    private var feedJob: Job? = null

    fun loadFeed(userId: String?) {
        currentUserId = userId
        feedJob?.cancel()

        _uiState.update {
            it.copy(
                isLoading = true,
                errorMessage = null,
                items = emptyList(),
                nextCursor = null
            )
        }

        feedJob = viewModelScope.launch {
            try {
                val isAuthorized = UserSessionManager.isAuthorizedState.value
                val token = if (isAuthorized) TokenManager.authHeader else null
                val response = NetworkClient.communityServiceApi.getFeed(
                    limit = 20,
                    cursor = null,
                    userBearerHeader = token
                )

                if (response.isSuccessful && response.body() != null) {
                    val body = response.body()!!
                    val feedItems = body.items.map { dto ->
                        FeedItem(publication = mapPostDtoToPublicationItem(dto))
                    }
                    _uiState.update {
                        it.copy(
                            items = feedItems,
                            nextCursor = body.nextCursor,
                            isLoading = false,
                            errorMessage = null
                        )
                    }
                    return@launch
                } else {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = "Не удалось загрузить ленту"
                        )
                    }
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = "Ошибка подключения к сети"
                    )
                }
            }
        }
    }

    fun loadMoreFeed() {
        val currentState = _uiState.value
        val cursor = currentState.nextCursor ?: return
        if (currentState.isLoadingMore || currentState.isLoading) return

        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingMore = true) }
            try {
                val isAuthorized = UserSessionManager.isAuthorizedState.value
                val token = if (isAuthorized) TokenManager.authHeader else null
                val response = NetworkClient.communityServiceApi.getFeed(
                    limit = 20,
                    cursor = cursor,
                    userBearerHeader = token
                )

                if (response.isSuccessful && response.body() != null) {
                    val body = response.body()!!
                    val newItems = body.items.map { dto ->
                        FeedItem(publication = mapPostDtoToPublicationItem(dto))
                    }
                    _uiState.update {
                        it.copy(
                            items = it.items + newItems,
                            nextCursor = body.nextCursor,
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

    fun selectMode(mode: FeedMode) {
        if (_uiState.value.selectedMode == mode) return
        _uiState.update { it.copy(selectedMode = mode) }
        loadFeed(currentUserId)
    }

    fun retry() {
        val userId = currentUserId
        feedJob?.cancel()
        feedJob = null
        loadFeed(userId)
    }

    private fun mapPostDtoToPublicationItem(dto: PostResponseDto): PublicationItem {
        return PublicationItem(
            id = dto.id,
            communityId = dto.communityId,
            authorId = dto.authorId,
            date = dto.createdAt,
            text = dto.text ?: "",
            imageUrls = if (dto.imageUrl != null) listOf(dto.imageUrl) else emptyList(),
            catalogObjectIds = if (dto.catalogObject != null) listOf(dto.catalogObject.id.toString()) else emptyList(),
            commentsCount = dto.commentCount,
            status = PublicationStatus.PUBLISHED
        )
    }
}
