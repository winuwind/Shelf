package ru.shelf.client.android.ui.viewModels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import ru.shelf.client.android.data.PublicationComment
import ru.shelf.client.android.data.PublicationItem
import ru.shelf.client.android.data.PublicationStatus
import ru.shelf.client.android.network.NetworkClient
import ru.shelf.client.android.network.TokenManager
import ru.shelf.client.android.network.community.CommentResponseDto
import ru.shelf.client.android.network.community.PostResponseDto

sealed interface DetailPublicationState {
    data object Loading : DetailPublicationState
    data object NotFound : DetailPublicationState
    data object LoadError : DetailPublicationState
    data object Deleted : DetailPublicationState
    data class Restricted(val communityId: String) : DetailPublicationState
    data class Available(val publication: PublicationItem) : DetailPublicationState
}

class DetailPublicationViewModel : ViewModel() {
    private val _state = MutableStateFlow<DetailPublicationState>(DetailPublicationState.Loading)
    val state = _state.asStateFlow()

    private var loadJob: Job? = null

    fun load(publicationId: String, currentUserId: String?) {
        loadJob?.cancel()
        _state.value = DetailPublicationState.Loading
        loadJob = viewModelScope.launch {
            try {
                val token = TokenManager.authHeader
                val res = NetworkClient.communityServiceApi.getPostDetail(
                    postId = publicationId,
                    userBearerHeader = token
                )
                if (res.isSuccessful && res.body() != null) {
                    val dto = res.body()!!
                    var loadedComments: List<PublicationComment> = emptyList()

                    if (dto.commentCount > 0) {
                        try {
                            val resComments = NetworkClient.communityServiceApi.getPostComments(
                                postId = publicationId,
                                limit = 20,
                                userBearerHeader = token
                            )
                            if (resComments.isSuccessful && resComments.body() != null) {
                                loadedComments = resComments.body()!!.items.map { mapCommentDtoToPublicationComment(it) }
                            }
                        } catch (e: Exception) {
                            // Ignore
                        }
                    }

                    val item = mapPostDtoToPublicationItem(dto, loadedComments)
                    _state.value = DetailPublicationState.Available(item)
                    return@launch
                } else if (res.code() == 404) {
                    _state.value = DetailPublicationState.NotFound
                    return@launch
                } else if (res.code() == 403) {
                    _state.value = DetailPublicationState.Restricted(communityId = "")
                    return@launch
                }
            } catch (e: Exception) {
                // Ignore
            }

            _state.value = DetailPublicationState.LoadError
        }
    }

    private fun mapCommentDtoToPublicationComment(dto: CommentResponseDto): PublicationComment {
        val timestamp = try {
            java.time.Instant.parse(dto.createdAt).toEpochMilli()
        } catch (e: Exception) {
            System.currentTimeMillis()
        }
        return PublicationComment(
            id = dto.id,
            authorId = dto.authorId,
            text = dto.text,
            createdAt = timestamp
        )
    }

    private fun mapPostDtoToPublicationItem(
        dto: PostResponseDto,
        comments: List<PublicationComment> = emptyList()
    ): PublicationItem {
        return PublicationItem(
            id = dto.id,
            communityId = dto.communityId,
            authorId = dto.authorId,
            date = dto.createdAt,
            text = dto.text ?: "",
            imageUrls = if (dto.imageUrl != null) listOf(dto.imageUrl) else emptyList(),
            catalogObjectIds = if (dto.catalogObject != null) listOf(dto.catalogObject.id.toString()) else emptyList(),
            commentsCount = dto.commentCount,
            comments = comments,
            status = PublicationStatus.PUBLISHED
        )
    }
}
