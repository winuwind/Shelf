package ru.shelf.client.android.ui.viewModels

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import ru.shelf.client.android.data.SecuritySettingsRepository

data class SettingsChangeEmailUiState(
    val newEmail: String = "",
    val currentPassword: String = "",
    val errorMessage: String? = null
)

class SettingsChangeEmailViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(SettingsChangeEmailUiState())
    val uiState: StateFlow<SettingsChangeEmailUiState> = _uiState.asStateFlow()

    fun updateNewEmail(value: String) {
        _uiState.update {
            it.copy(newEmail = value, errorMessage = null)
        }
    }

    fun updateCurrentPassword(value: String) {
        _uiState.update {
            it.copy(currentPassword = value, errorMessage = null)
        }
    }

    fun saveEmail(onResult: (Boolean) -> Unit) {
        val state = _uiState.value
        val newEmail = state.newEmail.trim()

        if (newEmail.isBlank() || state.currentPassword.isBlank()) {
            _uiState.update {
                it.copy(errorMessage = "Заполните все поля")
            }
            onResult(false)
            return
        }

        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(newEmail).matches()) {
            _uiState.update {
                it.copy(errorMessage = "Введите корректный адрес электронной почты")
            }
            onResult(false)
            return
        }

        val isSaved = SecuritySettingsRepository.requestEmailChange(newEmail)

        if (isSaved) {
            _uiState.update {
                it.copy(errorMessage = null)
            }
        } else {
            _uiState.update {
                it.copy(
                    errorMessage = "Не удалось отправить письмо. Попробуйте позже"
                )
            }
        }

        onResult(isSaved)
    }
}