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
import ru.shelf.client.android.data.ProposalOption
import ru.shelf.client.android.data.WhoCanPublishOption
import ru.shelf.client.android.network.NetworkClient
import ru.shelf.client.android.network.TokenManager
import ru.shelf.client.android.network.community.CreateCommunityRequestDto
import ru.shelf.client.android.ui.components.BannerType

data class CreateCommunityUiState(
    val title: String = "",
    val description: String = "",
    val accessType: CommunityAccessType? = CommunityAccessType.OPEN,
    val whoCanPublish: WhoCanPublishOption? = WhoCanPublishOption.ALL_MEMBERS,
    val proposalOption: ProposalOption? = ProposalOption.ENABLED,
    val anonymousOption: AnonymousOption? = AnonymousOption.DISALLOWED,
    val selectedCategories: List<String> = emptyList(),
    val availableCategories: List<String> = emptyList(),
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
    val isLoading: Boolean = false,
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
        val err = if (value.isEmpty()) null else CommunityValidation.validateTitle(value, emptyList())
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
        if (s.isLoading) return

        val titleError = CommunityValidation.validateTitle(s.title, emptyList())
        val descError = CommunityValidation.validateDescription(s.description)
        val rulesError = CommunityValidation.validateRules(s.rulesText)
        val accessError = if (s.accessType == null) "Выберите значение из списка" else null
        val publishError = if (s.whoCanPublish == null) "Выберите значение из списка" else null
        val proposalError = if (s.proposalOption == null) "Выберите значение из списка" else null
        val anonError = if (s.anonymousOption == null) "Выберите значение из списка" else null

        val hasValidationErrors = listOf(
            titleError,
            descError,
            rulesError,
            accessError,
            publishError,
            proposalError,
            anonError,
            s.avatarError,
            s.bannerError
        ).any { it != null }

        if (hasValidationErrors) {
            _uiState.update {
                it.copy(
                    titleError = titleError,
                    descriptionError = descError,
                    rulesError = rulesError,
                    accessTypeError = accessError,
                    whoCanPublishError = publishError,
                    proposalOptionError = proposalError,
                    anonymousOptionError = anonError,
                    bannerNotification = "Пожалуйста, исправьте ошибки во всех полях",
                    bannerType = BannerType.Failed,
                    bannerKey = it.bannerKey + 1
                )
            }
            return
        }

        _uiState.update { it.copy(isLoading = true) }

        viewModelScope.launch {
            try {
                val token = TokenManager.authHeader
                if (token != null) {
                    val postingPolicy = if (s.whoCanPublish == WhoCanPublishOption.OWNER_ONLY) "owner_only" else "all_members"
                    val req = CreateCommunityRequestDto(
                        name = s.title.trim(),
                        postingPolicy = postingPolicy,
                        rules = s.rulesText.trim().ifBlank { null }
                    )
                    val response = NetworkClient.communityServiceApi.createCommunity(token, req)

                    if (response.isSuccessful && response.body() != null) {
                        val createdDto = response.body()!!
                        _uiState.update {
                            it.copy(
                                createdCommunityId = createdDto.id,
                                isLoading = false
                            )
                        }
                        return@launch
                    }
                }
            } catch (e: Exception) {
                // Network error
            }

            _uiState.update {
                it.copy(
                    isLoading = false,
                    bannerNotification = "Не удалось создать сообщество. Попробуйте позже",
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
