package ru.shelf.client.android.ui.viewModels

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class AccountSettingsUiState(
    val title: String = "Настройки учетной записи",
    val profileTitle: String = "Профиль",
    val profileSubtitle: String =
        "Изменение личной информации и настроек приватности",
    val securityTitle: String = "Безопасность",
    val securitySubtitle: String =
        "Пароль, электронная почта, заблокированные пользователи, активные сессии"
)

class AccountSettingsViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(AccountSettingsUiState())
    val uiState: StateFlow<AccountSettingsUiState> = _uiState.asStateFlow()
}