package ru.shelf.client.android.ui.viewModels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.shelf.client.android.data.CommunitiesRepository
import ru.shelf.client.android.data.CommunityFull
import ru.shelf.client.android.data.Friend
import ru.shelf.client.android.data.PublicationDataSource
import ru.shelf.client.android.data.PublicationItem
import ru.shelf.client.android.data.PublicationsRepository
import ru.shelf.client.android.data.WhoCanPublishOption
import ru.shelf.client.android.data.hasMember
import ru.shelf.client.android.data.isOwnedBy
import ru.shelf.client.android.ui.components.BannerType

data class CommunityDetailData(
    val id: String = "1",
    val title: String = "Мир книгоманов",
    val description: String = "Клуб любителей художественной литературы и редких изданий.",
    val isPrivate: Boolean = false,
    val whoCanPublish: WhoCanPublishOption = WhoCanPublishOption.ALL_MEMBERS,
    val allowProposals: Boolean = true,
    val membersCount: Int = 1240,
    val isOwner: Boolean = false,
    val isMember: Boolean = false,
    val isJoinPending: Boolean = false,
    val rulesText: String = "",
    val bannerUrl: String? = null,
    val avatarUrl: String? = null,
    val catalogCategories: List<String> = emptyList()
)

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
    val errorMessage: String? = null
)

class CommunityDetailViewModel(
    private val publications: PublicationDataSource = PublicationsRepository
) : ViewModel() {
    private val _uiState = MutableStateFlow(CommunityDetailUiState())
    val uiState: StateFlow<CommunityDetailUiState> = _uiState.asStateFlow()

    private var currentCommunityId: String = ""
    private var currentUserId: String? = null

    init {
        viewModelScope.launch {
            combine(
                CommunitiesRepository.communities,
                publications.snapshots
            ) { _, _ -> }.collect {
                syncFromRepository()
            }
        }
    }

    fun loadCommunity(id: String, userId: String?) {
        currentCommunityId = id
        currentUserId = userId
        syncFromRepository()
    }

    private fun syncFromRepository() {
        val found = CommunitiesRepository.getById(currentCommunityId)
        if (found == null) {
            _uiState.update {
                it.copy(
                    isNotFound = true,
                    isLoadingError = false
                )
            }
            return
        }
        applyCommunity(found)
    }

    private fun applyCommunity(c: CommunityFull) {
        val publishedList = publications.getPublishedForCommunity(c.id)
        val sortedPubs = if (_uiState.value.publicationSort == "POPULAR") {
            publishedList.sortedByDescending { it.likesCount }
        } else {
            publishedList
        }
        val myProposalsList = publications.getMyProposalsForCommunity(c.id, currentUserId)
        _uiState.update {
            it.copy(
                community = CommunityDetailData(
                    id = c.id,
                    title = c.title,
                    description = c.description,
                    isPrivate = c.isPrivate,
                    whoCanPublish = c.whoCanPublish,
                    allowProposals = c.allowProposals,
                    membersCount = c.membersCount,
                    isOwner = c.isOwnedBy(currentUserId),
                    isMember = c.hasMember(currentUserId),
                    isJoinPending = c.isJoinPending,
                    rulesText = c.rulesText,
                    bannerUrl = c.bannerUrl,
                    avatarUrl = c.avatarUrl,
                    catalogCategories = c.catalogCategories
                ),
                publications = sortedPubs,
                myProposals = myProposalsList,
                members = c.members,
                isNotFound = false,
                isLoadingError = false,
                errorMessage = null
            )
        }
    }

    fun selectTab(tab: Int) {
        _uiState.update { it.copy(activeTab = tab) }
    }

    fun selectPublicationSubTab(tab: Int) {
        _uiState.update { it.copy(publicationSubTab = tab) }
    }

    fun selectPublicationSort(sort: String) {
        _uiState.update { it.copy(publicationSort = sort) }
        syncFromRepository()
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
        val updated = CommunitiesRepository.joinOrRequest(currentCommunityId)
        val isPrivate = updated?.isPrivate ?: _uiState.value.community.isPrivate
        val title = updated?.title ?: _uiState.value.community.title
        val bannerMsg = if (isPrivate) {
            "Заявка на вступление отправлена"
        } else {
            "Вы подписались на сообщество «$title»"
        }
        _uiState.update {
            it.copy(
                isRulesDialogVisible = false,
                bannerNotification = bannerMsg,
                bannerType = BannerType.Success,
                bannerKey = it.bannerKey + 1
            )
        }
    }

    fun cancelJoinRequest() {
        CommunitiesRepository.cancelJoinRequest(currentCommunityId)
        _uiState.update {
            it.copy(
                bannerNotification = "Заявка на вступление отменена",
                bannerType = BannerType.Success,
                bannerKey = it.bannerKey + 1
            )
        }
    }

    fun openUnsubscribeDialog() {
        _uiState.update { it.copy(isUnsubscribeDialogVisible = true, isSubscribedMenuExpanded = false) }
    }

    fun closeUnsubscribeDialog() {
        _uiState.update { it.copy(isUnsubscribeDialogVisible = false) }
    }

    fun confirmUnsubscribe() {
        val title = _uiState.value.community.title
        CommunitiesRepository.unsubscribe(currentCommunityId)
        _uiState.update {
            it.copy(
                isUnsubscribeDialogVisible = false,
                bannerNotification = "Вы отписались от сообщества «$title»",
                bannerType = BannerType.Success,
                bannerKey = it.bannerKey + 1
            )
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
        syncFromRepository()
    }
}
