package ru.shelf.client.android.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import ru.shelf.client.android.network.TokenManager
import ru.shelf.client.android.network.user.OwnProfileDto
import ru.shelf.client.android.network.user.PublicProfileDto

object UserSessionManager {

    private val _currentUserState = MutableStateFlow<User?>(mockUserMe)
    val currentUserState: StateFlow<User?> = _currentUserState.asStateFlow()

    private val _isAuthorizedState = MutableStateFlow<Boolean>(false)
    val isAuthorizedState: StateFlow<Boolean> = _isAuthorizedState.asStateFlow()

    fun initSession(initialIsAuthorized: Boolean) {
        _isAuthorizedState.value = initialIsAuthorized
        _currentUserState.value = if (initialIsAuthorized) mockUserMe else null
    }

    fun setSession(user: User?, isAuthorized: Boolean) {
        if (user != null) {
            CURRENT_USER_ID = user.id
            UsersRepository.upsertUser(user)
        }
        _currentUserState.value = user
        _isAuthorizedState.value = isAuthorized
    }

    fun updateFromOwnProfile(ownProfile: OwnProfileDto) {
        val user = ownProfile.toUser()
        setSession(user, isAuthorized = true)
    }

    fun logout() {
        TokenManager.clear()
        _currentUserState.value = null
        _isAuthorizedState.value = false
    }
}

fun OwnProfileDto.toUser(): User {
    return User(
        id = this.id,
        name = this.username,
        email = this.email,
        bio = this.description ?: "",
        avatarUrl = this.avatarUrl,
        coverUrl = this.bannerUrl,
        role = if (this.role == "platform_moderator") UserRole.ADMIN else UserRole.USER,
        friendsCount = this.friendsCount,
        isCurrentUser = true
    )
}

fun PublicProfileDto.toUser(): User {
    return User(
        id = this.id,
        name = this.username,
        bio = this.description ?: "",
        avatarUrl = this.avatarUrl,
        coverUrl = this.bannerUrl,
        isPrivate = this.isPrivate,
        friendsCount = this.friendsCount ?: 0,
        isCurrentUser = (this.id == CURRENT_USER_ID)
    )
}
