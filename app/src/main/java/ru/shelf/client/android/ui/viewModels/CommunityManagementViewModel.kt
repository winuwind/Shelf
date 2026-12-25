package ru.shelf.client.android.ui.viewModels

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.shelf.client.android.data.AnonymousOption
import ru.shelf.client.android.data.CommunityAccessType
import ru.shelf.client.android.data.CommunityValidation
import ru.shelf.client.android.data.Friend
import ru.shelf.client.android.data.ProposalOption
import ru.shelf.client.android.data.PublicationItem
import ru.shelf.client.android.data.PublicationRules
import ru.shelf.client.android.data.WhoCanPublishOption
import ru.shelf.client.android.network.NetworkClient
import ru.shelf.client.android.network.TokenManager
import ru.shelf.client.android.network.community.UpdateCommunityRequestDto
import ru.shelf.client.android.ui.components.BannerType

enum class ManagementSection(val title: String) {
    SETTINGS("Настройки"),
    JOIN_REQUESTS("Заявки"),
    PROPOSALS("Предложенные публикации"),
    DELETE("Удаление сообщества")
}

data class CommunityManagementUiState(
    val communityId: String = "",
    val savedTitle: String = "",
    val savedIsPrivate: Boolean = false,
    val savedMembersCount: Int = 0,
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
    val availableCategories: List<String> = emptyList(),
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

class CommunityManagementViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(CommunityManagementUiState())
    val uiState: StateFlow<CommunityManagementUiState> = _uiState.asStateFlow()

    private var currentCommunityId: String = ""
    private var currentUserId: String? = null

    private var baselineTitle: String = ""
    private var baselinePostingPolicy: String = "all_members"
    private var baselineRules: String = ""

    fun loadCommunity(communityId: String, userId: String?) {
        currentCommunityId = communityId
        currentUserId = userId

        viewModelScope.launch {
            try {
                val token = TokenManager.authHeader
                val res = NetworkClient.communityServiceApi.getCommunityDetail(communityId, token)

                if (res.isSuccessful && res.body() != null) {
                    val dto = res.body()!!
                    val postingPolicy = dto.postingPolicy.lowercase()
                    val whoCanPublish = if (postingPolicy == "owner_only") {
                        WhoCanPublishOption.OWNER_ONLY
                    } else {
                        WhoCanPublishOption.ALL_MEMBERS
                    }
                    val isPrivate = dto.visibility.lowercase() == "private"
                    val rulesStr = dto.rules ?: ""

                    baselineTitle = dto.name
                    baselinePostingPolicy = postingPolicy
                    baselineRules = rulesStr

                    _uiState.update { state ->
                        state.copy(
                            communityId = dto.id,
                            savedTitle = dto.name,
                            savedIsPrivate = isPrivate,
                            savedMembersCount = dto.memberCount,
                            savedAvatarUrl = null,
                            titleInput = dto.name,
                            descriptionInput = "",
                            accessType = if (isPrivate) CommunityAccessType.PRIVATE else CommunityAccessType.OPEN,
                            whoCanPublish = whoCanPublish,
                            proposalOption = if (postingPolicy == "all_members") ProposalOption.ENABLED else ProposalOption.DISABLED,
                            anonymousOption = AnonymousOption.DISALLOWED,
                            selectedCategories = emptyList(),
                            availableCategories = emptyList(),
                            rulesInput = rulesStr,
                            avatarUrl = null,
                            bannerUrl = null,
                            joinRequests = emptyList(),
                            proposedPublications = emptyList(),
                            hasChanges = false
                        )
                    }
                }
            } catch (e: Exception) {
                // Ignore
            }
        }
    }

    private fun computeHasChanges(state: CommunityManagementUiState): Boolean {
        val currentPostingPolicy = if (state.whoCanPublish == WhoCanPublishOption.OWNER_ONLY) "owner_only" else "all_members"
        return state.titleInput != baselineTitle ||
               currentPostingPolicy != baselinePostingPolicy ||
               state.rulesInput != baselineRules
    }

    fun selectSection(section: ManagementSection) {
        _uiState.update { it.copy(activeSection = section) }
    }

    fun onTitleChange(title: String) {
        val error = CommunityValidation.validateTitle(
            title = title,
            existingCommunities = emptyList(),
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
        _uiState.update { state ->
            val next = state.copy(accessType = newType)
            next.copy(hasChanges = computeHasChanges(next))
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
            existingCommunities = emptyList(),
            excludeCommunityId = currentCommunityId
        )

        if (titleErr != null) {
            _uiState.update { it.copy(titleError = titleErr) }
            return
        }

        viewModelScope.launch {
            try {
                val token = TokenManager.authHeader
                if (token != null) {
                    val postingPolicy = if (s.whoCanPublish == WhoCanPublishOption.OWNER_ONLY) "owner_only" else "all_members"
                    val req = UpdateCommunityRequestDto(
                        name = s.titleInput,
                        postingPolicy = postingPolicy,
                        rules = s.rulesInput.trim().ifBlank { null }
                    )
                    val res = NetworkClient.communityServiceApi.updateCommunity(currentCommunityId, token, req)
                    if (res.isSuccessful && res.body() != null) {
                        val dto = res.body()!!
                        baselineTitle = dto.name
                        baselinePostingPolicy = dto.postingPolicy.lowercase()
                        baselineRules = dto.rules ?: ""

                        _uiState.update { state ->
                            state.copy(
                                savedTitle = dto.name,
                                savedIsPrivate = dto.visibility.lowercase() == "private",
                                savedMembersCount = dto.memberCount,
                                titleInput = dto.name,
                                rulesInput = dto.rules ?: "",
                                hasChanges = false,
                                bannerNotification = "Изменения успешно сохранены",
                                bannerType = BannerType.Success,
                                bannerKey = state.bannerKey + 1
                            )
                        }
                        return@launch
                    }
                }
            } catch (e: Exception) {
                // Ignore
            }

            _uiState.update { state ->
                state.copy(
                    bannerNotification = "Не удалось сохранить изменения. Попробуйте позже",
                    bannerType = BannerType.Failed,
                    bannerKey = state.bannerKey + 1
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
        _uiState.update {
            it.copy(
                bannerNotification = "Функция пока не поддерживается сервером",
                bannerType = BannerType.Failed,
                bannerKey = it.bannerKey + 1
            )
        }
    }

    fun declineJoinRequest(request: Friend) {
        _uiState.update {
            it.copy(
                bannerNotification = "Функция пока не поддерживается сервером",
                bannerType = BannerType.Failed,
                bannerKey = it.bannerKey + 1
            )
        }
    }

    fun approveProposal(proposalId: String) {
        _uiState.update {
            it.copy(
                bannerNotification = "Функция пока не поддерживается сервером",
                bannerType = BannerType.Failed,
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
        _uiState.update {
            it.copy(
                isRejectProposalDialogVisible = false,
                rejectingProposalId = null,
                rejectionReasonInput = "",
                rejectionReasonError = null,
                bannerNotification = "Функция пока не поддерживается сервером",
                bannerType = BannerType.Failed,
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

        viewModelScope.launch {
            try {
                val token = TokenManager.authHeader
                if (token != null) {
                    val res = NetworkClient.communityServiceApi.deleteCommunity(currentCommunityId, token)
                    if (res.isSuccessful) {
                        _uiState.update {
                            it.copy(
                                isDeleted = true,
                                bannerNotification = "Сообщество удалено",
                                bannerType = BannerType.Success,
                                bannerKey = it.bannerKey + 1
                            )
                        }
                        return@launch
                    }
                }
            } catch (e: Exception) {
                // Ignore
            }

            _uiState.update {
                it.copy(
                    bannerNotification = "Не удалось удалить сообщество. Попробуйте позже",
                    bannerType = BannerType.Failed,
                    bannerKey = it.bannerKey + 1
                )
            }
        }
    }

    fun dismissBanner() {
        _uiState.update { it.copy(bannerNotification = null) }
    }
}
