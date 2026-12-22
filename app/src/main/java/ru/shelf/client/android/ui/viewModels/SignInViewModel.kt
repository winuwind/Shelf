package ru.shelf.client.android.ui.viewModels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.shelf.client.android.network.NetworkClient
import ru.shelf.client.android.network.TokenManager
import ru.shelf.client.android.network.user.LoginRequestDto

data class SignInUiState(
    val emailOrName: String = TokenManager.savedIdentifier ?: "",
    val password: String = TokenManager.savedPassword ?: "",
    val rememberMe: Boolean = TokenManager.rememberMe || TokenManager.savedIdentifier != null,
    val isPasswordVisible: Boolean = false,
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

class SignInViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(SignInUiState())
    val uiState: StateFlow<SignInUiState> = _uiState.asStateFlow()

    fun onEmailOrNameChange(value: String) {
        _uiState.update { it.copy(emailOrName = value, errorMessage = null) }
    }

    fun onPasswordChange(value: String) {
        _uiState.update { it.copy(password = value, errorMessage = null) }
    }

    fun toggleRememberMe() {
        _uiState.update { it.copy(rememberMe = !it.rememberMe) }
    }

    fun togglePasswordVisibility() {
        _uiState.update { it.copy(isPasswordVisible = !it.isPasswordVisible) }
    }

    fun signIn(onSuccess: (isModerator: Boolean) -> Unit) {
        val state = _uiState.value
        if (state.emailOrName.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Введите email или логин") }
            return
        }
        if (state.password.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Введите пароль") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                val response = NetworkClient.userServiceApi.login(
                    LoginRequestDto(
                        identifier = state.emailOrName,
                        password = state.password
                    )
                )
                if (response.isSuccessful && response.body() != null) {
                    val body = response.body()!!
                    TokenManager.accessToken = body.accessToken
                    TokenManager.refreshToken = body.refreshToken

                    if (state.rememberMe) {
                        TokenManager.saveCredentials(state.emailOrName, state.password)
                    } else {
                        TokenManager.clearCredentials()
                    }

                    ru.shelf.client.android.data.UserSessionManager.updateFromOwnProfile(body.user)
                    val isModerator = body.user.role == "platform_moderator"
                    _uiState.update { it.copy(isLoading = false) }
                    onSuccess(isModerator)
                } else {
                    val errorMsg = when (response.code()) {
                        401 -> "Неверный логин или пароль"
                        429 -> "Вход временно заблокирован. Попробуйте позже"
                        else -> "Ошибка авторизации (${response.code()})"
                    }
                    _uiState.update { it.copy(isLoading = false, errorMessage = errorMsg) }
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false, errorMessage = e.message) }

            }
        }
    }
}
