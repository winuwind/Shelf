package ru.shelf.client.android.ui.viewModels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.shelf.client.android.data.CommunityDetailData
import ru.shelf.client.android.data.Friend
import ru.shelf.client.android.data.PublicationItem
import ru.shelf.client.android.data.PublicationStatus
import ru.shelf.client.android.data.WhoCanPublishOption
import ru.shelf.client.android.network.NetworkClient
import ru.shelf.client.android.network.TokenManager
import ru.shelf.client.android.network.community.PostResponseDto
import ru.shelf.client.android.ui.components.BannerType

data class CommunityDetailUiState(
    val community: CommunityDetailData = CommunityDetailData(),
    val activeTab: Int = 0,
    val publicationSubTab: Int = 0,
    val publicationSort: String = "NEW",
    val isSubscribedMenuExpanded: Boolean = false,
    val isRulesDialogVisible: Boolean = false,
    val isUnsubscribeDialogVisible: Boolean = false,
    val bannerNotification: String? = null,
    val bannerType: BannerType = BannerType.Success,
    val bannerKey: Int = 0,
    val publications: List<PublicationItem> = emptyList(),
    val myProposals: List<PublicationItem> = emptyList(),
    val members: List<Friend> = emptyList(),
    val isNotFound: Boolean = false,
    val isLoadingError: Boolean = false,
    val errorMessage: String? = null,
    val postsNextCursor: String? = null,
    val isLoadingMorePosts: Boolean = false,
    val isLastPostsPage: Boolean = false
)

class CommunityDetailViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(CommunityDetailUiState())
    val uiState: StateFlow<CommunityDetailUiState> = _uiState.asStateFlow()

    private var currentCommunityId: String = ""
    private var currentUserId: String? = null

    fun loadCommunity(id: String, userId: String?) {
        currentCommunityId = id
        currentUserId = userId

        _uiState.update { it.copy(isLoadingError = false, errorMessage = null) }

        viewModelScope.launch {
            try {
                val token = TokenManager.authHeader
                val resDetail = NetworkClient.communityServiceApi.getCommunityDetail(id, token)

                if (resDetail.isSuccessful && resDetail.body() != null) {
                    val dto = resDetail.body()!!

                    val postingPolicy = dto.postingPolicy.lowercase()
                    val whoCanPublish = if (postingPolicy == "owner_only") {
                        WhoCanPublishOption.OWNER_ONLY
                    } else {
                        WhoCanPublishOption.ALL_MEMBERS
                    }
                    val allowProposals = postingPolicy != "owner_only"

                    val isOwner = dto.myMembership == "owner" || (userId != null && dto.ownerId == userId)
                    val isMember = dto.myMembership == "member" || dto.myMembership == "owner" || isOwner

                    var membersList: List<Friend> = emptyList()
                    try {
                        val resMembers = NetworkClient.communityServiceApi.getCommunityMembers(id, token)
                        if (resMembers.isSuccessful && resMembers.body() != null) {
                            membersList = resMembers.body()!!.map { memberDto ->
                                Friend(
                                    id = memberDto.userId,
                                    name = if (memberDto.userId == userId) "Вы" else "Участник ${memberDto.userId.take(4)}",
                                    initial = "У",
                                    avatarUrl = null
                                )
                            }
                        }
                    } catch (e: Exception) {
                        // Ignore
                    }

                    val finalMembersCount = if (dto.memberCount > 0) dto.memberCount else membersList.size

                    val detailData = CommunityDetailData(
                        id = dto.id,
                        title = dto.name,
                        description = "",
                        isPrivate = dto.visibility.lowercase() == "private",
                        whoCanPublish = whoCanPublish,
                        allowProposals = allowProposals,
                        membersCount = finalMembersCount,
                        isOwner = isOwner,
                        isMember = isMember,
                        isJoinPending = false,
                        rulesText = dto.rules ?: "",
                        bannerUrl = null,
                        avatarUrl = null,
                        catalogCategories = emptyList()
                    )

                    var publicationsList: List<PublicationItem> = emptyList()
                    var nextCursor: String? = null
                    val resPosts = NetworkClient.communityServiceApi.getCommunityPosts(
                        communityId = id,
                        limit = 20,
                        cursor = null,
                        userBearerHeader = token
                    )
                    if (resPosts.isSuccessful && resPosts.body() != null) {
                        val postsPage = resPosts.body()!!
                        nextCursor = postsPage.nextCursor
                        publicationsList = postsPage.items.map { postDto ->
                            mapPostDtoToPublicationItem(postDto)
                        }
                    }

                    _uiState.update {
                        it.copy(
                            community = detailData,
                            publications = publicationsList,
                            myProposals = emptyList(),
                            isNotFound = false,
                            isLoadingError = false,
                            errorMessage = null,
                            postsNextCursor = nextCursor,
                            isLastPostsPage = nextCursor == null || publicationsList.isEmpty(),
                            isLoadingMorePosts = false
                        )
                    }
                    loadMembers()
                    return@launch
                } else if (resDetail.code() == 404) {
                    _uiState.update {
                        it.copy(
                            isNotFound = true,
                            isLoadingError = false
                        )
                    }
                    return@launch
                }
            } catch (e: Exception) {
                // Ignore
            }

            _uiState.update {
                it.copy(
                    isLoadingError = true,
                    errorMessage = "Не удалось загрузить данные сообщества"
                )
            }
        }
    }

    fun loadNextPostsPage() {
        val state = _uiState.value
        if (state.isLoadingMorePosts || state.isLastPostsPage) return
        val cursor = state.postsNextCursor ?: return
        val communityId = currentCommunityId.ifBlank { return }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingMorePosts = true) }
            try {
                val token = TokenManager.authHeader
                val resPosts = NetworkClient.communityServiceApi.getCommunityPosts(
                    communityId = communityId,
                    limit = 20,
                    cursor = cursor,
                    userBearerHeader = token
                )
                if (resPosts.isSuccessful && resPosts.body() != null) {
                    val postsPage = resPosts.body()!!
                    val newItems = postsPage.items.map { postDto ->
                        mapPostDtoToPublicationItem(postDto)
                    }
                    val nextCursor = postsPage.nextCursor
                    _uiState.update { current ->
                        val existingIds = current.publications.map { it.id }.toSet()
                        val uniqueNew = newItems.filter { it.id !in existingIds }
                        val updatedList = current.publications + uniqueNew
                        current.copy(
                            publications = updatedList,
                            postsNextCursor = nextCursor,
                            isLastPostsPage = nextCursor == null || newItems.isEmpty(),
                            isLoadingMorePosts = false
                        )
                    }
                    return@launch
                }
            } catch (e: Exception) {
                // Ignore
            }
            _uiState.update { it.copy(isLoadingMorePosts = false) }
        }
    }

    private fun mapPostDtoToPublicationItem(postDto: PostResponseDto): PublicationItem {
        return PublicationItem(
            id = postDto.id,
            communityId = postDto.communityId,
            authorId = postDto.authorId,
            date = postDto.createdAt,
            text = postDto.text ?: "",
            imageUrls = if (postDto.imageUrl != null) listOf(postDto.imageUrl) else emptyList(),
            catalogObjectIds = if (postDto.catalogObject != null) listOf(postDto.catalogObject.id.toString()) else emptyList(),
            commentsCount = postDto.commentCount,
            status = PublicationStatus.PUBLISHED
        )
    }

    fun selectTab(tab: Int) {
        _uiState.update { it.copy(activeTab = tab) }
        if (tab == 2) {
            loadMembers()
        }
    }

    fun loadMembers() {
        val communityId = currentCommunityId.ifBlank { return }
        val userId = currentUserId

        viewModelScope.launch {
            try {
                val token = TokenManager.authHeader
                val resMembers = NetworkClient.communityServiceApi.getCommunityMembers(communityId, token)
                if (resMembers.isSuccessful && resMembers.body() != null) {
                    val memberDtos = resMembers.body()!!
                    val membersList = memberDtos.map { memberDto ->
                        var name = "Пользователь"
                        var avatarUrl: String? = null
                        try {
                            val userRes = NetworkClient.userServiceApi.getUserProfile(memberDto.userId, token)
                            if (userRes.isSuccessful && userRes.body() != null) {
                                val userDto = userRes.body()!!
                                name = userDto.username
                                avatarUrl = userDto.avatarUrl
                            }
                        } catch (e: Exception) {
                            // Ignore
                        }
                        Friend(
                            id = memberDto.userId,
                            name = name,
                            initial = name.take(1).uppercase(),
                            avatarUrl = avatarUrl
                        )
                    }

                    _uiState.update { current ->
                        val updatedCount = if (current.community.membersCount > 0) current.community.membersCount else membersList.size
                        current.copy(
                            members = membersList,
                            community = current.community.copy(membersCount = updatedCount)
                        )
                    }
                }
            } catch (e: Exception) {
                // Ignore
            }
        }
    }

    fun selectPublicationSubTab(tab: Int) {
        _uiState.update { it.copy(publicationSubTab = tab) }
    }

    fun selectPublicationSort(sort: String) {
        _uiState.update { it.copy(publicationSort = sort) }
        loadCommunity(currentCommunityId, currentUserId)
    }

    fun toggleSubscribedMenu() {
        _uiState.update { it.copy(isSubscribedMenuExpanded = !it.isSubscribedMenuExpanded) }
    }

    fun openRulesDialog() {
        _uiState.update { it.copy(isRulesDialogVisible = true) }
    }

    fun closeRulesDialog() {
        _uiState.update { it.copy(isRulesDialogVisible = false) }
    }

    fun confirmJoin() {
        viewModelScope.launch {
            try {
                val token = TokenManager.authHeader
                if (token != null) {
                    val res = NetworkClient.communityServiceApi.joinCommunity(currentCommunityId, token)
                    if (res.isSuccessful) {
                        val title = _uiState.value.community.title
                        val bannerMsg = "Вы подписались на сообщество «$title»"
                        _uiState.update {
                            it.copy(
                                isRulesDialogVisible = false,
                                bannerNotification = bannerMsg,
                                bannerType = BannerType.Success,
                                bannerKey = it.bannerKey + 1
                            )
                        }
                        loadCommunity(currentCommunityId, currentUserId)
                        return@launch
                    }
                }
            } catch (e: Exception) {
                // Ignore
            }

            _uiState.update {
                it.copy(
                    bannerNotification = "Не удалось подписаться на сообщество",
                    bannerType = BannerType.Failed,
                    bannerKey = it.bannerKey + 1
                )
            }
        }
    }

    fun cancelJoinRequest() {
        viewModelScope.launch {
            try {
                val token = TokenManager.authHeader
                if (token != null) {
                    val res = NetworkClient.communityServiceApi.leaveCommunity(currentCommunityId, token)
                    if (res.isSuccessful) {
                        _uiState.update {
                            it.copy(
                                bannerNotification = "Заявка на вступление отменена",
                                bannerType = BannerType.Success,
                                bannerKey = it.bannerKey + 1
                            )
                        }
                        loadCommunity(currentCommunityId, currentUserId)
                        return@launch
                    }
                }
            } catch (e: Exception) {
                // Ignore
            }

            _uiState.update {
                it.copy(
                    bannerNotification = "Не удалось отменить заявку",
                    bannerType = BannerType.Failed,
                    bannerKey = it.bannerKey + 1
                )
            }
        }
    }

    fun openUnsubscribeDialog() {
        _uiState.update { it.copy(isUnsubscribeDialogVisible = true, isSubscribedMenuExpanded = false) }
    }

    fun closeUnsubscribeDialog() {
        _uiState.update { it.copy(isUnsubscribeDialogVisible = false) }
    }

    fun confirmUnsubscribe() {
        viewModelScope.launch {
            try {
                val token = TokenManager.authHeader
                if (token != null) {
                    val res = NetworkClient.communityServiceApi.leaveCommunity(currentCommunityId, token)
                    if (res.isSuccessful) {
                        val title = _uiState.value.community.title
                        _uiState.update {
                            it.copy(
                                isUnsubscribeDialogVisible = false,
                                bannerNotification = "Вы отписались от сообщества «$title»",
                                bannerType = BannerType.Success,
                                bannerKey = it.bannerKey + 1
                            )
                        }
                        loadCommunity(currentCommunityId, currentUserId)
                        return@launch
                    }
                }
            } catch (e: Exception) {
                // Ignore
            }

            _uiState.update {
                it.copy(
                    isUnsubscribeDialogVisible = false,
                    bannerNotification = "Не удалось отписаться от сообщества",
                    bannerType = BannerType.Failed,
                    bannerKey = it.bannerKey + 1
                )
            }
        }
    }

    fun showBanner(message: String, isError: Boolean = false) {
        _uiState.update {
            it.copy(
                bannerNotification = message,
                bannerType = if (isError) BannerType.Failed else BannerType.Success,
                bannerKey = it.bannerKey + 1
            )
        }
    }

    fun dismissBanner() {
        _uiState.update { it.copy(bannerNotification = null) }
    }

    fun triggerLoadingError() {
        _uiState.update {
            it.copy(
                isLoadingError = true,
                errorMessage = "Не удалось загрузить данные сообщества",
                bannerNotification = "Не удалось загрузить данные сообщества",
                bannerType = BannerType.Failed,
                bannerKey = it.bannerKey + 1
            )
        }
    }

    fun retryLoading() {
        _uiState.update { it.copy(isLoadingError = false, errorMessage = null) }
        loadCommunity(currentCommunityId, currentUserId)
    }
}
