package ru.shelf.client.android.ui.viewModels

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import ru.shelf.client.android.data.ApplicationStatus
import ru.shelf.client.android.data.mockApplicationsList
import ru.shelf.client.android.ui.screens.objects.ApplicationDetail

data class AdminApplicationDetailUiState(
    val application: ApplicationDetail? = null,
    val isNotFound: Boolean = false,
    val isStatusConflict: Boolean = false,
    val selectedCategory: String = "",
    val isCreatingNewCategory: Boolean = false,
    val newCategoryTitle: String = "",
    val newCategoryTitleError: String? = null,
    val categoryStatuses: List<String> = listOf("Читаю", "Просмотрено", "Запланировано"),
    val hasProgress: Boolean = true,
    val progressUnit: String = "стр.",
    val progressLimit: String = "350",
    val isRejectionDialogVisible: Boolean = false,
    val rejectionReasonInput: String = "",
    val rejectionReasonError: String? = null,
    val isServerError: Boolean = false,
    val serverErrorMessage: String? = null,
    val isApproved: Boolean = false,
    val isRejected: Boolean = false
)

class AdminApplicationDetailViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(AdminApplicationDetailUiState())
    val uiState: StateFlow<AdminApplicationDetailUiState> = _uiState.asStateFlow()

    fun loadApplication(id: String) {
        val app = mockApplicationsList.find { it.id == id }
        if (app == null) {
            _uiState.update { it.copy(isNotFound = true, application = null) }
        } else {
            _uiState.update {
                it.copy(
                    application = app,
                    isNotFound = false,
                    selectedCategory = app.proposedCategory,
                    hasProgress = app.proposedCategoryHasProgress,
                    progressUnit = app.proposedCategoryProgressUnit ?: "стр.",
                    progressLimit = app.proposedObjectProgressLimit?.toString() ?: "350",
                    isApproved = app.status == ApplicationStatus.APPROVED,
                    isRejected = app.status == ApplicationStatus.REJECTED
                )
            }
        }
    }

    fun selectCategory(category: String) {
        _uiState.update { it.copy(selectedCategory = category, isCreatingNewCategory = false) }
    }

    fun toggleCreatingNewCategory(enable: Boolean) {
        _uiState.update { it.copy(isCreatingNewCategory = enable, newCategoryTitleError = null) }
    }

    fun onNewCategoryTitleChange(title: String) {
        val error = when {
            title.length > 50 -> "Слишком длинное название (макс. 50 символов)"
            title.equals("Книги", ignoreCase = true) || title.equals("Фильмы", ignoreCase = true) -> "Раздел с таким названием уже существует"
            else -> null
        }
        _uiState.update { it.copy(newCategoryTitle = title, newCategoryTitleError = error) }
    }

    fun onHasProgressChange(hasProgress: Boolean) {
        _uiState.update { it.copy(hasProgress = hasProgress) }
    }

    fun onProgressUnitChange(unit: String) {
        _uiState.update { it.copy(progressUnit = unit) }
    }

    fun onProgressLimitChange(limit: String) {
        _uiState.update { it.copy(progressLimit = limit) }
    }

    fun approveApplication() {
        val state = _uiState.value
        val app = state.application ?: return

        if (state.isCreatingNewCategory) {
            if (state.newCategoryTitle.isBlank()) {
                _uiState.update { it.copy(newCategoryTitleError = "Введите название нового раздела") }
                return
            }
            if (state.newCategoryTitleError != null) {
                return
            }
        }

        val updatedCategory = if (state.isCreatingNewCategory) state.newCategoryTitle else state.selectedCategory
        val updatedApp = app.copy(
            status = ApplicationStatus.APPROVED,
            proposedCategory = updatedCategory,
            resultDescription = "Объект успешно добавлен в каталог. Раздел: $updatedCategory.",
            reviewDate = "Сегодня",
            objectId = (2000..9999).random().toString()
        )

        val index = mockApplicationsList.indexOfFirst { it.id == app.id }
        if (index != -1) {
            mockApplicationsList[index] = updatedApp
        }

        _uiState.update {
            it.copy(
                application = updatedApp,
                isApproved = true,
                isServerError = false
            )
        }
    }

    fun openRejectionDialog() {
        _uiState.update { it.copy(isRejectionDialogVisible = true, rejectionReasonInput = "", rejectionReasonError = null) }
    }

    fun closeRejectionDialog() {
        _uiState.update { it.copy(isRejectionDialogVisible = false) }
    }

    fun onRejectionReasonChange(reason: String) {
        _uiState.update { it.copy(rejectionReasonInput = reason, rejectionReasonError = null) }
    }

    fun confirmRejection() {
        val state = _uiState.value
        val app = state.application ?: return

        if (state.rejectionReasonInput.isBlank()) {
            _uiState.update { it.copy(rejectionReasonError = "Пожалуйста, укажите причину отклонения заявки") }
            return
        }

        val updatedApp = app.copy(
            status = ApplicationStatus.REJECTED,
            rejectionReason = state.rejectionReasonInput,
            reviewDate = "Сегодня"
        )

        val index = mockApplicationsList.indexOfFirst { it.id == app.id }
        if (index != -1) {
            mockApplicationsList[index] = updatedApp
        }

        _uiState.update {
            it.copy(
                application = updatedApp,
                isRejected = true,
                isRejectionDialogVisible = false
            )
        }
    }

    fun triggerServerError(msg: String) {
        _uiState.update { it.copy(isServerError = true, serverErrorMessage = msg) }
    }

    fun dismissServerError() {
        _uiState.update { it.copy(isServerError = false, serverErrorMessage = null) }
    }
}
