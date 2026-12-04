package ru.shelf.client.android.ui.viewModels

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class SettingsChangePasswordUiState(
    val currentPassword: String = "",
    val newPassword: String = "",
    val confirmNewPassword: String = "",
    val errorMessage: String? = null
) {
    val canSave: Boolean
        get() = currentPassword.isNotBlank() &&
                newPassword.isNotBlank() &&
                confirmNewPassword.isNotBlank() &&
                newPassword == confirmNewPassword
}

class SettingsChangePasswordViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(SettingsChangePasswordUiState())
    val uiState: StateFlow<SettingsChangePasswordUiState> =
        _uiState.asStateFlow()

    fun onCurrentPasswordChange(value: String) {
        _uiState.update {
            it.copy(currentPassword = value, errorMessage = null)
        }
    }

    fun onNewPasswordChange(value: String) {
        _uiState.update {
            it.copy(newPassword = value, errorMessage = null)
        }
    }

    fun onConfirmNewPasswordChange(value: String) {
        _uiState.update {
            it.copy(confirmNewPassword = value, errorMessage = null)
        }
    }

    fun validateAndGetPasswords(
        onSuccess: (String, String) -> Unit
    ) {
        val state = _uiState.value

        if (state.currentPassword.isBlank() ||
            state.newPassword.isBlank() ||
            state.confirmNewPassword.isBlank()
        ) {
            return
        }

        if (state.newPassword != state.confirmNewPassword) {
            _uiState.update {
                it.copy(errorMessage = "Пароли не совпадают")
            }
            return
        }

        onSuccess(state.currentPassword, state.newPassword)
    }
}