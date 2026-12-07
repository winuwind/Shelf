package ru.shelf.client.android.ui.viewModels

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.shelf.client.android.data.AnonymousOption
import ru.shelf.client.android.data.CommunitiesRepository
import ru.shelf.client.android.data.CommunityAccessType
import ru.shelf.client.android.data.CommunityFull
import ru.shelf.client.android.data.CommunityValidation
import ru.shelf.client.android.data.Friend
import ru.shelf.client.android.data.ProposalOption
import ru.shelf.client.android.data.PublicationItem
import ru.shelf.client.android.data.PublicationDataSource
import ru.shelf.client.android.data.PublicationRules
import ru.shelf.client.android.data.ProposalDecision
import ru.shelf.client.android.data.PublicationsRepository
import ru.shelf.client.android.data.isOwnedBy
import ru.shelf.client.android.data.WhoCanPublishOption
import ru.shelf.client.android.data.mockCategory
import ru.shelf.client.android.ui.components.BannerType

enum class ManagementSection(val title: String) {
    SETTINGS("Настройки"),
    JOIN_REQUESTS("Заявки"),
    PROPOSALS("Предложенные публикации"),
    DELETE("Удаление сообщества")
}

data class CommunityManagementUiState(
    val communityId: String = "owner_1",
    val savedTitle: String = "Моё личное сообщество",
    val savedIsPrivate: Boolean = false,
    val savedMembersCount: Int = 1,
    val savedAvatarUrl: String? = null,
    val activeSection: ManagementSection = ManagementSection.SETTINGS,

    // Editable settings fields
    val titleInput: String = "",
    val descriptionInput: String = "",
    val accessType: CommunityAccessType = CommunityAccessType.OPEN,
    val whoCanPublish: WhoCanPublishOption = WhoCanPublishOption.ALL_MEMBERS,
    val proposalOption: ProposalOption = ProposalOption.ENABLED,
    val anonymousOption: AnonymousOption = AnonymousOption.DISALLOWED,
    val selectedCategories: List<String> = emptyList(),
    val availableCategories: List<String> = mockCategory.map { it.name },
    val rulesInput: String = "",
    val avatarUrl: String? = null,
    val bannerUrl: String? = null,

    // Field errors
    val titleError: String? = null,
    val descriptionError: String? = null,
    val categoriesError: String? = null,
    val rulesError: String? = null,
    val avatarError: String? = null,
    val bannerError: String? = null,

    // Lists
    val joinRequests: List<Friend> = emptyList(),
    val proposedPublications: List<PublicationItem> = emptyList(),

    // Dialogs
    val pendingAccessTypeChange: CommunityAccessType? = null,
    val isUnsavedDialogVisible: Boolean = false,
    val isRejectProposalDialogVisible: Boolean = false,
    val rejectingProposalId: String? = null,
    val rejectionReasonInput: String = "",
    val rejectionReasonError: String? = null,

    // Delete tab
    val deleteConfirmInput: String = "",
    val deleteConfirmError: String? = null,

    // Banner & Navigation
    val bannerNotification: String? = null,
    val bannerType: BannerType = BannerType.Success,
    val bannerKey: Int = 0,
    val isDeleted: Boolean = false,
    val hasChanges: Boolean = false
) {
    val visibleSections: List<ManagementSection>
        get() = if (savedIsPrivate) {
            listOf(
                ManagementSection.SETTINGS,
                ManagementSection.JOIN_REQUESTS,
                ManagementSection.PROPOSALS,
                ManagementSection.DELETE
            )
        } else {
            listOf(
                ManagementSection.SETTINGS,
                ManagementSection.PROPOSALS,
                ManagementSection.DELETE
            )
        }
}

