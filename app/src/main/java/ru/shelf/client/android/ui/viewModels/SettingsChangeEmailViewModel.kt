package ru.shelf.client.android.ui.viewModels

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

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

    }
}