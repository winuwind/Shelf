package ru.shelf.client.android.ui.viewModels

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import ru.shelf.client.android.data.AnonymousOption
import ru.shelf.client.android.data.CommunitiesRepository
import ru.shelf.client.android.data.CommunityAccessType
import ru.shelf.client.android.data.CommunityValidation
import ru.shelf.client.android.data.ProposalOption
import ru.shelf.client.android.data.WhoCanPublishOption
import ru.shelf.client.android.data.mockCategory
import ru.shelf.client.android.ui.components.BannerType

data class CreateCommunityUiState(
    val title: String = "",
    val description: String = "",
    val accessType: CommunityAccessType? = CommunityAccessType.OPEN,
    val whoCanPublish: WhoCanPublishOption? = WhoCanPublishOption.ALL_MEMBERS,
    val proposalOption: ProposalOption? = ProposalOption.ENABLED,
    val anonymousOption: AnonymousOption? = AnonymousOption.DISALLOWED,
    val selectedCategories: List<String> = emptyList(),
    val availableCategories: List<String> = mockCategory.map { it.name },
    val rulesText: String = "",
    val avatarUri: String? = null,
    val bannerUri: String? = null,
    val titleError: String? = null,
    val descriptionError: String? = null,
    val accessTypeError: String? = null,
    val whoCanPublishError: String? = null,
    val proposalOptionError: String? = null,
    val anonymousOptionError: String? = null,
    val categoriesError: String? = null,
    val rulesError: String? = null,
    val avatarError: String? = null,
    val bannerError: String? = null,
    val limitError: String? = null,
    val isUnsavedDialogVisible: Boolean = false,
    val bannerNotification: String? = null,
    val bannerType: BannerType = BannerType.Failed,
    val bannerKey: Int = 0,
    val createdCommunityId: String? = null
) {
    val hasChanges: Boolean
        get() = title.isNotBlank() ||
            description.isNotBlank() ||
            selectedCategories.isNotEmpty() ||
            rulesText.isNotBlank() ||
            avatarUri != null ||
            bannerUri != null ||
            accessType != CommunityAccessType.OPEN ||
            whoCanPublish != WhoCanPublishOption.ALL_MEMBERS ||
            proposalOption != ProposalOption.ENABLED ||
            anonymousOption != AnonymousOption.DISALLOWED
}

class CreateCommunityViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(CreateCommunityUiState())
    val uiState: StateFlow<CreateCommunityUiState> = _uiState.asStateFlow()

    fun onTitleChange(value: String) {
        val err = if (value.isEmpty()) null else CommunityValidation.validateTitle(
            value,
            CommunitiesRepository.communities.value
        )
        _uiState.update { it.copy(title = value, titleError = err, limitError = null) }
    }

    fun onDescriptionChange(value: String) {
        val err = CommunityValidation.validateDescription(value)
        _uiState.update { it.copy(description = value, descriptionError = err) }
    }

    fun onAccessTypeSelect(option: CommunityAccessType) {
        _uiState.update { it.copy(accessType = option, accessTypeError = null) }
    }

    fun onWhoCanPublishSelect(option: WhoCanPublishOption) {
        _uiState.update { it.copy(whoCanPublish = option, whoCanPublishError = null) }
    }

    fun onProposalOptionSelect(option: ProposalOption) {
        _uiState.update { it.copy(proposalOption = option, proposalOptionError = null) }
    }

    fun onAnonymousOptionSelect(option: AnonymousOption) {
        _uiState.update { it.copy(anonymousOption = option, anonymousOptionError = null) }
    }

    fun toggleCategory(categoryName: String) {
        _uiState.update { state ->
            val updated = if (categoryName in state.selectedCategories) {
                state.selectedCategories - categoryName
            } else {
                state.selectedCategories + categoryName
            }
            state.copy(selectedCategories = updated, categoriesError = null)
        }
    }

    fun toggleAllCategories() {
        _uiState.update { state ->
            val allSelected = state.selectedCategories.size == state.availableCategories.size &&
                state.availableCategories.isNotEmpty()
            state.copy(
                selectedCategories = if (allSelected) emptyList() else state.availableCategories,
                categoriesError = null
            )
        }
    }

    fun onRulesChange(value: String) {
        val err = CommunityValidation.validateRules(value)
        _uiState.update { it.copy(rulesText = value, rulesError = err) }
    }

    fun onAvatarPicked(context: Context, uri: Uri?) {
        if (uri == null) return
        val error = CommunityValidation.validatePickedImage(context, uri)
        if (error != null) {
            _uiState.update { it.copy(avatarError = error) }
        } else {
            _uiState.update { it.copy(avatarUri = uri.toString(), avatarError = null) }
        }
    }

    fun removeAvatar() {
        _uiState.update { it.copy(avatarUri = null, avatarError = null) }
    }

    fun onBannerPicked(context: Context, uri: Uri?) {
        if (uri == null) return
        val error = CommunityValidation.validatePickedImage(context, uri)
        if (error != null) {
            _uiState.update { it.copy(bannerError = error) }
        } else {
            _uiState.update { it.copy(bannerUri = uri.toString(), bannerError = null) }
        }
    }

    fun removeBanner() {
        _uiState.update { it.copy(bannerUri = null, bannerError = null) }
    }

    fun requestExit(onConfirmExit: () -> Unit) {
        if (_uiState.value.hasChanges) {
            _uiState.update { it.copy(isUnsavedDialogVisible = true) }
        } else {
            onConfirmExit()
        }
    }

    fun dismissUnsavedDialog() {
        _uiState.update { it.copy(isUnsavedDialogVisible = false) }
    }

    fun submitCreate() {
        val s = _uiState.value
        val titleError = CommunityValidation.validateTitle(s.title, CommunitiesRepository.communities.value)
        val descError = CommunityValidation.validateDescription(s.description)
        val rulesError = CommunityValidation.validateRules(s.rulesText)
        val accessError = if (s.accessType == null) "Выберите значение из списка" else null
        val publishError = if (s.whoCanPublish == null) "Выберите значение из списка" else null
        val proposalError = if (s.proposalOption == null) "Выберите значение из списка" else null
        val anonError = if (s.anonymousOption == null) "Выберите значение из списка" else null
        val categoriesError = if (s.selectedCategories.isEmpty()) "Выберите значение из списка" else null
        val limitError = if (CommunitiesRepository.countOwnedByCurrentUser() >= CommunityValidation.MAX_OWNED_COMMUNITIES) {
            "Нельзя создать больше 10 сообществ"
        } else null

        val hasValidationErrors = listOf(
            titleError,
            descError,
            rulesError,
            accessError,
            publishError,
            proposalError,
            anonError,
            categoriesError,
            s.avatarError,
            s.bannerError
        ).any { it != null }

        if (hasValidationErrors || limitError != null) {
            _uiState.update {
                it.copy(
                    titleError = titleError,
                    descriptionError = descError,
                    rulesError = rulesError,
                    accessTypeError = accessError,
                    whoCanPublishError = publishError,
                    proposalOptionError = proposalError,
                    anonymousOptionError = anonError,
                    categoriesError = categoriesError,
                    limitError = limitError,
                    bannerNotification = limitError,
                    bannerType = BannerType.Failed,
                    bannerKey = it.bannerKey + 1
                )
            }
            return
        }

        val result = CommunitiesRepository.createCommunity(
            title = s.title,
            description = s.description,
            isPrivate = s.accessType == CommunityAccessType.PRIVATE,
            whoCanPublish = s.whoCanPublish ?: WhoCanPublishOption.ALL_MEMBERS,
            allowProposals = s.proposalOption == ProposalOption.ENABLED,
            allowAnonymous = s.anonymousOption == AnonymousOption.ALLOWED,
            catalogCategories = s.selectedCategories,
            rulesText = s.rulesText,
            avatarUrl = s.avatarUri,
            bannerUrl = s.bannerUri
        )

        result.onSuccess { created ->
            _uiState.update { it.copy(createdCommunityId = created.id) }
        }.onFailure { err ->
            val msg = err.message ?: "Не удалось создать сообщество. Попробуйте позже"
            _uiState.update {
                it.copy(
                    limitError = if (msg == "Нельзя создать больше 10 сообществ") msg else null,
                    bannerNotification = msg,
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
