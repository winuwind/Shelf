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

data class ApplicationDetailUiState(
    val application: ApplicationDetail? = null,
    val isLoading: Boolean = false,
    val isNotFound: Boolean = false,
    val errorMessage: String? = null
)

class ApplicationDetailViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(ApplicationDetailUiState())
    val uiState: StateFlow<ApplicationDetailUiState> = _uiState.asStateFlow()

    private var loadedApplicationId: String? = null

    fun loadApplication(id: String) {
        if (loadedApplicationId == id && _uiState.value.application != null) return
        loadedApplicationId = id

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, isNotFound = false) }

            try {
                val token = TokenManager.authHeader
                if (token != null) {
                    val categoriesRes = NetworkClient.catalogServiceApi.getCategories()
                    val categories = if (categoriesRes.isSuccessful && categoriesRes.body() != null) {
                        categoriesRes.body()!!.items
                    } else {
                        emptyList()
                    }

                    val response = NetworkClient.catalogServiceApi.getMySubmissions(token)
                    if (response.isSuccessful && response.body() != null) {
                        val body = response.body()!!
                        val dto = body.items.find { it.id.toString() == id }

                        if (dto != null) {
                            val catName = dto.proposedCategoryName
                                ?: categories.find { it.id == dto.categoryId }?.name
                                ?: "Раздел ${dto.categoryId ?: 1}"

                            val appDetail = ApplicationDetail(
                                id = dto.id.toString(),
                                title = dto.title,
                                sendDate = dto.createdAt,
                                proposedCategory = catName,
                                description = dto.description ?: "",
                                status = when (dto.status) {
                                    "approved" -> ApplicationStatus.APPROVED
                                    "rejected" -> ApplicationStatus.REJECTED
                                    else -> ApplicationStatus.MODERATION
                                },
                                fileName = dto.imageUrl,
                                rejectionReason = dto.rejectionReason,
                                resultDescription = if (dto.status == "approved") "Объект добавлен в каталог." else null,
                                reviewDate = dto.createdAt,
                                objectId = dto.resultObjectId?.toString()
                            )

                            _uiState.update {
                                it.copy(application = appDetail, isLoading = false, isNotFound = false)
                            }
                            return@launch
                        }
                    }
                }

                _uiState.update {
                    it.copy(isLoading = false, isNotFound = true)
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(isLoading = false, errorMessage = e.message ?: "Ошибка загрузки")
                }
            }
        }
    }
}
