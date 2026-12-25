package ru.shelf.client.android.data

import android.content.Context
import android.content.SharedPreferences
import com.google.gson.Gson
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import ru.shelf.client.android.network.ApiConfig
import ru.shelf.client.android.network.NetworkClient
import ru.shelf.client.android.network.TokenManager
import ru.shelf.client.android.network.user.LoginRequestDto
import ru.shelf.client.android.network.user.OwnProfileDto
import ru.shelf.client.android.network.user.PublicProfileDto
import ru.shelf.client.android.network.user.RefreshRequestDto

object UserSessionManager {

    private const val PREFS_NAME = "shelf_user_session_prefs"
    private const val KEY_USER_JSON = "saved_user_json"
    private const val KEY_IS_AUTHORIZED = "saved_is_authorized"

    private var prefs: SharedPreferences? = null
    private val gson = Gson()

    private val _currentUserState = MutableStateFlow<User?>(null)
    val currentUserState: StateFlow<User?> = _currentUserState.asStateFlow()

    private val _isAuthorizedState = MutableStateFlow<Boolean>(false)
    val isAuthorizedState: StateFlow<Boolean> = _isAuthorizedState.asStateFlow()

    fun initFromStorage(context: Context) {
        TokenManager.init(context)
        ApiConfig.initFromResources(context)

        if (prefs == null) {
            prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        }

        val savedUserJson = prefs?.getString(KEY_USER_JSON, null)

        val restoredUser = if (!savedUserJson.isNullOrBlank()) {
            try {
                gson.fromJson(savedUserJson, User::class.java)
            } catch (e: Exception) {
                null
            }
        } else null

        if (TokenManager.rememberMe && TokenManager.hasSavedSession) {
            CURRENT_USER_ID = restoredUser?.id ?: ""
            _currentUserState.value = restoredUser
            _isAuthorizedState.value = true

            validateAndRefreshSession()
        } else {
            logout()
        }
    }

    private fun validateAndRefreshSession() {
        val token = TokenManager.authHeader
        CoroutineScope(Dispatchers.IO).launch {
            if (token != null) {
                try {
                    val response = NetworkClient.userServiceApi.getOwnProfile(token)
                    if (response.isSuccessful && response.body() != null) {
                        val own = response.body()!!
                        val updatedUser = own.toUser()
                        setSession(updatedUser, isAuthorized = true)
                        return@launch
                    } else if (response.code() == 404) {
                        logout()
                        return@launch
                    } else if (response.code() == 401) {
                        val refreshToken = TokenManager.refreshToken
                        if (!refreshToken.isNullOrBlank()) {
                            val refreshRes = NetworkClient.userServiceApi.refreshTokens(
                                RefreshRequestDto(refreshToken)
                            )
                            if (refreshRes.isSuccessful && refreshRes.body() != null) {
                                val body = refreshRes.body()!!
                                TokenManager.accessToken = body.accessToken
                                TokenManager.refreshToken = body.refreshToken
                                val newProfileRes = NetworkClient.userServiceApi.getOwnProfile(TokenManager.authHeader ?: "")
                                if (newProfileRes.isSuccessful && newProfileRes.body() != null) {
                                    setSession(newProfileRes.body()!!.toUser(), isAuthorized = true)
                                    return@launch
                                } else if (newProfileRes.code() == 404 || newProfileRes.code() == 401) {
                                    logout()
                                    return@launch
                                }
                            }
                        }
                    }
                } catch (e: Exception) {
                    // Ignore
                }
            }

            val savedId = TokenManager.savedIdentifier
            val savedPass = TokenManager.savedPassword
            if (TokenManager.rememberMe && !savedId.isNullOrBlank() && !savedPass.isNullOrBlank()) {
                try {
                    val loginRes = NetworkClient.userServiceApi.login(
                        LoginRequestDto(identifier = savedId, password = savedPass)
                    )
                    if (loginRes.isSuccessful && loginRes.body() != null) {
                        val body = loginRes.body()!!
                        TokenManager.accessToken = body.accessToken
                        TokenManager.refreshToken = body.refreshToken
                        val updatedUser = body.user.toUser()
                        setSession(updatedUser, isAuthorized = true)
                        return@launch
                    }
                } catch (e: Exception) {
                    // Ignore
                }
            }

            logout()
        }
    }

    fun setSession(user: User?, isAuthorized: Boolean) {
        if (user != null) {
            CURRENT_USER_ID = user.id
        }
        _currentUserState.value = user
        _isAuthorizedState.value = isAuthorized

        val editor = prefs?.edit()
        if (isAuthorized && user != null) {
            editor?.putString(KEY_USER_JSON, gson.toJson(user))
            editor?.putBoolean(KEY_IS_AUTHORIZED, true)
        } else {
            editor?.remove(KEY_USER_JSON)
            editor?.putBoolean(KEY_IS_AUTHORIZED, false)
        }
        editor?.apply()
    }

    fun updateFromOwnProfile(ownProfile: OwnProfileDto) {
        val user = ownProfile.toUser()
        setSession(user, isAuthorized = true)
    }

    fun logout() {
        TokenManager.clear()
        _currentUserState.value = null
        _isAuthorizedState.value = false
        prefs?.edit()?.clear()?.apply()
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
    val reqStatus = when (this.relationship?.friendRequestDirection) {
        "outgoing" -> FriendRequestStatus.OUTGOING
        "incoming" -> FriendRequestStatus.INCOMING
        else -> FriendRequestStatus.NONE
    }
    return User(
        id = this.id,
        name = this.username,
        bio = this.description ?: "",
        avatarUrl = this.avatarUrl,
        coverUrl = this.bannerUrl,
        isPrivate = this.isPrivate,
        friendsCount = this.friendsCount ?: 0,
        isCurrentUser = (this.id == CURRENT_USER_ID),
        isFriend = this.relationship?.isFriend == true,
        isBlockedByMe = this.relationship?.blockedByMe == true,
        isBlockedMe = this.relationship?.blockedMe == true,
        friendRequestStatus = reqStatus
    )
}
