package ru.shelf.client.android.ui.viewModels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.shelf.client.android.data.ApplicationDetail
import ru.shelf.client.android.data.ApplicationStatus
import ru.shelf.client.android.network.NetworkClient
import ru.shelf.client.android.network.TokenManager

data class MyApplicationsUiState(
    val applications: List<ApplicationDetail> = emptyList(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

class MyApplicationsViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(MyApplicationsUiState())
    val uiState: StateFlow<MyApplicationsUiState> = _uiState.asStateFlow()

    init {
        loadMyApplications()
    }

    fun loadMyApplications() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                val token = TokenManager.authHeader
                if (token != null) {
                    val response = NetworkClient.catalogServiceApi.getMySubmissions(token)
                    if (response.isSuccessful && response.body() != null) {
                        val body = response.body()!!
                        val items = body.items.map { dto ->
                            ApplicationDetail(
                                id = dto.id.toString(),
                                title = dto.title,
                                sendDate = dto.createdAt,
                                proposedCategory = dto.proposedCategoryName ?: "Раздел ${dto.categoryId ?: 1}",
                                description = dto.description ?: "",
                                status = when (dto.status) {
                                    "approved" -> ApplicationStatus.APPROVED
                                    "rejected" -> ApplicationStatus.REJECTED
                                    else -> ApplicationStatus.MODERATION
                                },
                                fileName = dto.imageUrl,
                                rejectionReason = dto.rejectionReason,
                                objectId = dto.resultObjectId?.toString()
                            )
                        }
                        _uiState.update { it.copy(applications = items, isLoading = false) }
                        return@launch
                    }
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(errorMessage = e.message ?: "Ошибка загрузки", isLoading = false)
                }
                return@launch
            }

            _uiState.update {
                it.copy(applications = emptyList(), isLoading = false)
            }
        }
    }
}
