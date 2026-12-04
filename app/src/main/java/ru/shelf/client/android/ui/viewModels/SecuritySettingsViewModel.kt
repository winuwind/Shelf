package ru.shelf.client.android.ui.viewModels

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import ru.shelf.client.android.data.SecuritySettingsRepository
import ru.shelf.client.android.data.UserSession

data class SecuritySettingsUiState(
    val email: String = "",
    val isEmailVerified: Boolean = true,
    val pendingEmail: String? = null,
    val sessions: List<UserSession> = emptyList(),
    val errorMessage: String? = null
)

class SecuritySettingsViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(SecuritySettingsUiState())
    val uiState: StateFlow<SecuritySettingsUiState> = _uiState.asStateFlow()

    init {
        loadSecuritySettings()
    }

    fun loadSecuritySettings() {
        _uiState.update {
            it.copy(
                email = SecuritySettingsRepository.getEmail(),
                isEmailVerified = SecuritySettingsRepository.isEmailVerified(),
                pendingEmail = SecuritySettingsRepository.getPendingEmail(),
                sessions = SecuritySettingsRepository.getSessions(),
                errorMessage = null
            )
        }
    }

    fun endSession(
        session: UserSession,
        onResult: (Boolean) -> Unit
    ) {
        val isEnded = SecuritySettingsRepository.endSession(session.id)

        if (isEnded) {
            loadSecuritySettings()
        } else {
            _uiState.update {
                it.copy(errorMessage = "Не удалось завершить сессию")
            }
        }

        onResult(isEnded)
    }

    fun endAllSessions(onResult: (Boolean) -> Unit) {
        val isEnded = SecuritySettingsRepository.endAllOtherSessions()

        if (isEnded) {
            loadSecuritySettings()
        } else {
            _uiState.update {
                it.copy(errorMessage = "Не удалось завершить сессии")
            }
        }

        onResult(isEnded)
    }

    fun resendConfirmation() {
        val isSent = SecuritySettingsRepository.resendEmailConfirmation()

        _uiState.update {
            it.copy(
                errorMessage = if (isSent) null
                else "Не удалось отправить письмо повторно"
            )
        }
    }

    fun cancelEmailChange() {
        val isCancelled = SecuritySettingsRepository.cancelEmailChange()

        if (isCancelled) {
            loadSecuritySettings()
        } else {
            _uiState.update {
                it.copy(errorMessage = "Не удалось отменить изменение почты")
            }
        }
    }

    fun requestEmailChange(newEmail: String, onResult: (Boolean) -> Unit) {
        val isRequested =
            SecuritySettingsRepository.requestEmailChange(newEmail)

        if (isRequested) {
            loadSecuritySettings()
        } else {
            _uiState.update {
                it.copy(errorMessage = "Не удалось изменить электронную почту")
            }
        }

        onResult(isRequested)
    }

    fun dismissError() {
        _uiState.update {
            it.copy(errorMessage = null)
        }
    }
}