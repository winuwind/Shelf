package ru.shelf.client.android.ui.viewModels

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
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

    }

    fun endSession(
        session: UserSession,
        onResult: (Boolean) -> Unit
    ) {

    }

    fun endAllSessions(onResult: (Boolean) -> Unit) {

    }

    fun resendConfirmation() {

    }

    fun cancelEmailChange() {

    }

    fun requestEmailChange(newEmail: String, onResult: (Boolean) -> Unit) {

    }

    fun dismissError() {
        _uiState.update {
            it.copy(errorMessage = null)
        }
    }
}