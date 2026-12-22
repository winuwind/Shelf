package ru.shelf.client.android.ui.viewModels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.shelf.client.android.data.CURRENT_USER_ID
import ru.shelf.client.android.data.CollectionVisibility
import ru.shelf.client.android.data.ProfilePrivacySettings
import ru.shelf.client.android.data.UsersRepository
import ru.shelf.client.android.network.NetworkClient
import ru.shelf.client.android.network.TokenManager

data class ProfileSettingsUiState(
    val displayName: String = "",
    val about: String = "",
    val profilePrivacy: String = "Все",
    val descriptionPrivacy: String = "Все",
    val friendsPrivacy: String = "Все",
    val communitiesPrivacy: String = "Все",
    val errorMessage: String? = null
)

class ProfileSettingsViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(ProfileSettingsUiState())
    val uiState: StateFlow<ProfileSettingsUiState> = _uiState.asStateFlow()

    init {
        loadProfileSettings()
    }

    companion object {
        private val privacySettings =
            mutableMapOf<String, ProfilePrivacySettings>()
    }

    private fun CollectionVisibility.toDisplayName() = when (this) {
        CollectionVisibility.PUBLIC -> "Все"
        CollectionVisibility.FRIENDS_ONLY -> "Только друзья"
        CollectionVisibility.PRIVATE -> "Только я"
    }

    private fun String.toVisibility() = when (this) {
        "Только друзья" -> CollectionVisibility.FRIENDS_ONLY
        "Только я" -> CollectionVisibility.PRIVATE
        else -> CollectionVisibility.PUBLIC
    }

    private fun loadProfileSettings() {
        viewModelScope.launch {
            try {
                val token = TokenManager.authHeader
                if (token != null) {
                    val response = NetworkClient.userServiceApi.getOwnProfile(token)
                    if (response.isSuccessful && response.body() != null) {
                        val own = response.body()!!
                        _uiState.update {
                            it.copy(
                                displayName = own.username,
                                about = own.description ?: "",
                                profilePrivacy = own.privacy.profileVisibility.run {
                                    when(this) {
                                        "friends" -> "Только друзья"
                                        "private" -> "Только я"
                                        else -> "Все"
                                    }
                                },
                                descriptionPrivacy = own.privacy.descriptionVisibility.run {
                                    when(this) {
                                        "friends" -> "Только друзья"
                                        "private" -> "Только я"
                                        else -> "Все"
                                    }
                                },
                                friendsPrivacy = own.privacy.friendsVisibility.run {
                                    when(this) {
                                        "friends" -> "Только друзья"
                                        "private" -> "Только я"
                                        else -> "Все"
                                    }
                                },
                                communitiesPrivacy = own.privacy.communitiesVisibility.run {
                                    when(this) {
                                        "friends" -> "Только друзья"
                                        "private" -> "Только я"
                                        else -> "Все"
                                    }
                                },
                                errorMessage = null
                            )
                        }
                        return@launch
                    }
                }
            } catch (e: Exception) {
                // Fallback
            }

            val user = UsersRepository.getById(CURRENT_USER_ID)
            if (user == null) {
                _uiState.update {
                    it.copy(
                        errorMessage = "Не удалось загрузить настройки профиля"
                    )
                }
                return@launch
            }

            val privacy = privacySettings.getOrPut(user.id) {
                ProfilePrivacySettings(
                    profile = if (user.isPrivate) CollectionVisibility.FRIENDS_ONLY else CollectionVisibility.PUBLIC,
                    description = if (user.isBioPrivate) CollectionVisibility.FRIENDS_ONLY else CollectionVisibility.PUBLIC,
                    friends = if (user.isFriendsPrivate) CollectionVisibility.FRIENDS_ONLY else CollectionVisibility.PUBLIC,
                    communities = if (user.isCommunitiesPrivate) CollectionVisibility.FRIENDS_ONLY else CollectionVisibility.PUBLIC
                )
            }

            _uiState.update {
                it.copy(
                    displayName = user.name,
                    about = user.bio,
                    profilePrivacy = privacy.profile.toDisplayName(),
                    descriptionPrivacy = privacy.description.toDisplayName(),
                    friendsPrivacy = privacy.friends.toDisplayName(),
                    communitiesPrivacy = privacy.communities.toDisplayName(),
                    errorMessage = null
                )
            }
        }
    }

    fun onDisplayNameChange(value: String) {
        _uiState.update {
            it.copy(displayName = value, errorMessage = null)
        }
    }

    fun onAboutChange(value: String) {
        _uiState.update {
            it.copy(about = value, errorMessage = null)
        }
    }

    fun onProfilePrivacyChange(value: String) {
        _uiState.update {
            it.copy(profilePrivacy = value, errorMessage = null)
        }
    }

    fun onDescriptionPrivacyChange(value: String) {
        _uiState.update {
            it.copy(descriptionPrivacy = value, errorMessage = null)
        }
    }

    fun onFriendsPrivacyChange(value: String) {
        _uiState.update {
            it.copy(friendsPrivacy = value, errorMessage = null)
        }
    }

    fun onCommunitiesPrivacyChange(value: String) {
        _uiState.update {
            it.copy(communitiesPrivacy = value, errorMessage = null)
        }
    }

    fun saveProfile(onSuccess: () -> Unit) {
        val state = _uiState.value
        val currentUser = UsersRepository.getById(CURRENT_USER_ID)

        if (currentUser == null) {
            _uiState.update {
                it.copy(
                    errorMessage = "Не удалось сохранить профиль. Попробуйте позже"
                )
            }
            return
        }

        val privacy = ProfilePrivacySettings(
            profile = state.profilePrivacy.toVisibility(),
            description = state.descriptionPrivacy.toVisibility(),
            friends = state.friendsPrivacy.toVisibility(),
            communities = state.communitiesPrivacy.toVisibility()
        )

        val updatedUser = currentUser.copy(
            name = state.displayName.trim(),
            bio = state.about.trim(),
            isPrivate = privacy.profile != CollectionVisibility.PUBLIC,
            isBioPrivate = privacy.description != CollectionVisibility.PUBLIC,
            isFriendsPrivate = privacy.friends != CollectionVisibility.PUBLIC,
            isCommunitiesPrivate = privacy.communities != CollectionVisibility.PUBLIC
        )

        val isSaved = UsersRepository.updateUser(updatedUser)

        if (isSaved) {
            privacySettings[currentUser.id] = privacy
            _uiState.update {
                it.copy(errorMessage = null)
            }
            onSuccess()
        } else {
            _uiState.update {
                it.copy(
                    errorMessage = "Не удалось сохранить профиль. Попробуйте позже"
                )
            }
        }
    }
}