class CommunityManagementViewModel(
    private val publications: PublicationDataSource = PublicationsRepository
) : ViewModel() {
    private val _uiState = MutableStateFlow(CommunityManagementUiState())
    val uiState: StateFlow<CommunityManagementUiState> = _uiState.asStateFlow()

    private var currentCommunityId: String = ""
    private var currentUserId: String? = null
    private var loadedBaseline: CommunityFull? = null

    init {
        viewModelScope.launch {
            combine(
                CommunitiesRepository.communities,
                publications.snapshots
            ) { _, _ -> }.collect {
                syncListsFromRepository()
            }
        }
    }

    fun loadCommunity(communityId: String, userId: String?) {
        currentCommunityId = communityId
        currentUserId = userId
        val found = CommunitiesRepository.getById(communityId) ?: return
        loadedBaseline = found
        _uiState.update {
            it.copy(
                communityId = found.id,
                savedTitle = found.title,
                savedIsPrivate = found.isPrivate,
                savedMembersCount = found.membersCount,
                savedAvatarUrl = found.avatarUrl,
                titleInput = found.title,
                descriptionInput = found.description,
                accessType = if (found.isPrivate) CommunityAccessType.PRIVATE else CommunityAccessType.OPEN,
                whoCanPublish = found.whoCanPublish,
                proposalOption = if (found.allowProposals) ProposalOption.ENABLED else ProposalOption.DISABLED,
                anonymousOption = if (found.allowAnonymous) AnonymousOption.ALLOWED else AnonymousOption.DISALLOWED,
                selectedCategories = found.catalogCategories,
                rulesInput = found.rulesText,
                avatarUrl = found.avatarUrl,
                bannerUrl = found.bannerUrl,
                joinRequests = found.joinRequests,
                proposedPublications = pendingProposals(found),
                activeSection = if (!found.isPrivate && it.activeSection == ManagementSection.JOIN_REQUESTS) {
                    ManagementSection.SETTINGS
                } else it.activeSection,
                hasChanges = false
            )
        }
    }

    private fun syncListsFromRepository() {
        val found = CommunitiesRepository.getById(currentCommunityId) ?: return
        loadedBaseline = found
        _uiState.update { state ->
            val nextSection = if (!found.isPrivate && state.activeSection == ManagementSection.JOIN_REQUESTS) {
                ManagementSection.SETTINGS
            } else state.activeSection
            state.copy(
                savedTitle = found.title,
                savedIsPrivate = found.isPrivate,
                savedMembersCount = found.membersCount,
                savedAvatarUrl = found.avatarUrl,
                joinRequests = found.joinRequests,
                proposedPublications = pendingProposals(found),
                activeSection = nextSection
            )
        }
    }

    private fun pendingProposals(community: CommunityFull) =
        if (community.isOwnedBy(currentUserId)) publications.getPendingProposalsForCommunity(community.id)
        else emptyList()

    private fun computeHasChanges(state: CommunityManagementUiState): Boolean {
        val base = loadedBaseline ?: return false
        return state.titleInput != base.title ||
            state.descriptionInput != base.description ||
            (state.accessType == CommunityAccessType.PRIVATE) != base.isPrivate ||
            state.whoCanPublish != base.whoCanPublish ||
            (state.proposalOption == ProposalOption.ENABLED) != base.allowProposals ||
            (state.anonymousOption == AnonymousOption.ALLOWED) != base.allowAnonymous ||
            state.selectedCategories != base.catalogCategories ||
            state.rulesInput != base.rulesText ||
            state.avatarUrl != base.avatarUrl ||
            state.bannerUrl != base.bannerUrl
    }

    fun selectSection(section: ManagementSection) {
        _uiState.update { it.copy(activeSection = section) }
    }

    fun onTitleChange(title: String) {
        val error = CommunityValidation.validateTitle(
            title = title,
            existingCommunities = CommunitiesRepository.communities.value,
            excludeCommunityId = currentCommunityId
        )
        _uiState.update { state ->
            val next = state.copy(titleInput = title, titleError = error)
            next.copy(hasChanges = computeHasChanges(next))
        }
    }

    fun onDescriptionChange(desc: String) {
        val error = CommunityValidation.validateDescription(desc)
        _uiState.update { state ->
            val next = state.copy(descriptionInput = desc, descriptionError = error)
            next.copy(hasChanges = computeHasChanges(next))
        }
    }

    fun onAccessTypeClick(newType: CommunityAccessType) {
        val current = _uiState.value.accessType
        if (newType == current) return
        val baseIsPrivate = loadedBaseline?.isPrivate ?: _uiState.value.savedIsPrivate
        val isChangingPersistedPrivacy = (newType == CommunityAccessType.PRIVATE) != baseIsPrivate
        if (isChangingPersistedPrivacy) {
            _uiState.update { it.copy(pendingAccessTypeChange = newType) }
        } else {
            _uiState.update { state ->
                val next = state.copy(accessType = newType)
                next.copy(hasChanges = computeHasChanges(next))
            }
        }
    }

    fun confirmAccessTypeChange() {
        val pending = _uiState.value.pendingAccessTypeChange ?: return
        _uiState.update { state ->
            val next = state.copy(accessType = pending, pendingAccessTypeChange = null)
            next.copy(hasChanges = computeHasChanges(next))
        }
    }

    fun dismissAccessTypeDialog() {
        _uiState.update { it.copy(pendingAccessTypeChange = null) }
    }

    fun onWhoCanPublishSelect(option: WhoCanPublishOption) {
        _uiState.update { state ->
            val next = state.copy(whoCanPublish = option)
            next.copy(hasChanges = computeHasChanges(next))
        }
    }

    fun onProposalOptionSelect(option: ProposalOption) {
        _uiState.update { state ->
            val next = state.copy(proposalOption = option)
            next.copy(hasChanges = computeHasChanges(next))
        }
    }

    fun onAnonymousOptionSelect(option: AnonymousOption) {
        _uiState.update { state ->
            val next = state.copy(anonymousOption = option)
            next.copy(hasChanges = computeHasChanges(next))
        }
    }

    fun toggleCategory(category: String) {
        _uiState.update { state ->
            val updated = if (category in state.selectedCategories) {
                state.selectedCategories - category
            } else {
                state.selectedCategories + category
            }
            val next = state.copy(selectedCategories = updated, categoriesError = null)
            next.copy(hasChanges = computeHasChanges(next))
        }
    }

    fun toggleAllCategories() {
        _uiState.update { state ->
            val allSelected = state.selectedCategories.size == state.availableCategories.size &&
                state.availableCategories.isNotEmpty()
            val updated = if (allSelected) emptyList() else state.availableCategories
            val next = state.copy(selectedCategories = updated, categoriesError = null)
            next.copy(hasChanges = computeHasChanges(next))
        }
    }

    fun onRulesChange(rules: String) {
        val error = CommunityValidation.validateRules(rules)
        _uiState.update { state ->
            val next = state.copy(rulesInput = rules, rulesError = error)
            next.copy(hasChanges = computeHasChanges(next))
        }
    }

    fun onAvatarPicked(context: Context, uri: Uri?) {
        if (uri == null) return
        val error = CommunityValidation.validatePickedImage(context, uri)
        if (error != null) {
            _uiState.update { it.copy(avatarError = error) }
        } else {
            _uiState.update { state ->
                val next = state.copy(avatarUrl = uri.toString(), avatarError = null)
                next.copy(hasChanges = computeHasChanges(next))
            }
        }
    }

    fun removeAvatar() {
        _uiState.update { state ->
            val next = state.copy(avatarUrl = null, avatarError = null)
            next.copy(hasChanges = computeHasChanges(next))
        }
    }

    fun onBannerPicked(context: Context, uri: Uri?) {
        if (uri == null) return
        val error = CommunityValidation.validatePickedImage(context, uri)
        if (error != null) {
            _uiState.update { it.copy(bannerError = error) }
        } else {
            _uiState.update { state ->
                val next = state.copy(bannerUrl = uri.toString(), bannerError = null)
                next.copy(hasChanges = computeHasChanges(next))
            }
        }
    }

    fun removeBanner() {
        _uiState.update { state ->
            val next = state.copy(bannerUrl = null, bannerError = null)
            next.copy(hasChanges = computeHasChanges(next))
        }
    }

    fun saveSettings() {
        val s = _uiState.value
        val titleErr = CommunityValidation.validateTitle(
            s.titleInput,
            CommunitiesRepository.communities.value,
            excludeCommunityId = currentCommunityId
        )
        val descErr = CommunityValidation.validateDescription(s.descriptionInput)
        val rulesErr = CommunityValidation.validateRules(s.rulesInput)
        val catErr = if (s.selectedCategories.isEmpty()) "Выберите значение из списка" else null

        if (listOf(titleErr, descErr, rulesErr, catErr, s.avatarError, s.bannerError).any { it != null }) {
            _uiState.update {
                it.copy(
                    titleError = titleErr,
                    descriptionError = descErr,
                    rulesError = rulesErr,
                    categoriesError = catErr
                )
            }
            return
        }

        val wasPrivate = s.savedIsPrivate
        val nowPrivate = s.accessType == CommunityAccessType.PRIVATE
        val result = CommunitiesRepository.updateSettings(
            communityId = currentCommunityId,
            title = s.titleInput,
            description = s.descriptionInput,
            isPrivate = nowPrivate,
            whoCanPublish = s.whoCanPublish,
            allowProposals = s.proposalOption == ProposalOption.ENABLED,
            allowAnonymous = s.anonymousOption == AnonymousOption.ALLOWED,
            catalogCategories = s.selectedCategories,
            rulesText = s.rulesInput,
            avatarUrl = s.avatarUrl,
            bannerUrl = s.bannerUrl
        )

        result.onSuccess { (updated, autoApprovedCount) ->
            loadedBaseline = updated
            val message = when {
                wasPrivate && !nowPrivate && autoApprovedCount > 0 ->
                    "Сообщество стало открытым. Ожидавшие заявки приняты автоматически"
                wasPrivate && !nowPrivate ->
                    "Сообщество стало открытым"
                !wasPrivate && nowPrivate ->
                    "Сообщество стало приватным"
                else -> "Изменения успешно сохранены"
            }
            _uiState.update {
                it.copy(
                    savedTitle = updated.title,
                    savedIsPrivate = updated.isPrivate,
                    savedMembersCount = updated.membersCount,
                    savedAvatarUrl = updated.avatarUrl,
                    joinRequests = updated.joinRequests,
                    activeSection = if (!updated.isPrivate && it.activeSection == ManagementSection.JOIN_REQUESTS) {
                        ManagementSection.SETTINGS
                    } else it.activeSection,
                    hasChanges = false,
                    bannerNotification = message,
                    bannerType = BannerType.Success,
                    bannerKey = it.bannerKey + 1
                )
            }
        }.onFailure { err ->
            _uiState.update {
                it.copy(
                    bannerNotification = err.message ?: "Не удалось сохранить изменения. Попробуйте позже",
                    bannerType = BannerType.Failed,
                    bannerKey = it.bannerKey + 1
                )
            }
        }
    }

    fun requestBack(onConfirmExit: () -> Unit) {
        if (_uiState.value.hasChanges) {
            _uiState.update { it.copy(isUnsavedDialogVisible = true) }
        } else {
            onConfirmExit()
        }
    }

    fun dismissUnsavedDialog() {
        _uiState.update { it.copy(isUnsavedDialogVisible = false) }
    }

    fun acceptJoinRequest(request: Friend) {
        CommunitiesRepository.acceptJoinRequest(currentCommunityId, request.id)
        _uiState.update {
            it.copy(
                bannerNotification = "Заявка пользователя ${request.name} принята",
                bannerType = BannerType.Success,
                bannerKey = it.bannerKey + 1
            )
        }
    }

    fun declineJoinRequest(request: Friend) {
        CommunitiesRepository.declineJoinRequest(currentCommunityId, request.id)
        _uiState.update {
            it.copy(
                bannerNotification = "Заявка пользователя ${request.name} отклонена",
                bannerType = BannerType.Success,
                bannerKey = it.bannerKey + 1
            )
        }
    }

    fun approveProposal(proposalId: String) {
        val result = publications.moderateProposal(currentCommunityId, proposalId, currentUserId, ProposalDecision.Approve)
        _uiState.update {
            it.copy(
                bannerNotification = result.exceptionOrNull()?.message ?: "Публикация одобрена и опубликована",
                bannerType = if (result.isSuccess) BannerType.Success else BannerType.Failed,
                bannerKey = it.bannerKey + 1
            )
        }
    }

    fun openRejectProposalDialog(proposalId: String) {
        _uiState.update {
            it.copy(
                isRejectProposalDialogVisible = true,
                rejectingProposalId = proposalId,
                rejectionReasonInput = "",
                rejectionReasonError = null
            )
        }
    }

    fun closeRejectProposalDialog() {
        _uiState.update {
            it.copy(
                isRejectProposalDialogVisible = false,
                rejectingProposalId = null,
                rejectionReasonInput = "",
                rejectionReasonError = null
            )
        }
    }

    fun onRejectionReasonChange(reason: String) {
        val error = if (reason.length > PublicationRules.MAX_REJECTION_REASON_LENGTH) {
            "Причина отклонения не должна превышать ${PublicationRules.MAX_REJECTION_REASON_LENGTH} символов"
        } else null
        _uiState.update {
            it.copy(
                rejectionReasonInput = reason,
                rejectionReasonError = error
            )
        }
    }

    fun confirmRejectProposal() {
        val state = _uiState.value
        if (state.rejectionReasonInput.length > PublicationRules.MAX_REJECTION_REASON_LENGTH) {
            _uiState.update {
                it.copy(rejectionReasonError = "Причина отклонения не должна превышать ${PublicationRules.MAX_REJECTION_REASON_LENGTH} символов")
            }
            return
        }
        val targetId = state.rejectingProposalId ?: return
        val result = publications.moderateProposal(
            communityId = currentCommunityId,
            publicationId = targetId,
            moderatorId = currentUserId,
            decision = ProposalDecision.Reject(state.rejectionReasonInput)
        )
        _uiState.update {
            it.copy(
                isRejectProposalDialogVisible = false,
                rejectingProposalId = null,
                rejectionReasonInput = "",
                rejectionReasonError = null,
                bannerNotification = result.exceptionOrNull()?.message ?: "Публикация отклонена",
                bannerType = if (result.isSuccess) BannerType.Success else BannerType.Failed,
                bannerKey = it.bannerKey + 1
            )
        }
    }

    fun onDeleteConfirmInputChange(value: String) {
        _uiState.update { it.copy(deleteConfirmInput = value, deleteConfirmError = null) }
    }

    fun confirmDeleteCommunity() {
        val state = _uiState.value
        if (state.deleteConfirmInput.trim() != state.savedTitle.trim()) {
            _uiState.update {
                it.copy(deleteConfirmError = "Введите точное название сообщества")
            }
            return
        }
        CommunitiesRepository.deleteCommunity(currentCommunityId)
        _uiState.update {
            it.copy(
                isDeleted = true,
                bannerNotification = "Сообщество удалено",
                bannerType = BannerType.Success,
                bannerKey = it.bannerKey + 1
            )
        }
    }

    fun dismissBanner() {
        _uiState.update { it.copy(bannerNotification = null) }
    }
}
