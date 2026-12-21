package ru.shelf.client.android.ui.viewModels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.shelf.client.android.data.ApplicationStatus
import ru.shelf.client.android.data.mockApplicationsList
import ru.shelf.client.android.network.NetworkClient
import ru.shelf.client.android.network.TokenManager
import ru.shelf.client.android.ui.screens.objects.ApplicationDetail

data class AdminModerationUiState(
    val filterStatus: ApplicationStatus? = ApplicationStatus.MODERATION,
    val isFilterDialogVisible: Boolean = false,
    val isLoadingError: Boolean = false,
    val applications: List<ApplicationDetail> = emptyList(),
    val nextCursor: String? = null,
    val isLoadingMore: Boolean = false
)

class AdminModerationViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(AdminModerationUiState())
    val uiState: StateFlow<AdminModerationUiState> = _uiState.asStateFlow()

    init {
        loadApplications()
    }

    fun loadApplications() {
        viewModelScope.launch {
            val statusParam = when (_uiState.value.filterStatus) {
                ApplicationStatus.MODERATION -> "pending"
                ApplicationStatus.APPROVED -> "approved"
                ApplicationStatus.REJECTED -> "rejected"
                null -> null
            }

            try {
                val token = TokenManager.authHeader
                if (token != null) {
                    val response = NetworkClient.moderationServiceApi.listCatalogSubmissions(
                        status = statusParam,
                        limit = 20,
                        userBearerHeader = token
                    )
                    if (response.isSuccessful && response.body() != null) {
                        val body = response.body()!!
                        val remoteList = body.items.map { dto ->
                            ApplicationDetail(
                                id = dto.id,
                                title = dto.title,
                                sendDate = dto.createdAt,
                                proposedCategory = dto.proposedCategoryName ?: "Книги",
                                description = dto.description ?: "",
                                status = when (dto.status) {
                                    "approved" -> ApplicationStatus.APPROVED
                                    "rejected" -> ApplicationStatus.REJECTED
                                    else -> ApplicationStatus.MODERATION
                                },
                                fileName = dto.imageUrl
                            )
                        }
                        _uiState.update {
                            it.copy(
                                applications = remoteList,
                                nextCursor = body.nextCursor,
                                isLoadingError = false
                            )
                        }
                        return@launch
                    }
                }
            } catch (e: Exception) {
                // Fallback to mock data for offline mode / preview
            }

            val allApps = mockApplicationsList.toList()
            val filtered = if (_uiState.value.filterStatus == null) {
                allApps
            } else {
                allApps.filter { it.status == _uiState.value.filterStatus }
            }
            _uiState.update {
                it.copy(
                    applications = filtered,
                    nextCursor = null,
                    isLoadingError = false
                )
            }
        }
    }

    fun loadMoreApplications() {
        val currentState = _uiState.value
        val cursor = currentState.nextCursor ?: return
        if (currentState.isLoadingMore) return

        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingMore = true) }
            val statusParam = when (currentState.filterStatus) {
                ApplicationStatus.MODERATION -> "pending"
                ApplicationStatus.APPROVED -> "approved"
                ApplicationStatus.REJECTED -> "rejected"
                null -> null
            }

            try {
                val token = TokenManager.authHeader
                if (token != null) {
                    val response = NetworkClient.moderationServiceApi.listCatalogSubmissions(
                        status = statusParam,
                        limit = 20,
                        cursor = cursor,
                        userBearerHeader = token
                    )
                    if (response.isSuccessful && response.body() != null) {
                        val body = response.body()!!
                        val remoteList = body.items.map { dto ->
                            ApplicationDetail(
                                id = dto.id,
                                title = dto.title,
                                sendDate = dto.createdAt,
                                proposedCategory = dto.proposedCategoryName ?: "Книги",
                                description = dto.description ?: "",
                                status = when (dto.status) {
                                    "approved" -> ApplicationStatus.APPROVED
                                    "rejected" -> ApplicationStatus.REJECTED
                                    else -> ApplicationStatus.MODERATION
                                },
                                fileName = dto.imageUrl
                            )
                        }
                        _uiState.update {
                            it.copy(
                                applications = it.applications + remoteList,
                                nextCursor = body.nextCursor,
                                isLoadingMore = false
                            )
                        }
                        return@launch
                    }
                }
            } catch (e: Exception) {
                // Fallback
            }
            _uiState.update { it.copy(isLoadingMore = false) }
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
