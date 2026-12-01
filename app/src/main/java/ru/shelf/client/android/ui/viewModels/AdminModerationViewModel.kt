package ru.shelf.client.android.ui.viewModels

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import ru.shelf.client.android.data.ApplicationStatus
import ru.shelf.client.android.data.mockApplicationsList
import ru.shelf.client.android.ui.screens.objects.ApplicationDetail

data class AdminModerationUiState(
    val filterStatus: ApplicationStatus? = ApplicationStatus.MODERATION, // null means "Все"
    val isFilterDialogVisible: Boolean = false,
    val isLoadingError: Boolean = false,
    val applications: List<ApplicationDetail> = emptyList()
)

class AdminModerationViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(AdminModerationUiState())
    val uiState: StateFlow<AdminModerationUiState> = _uiState.asStateFlow()

    init {
        loadApplications()
    }

    fun loadApplications() {
        _uiState.update { currentState ->
            val allApps = mockApplicationsList.toList()
            val filtered = if (currentState.filterStatus == null) {
                allApps
            } else {
                allApps.filter { it.status == currentState.filterStatus }
            }
            currentState.copy(
                applications = filtered,
                isLoadingError = false
            )
        }
    }

    fun setFilterStatus(status: ApplicationStatus?) {
        _uiState.update { it.copy(filterStatus = status, isFilterDialogVisible = false) }
        loadApplications()
    }

    fun openFilterDialog() {
        _uiState.update { it.copy(isFilterDialogVisible = true) }
    }

    fun closeFilterDialog() {
        _uiState.update { it.copy(isFilterDialogVisible = false) }
    }

    fun triggerLoadingError() {
        _uiState.update { it.copy(isLoadingError = true) }
    }

    fun retryLoading() {
        _uiState.update { it.copy(isLoadingError = false) }
        loadApplications()
    }
}
