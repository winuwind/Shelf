package ru.shelf.client.android.ui.viewModels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.shelf.client.android.data.ApplicationDetail
import ru.shelf.client.android.data.ApplicationStatus
import ru.shelf.client.android.data.CatalogObject
import ru.shelf.client.android.data.Category
import ru.shelf.client.android.network.NetworkClient
import ru.shelf.client.android.network.TokenManager
import ru.shelf.client.android.network.moderation.DecisionRequestDto
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class AdminDetailSubScreen {
    DETAIL,
    SELECT_CATEGORY,
    CREATE_CATEGORY,
    REJECT_FORM
}

data class PreparedCategory(
    val name: String,
    val statuses: List<String>,
    val hasProgress: Boolean,
    val progressUnit: String?
)

data class AdminApplicationDetailUiState(
    val applicationId: String = "",
    val application: ApplicationDetail? = null,
    val isNotFound: Boolean = false,
    val subScreen: AdminDetailSubScreen = AdminDetailSubScreen.DETAIL,
    val availableCategories: List<Category> = emptyList(),
    val selectedCategory: String = "",
    val isNewCategorySelected: Boolean = false,
    val preparedNewCategory: PreparedCategory? = null,
    val tempSelectedCategory: String = "",
    val draftCategoryTitle: String = "",
    val draftCategoryTitleError: String? = null,
    val draftCategoryTitleHelper: String? = null,
    val draftStatuses: List<String> = emptyList(),
    val newStatusInput: String = "",
    val draftHasProgress: Boolean = false,
    val draftProgressUnit: String = "",
    val draftProgressUnitError: String? = null,
    val showCreateCategoryValidationBanner: Boolean = false,
    val progressLimitInput: String = "",
    val progressLimitError: String? = null,
    val catalogSearchQuery: String = "",
    val catalogSearchResults: List<CatalogObject> = emptyList(),
    val rejectionReasonInput: String = "",
    val rejectionReasonError: String? = null,
    val isRejectServerError: Boolean = false,
    val isJustApproved: Boolean = false,
    val isJustRejected: Boolean = false,
    val isStatusConflict: Boolean = false,
    val isAddObjectError: Boolean = false,
    val isCreateCategoryError: Boolean = false
) {
    val currentCategoryHasProgress: Boolean
        get() = if (isNewCategorySelected) {
            preparedNewCategory?.hasProgress ?: false
        } else {
            availableCategories.find { it.name.equals(selectedCategory, ignoreCase = true) }?.isProgressAvailable ?: false
        }

    val currentProgressUnit: String?
        get() = if (isNewCategorySelected) {
            preparedNewCategory?.progressUnit
        } else {
            availableCategories.find { it.name.equals(selectedCategory, ignoreCase = true) }?.unitProgress
        }
}

class AdminApplicationDetailViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(AdminApplicationDetailUiState())
    val uiState: StateFlow<AdminApplicationDetailUiState> = _uiState.asStateFlow()

    private var searchJob: Job? = null

    fun loadApplication(id: String) {
        viewModelScope.launch {
            try {
                val token = TokenManager.authHeader
                if (token != null) {
                    val resCat = NetworkClient.catalogServiceApi.getCategories()
                    val categories = if (resCat.isSuccessful && resCat.body() != null) {
                        resCat.body()!!.items.map { dto ->
                            Category(
                                id = dto.id,
                                name = dto.name,
                                listAvailableStatus = dto.capabilities?.allowedStatuses ?: emptyList()
                            )
                        }
                    } else {
                        emptyList()
                    }
                    val resApp = NetworkClient.moderationServiceApi.getCatalogSubmissionDetail(id, token)
                    if (resApp.isSuccessful && resApp.body() != null) {
                        val app = resApp.body()!!

                        var authorName: String? = null
                        if (app.authorId != null) {
                            try {
                                val userRes = NetworkClient.userServiceApi.getUserProfile(app.authorId)
                                if (userRes.isSuccessful) {
                                    authorName = userRes.body()?.username
                                }
                            } catch (e: Exception) {
                                // Ignore
                            }
                        }

                        val appDetail = ApplicationDetail(
                            id = id,
                            title = app.title,
                            sendDate = app.createdAt,
                            proposedCategory = app.proposedCategoryName ?: categories.find { it.id == app.categoryId }?.name ?: categories.firstOrNull()?.name ?: "Книги",
                            description = app.description ?: "",
                            status = when (app.status) {
                                "pending" -> ApplicationStatus.MODERATION
                                "approved" -> ApplicationStatus.APPROVED
                                else -> ApplicationStatus.REJECTED
                            },
                            imageUrl = app.imageUrl,
                            authorName = authorName ?: "Пользователь",
                            rejectionReason = app.rejectionReason
                        )

                        val initialSelectedCategory = categories.find { it.id == app.categoryId }?.name
                            ?: app.proposedCategoryName
                            ?: categories.firstOrNull()?.name
                            ?: ""

                        _uiState.update {
                            AdminApplicationDetailUiState(
                                applicationId = id,
                                application = appDetail,
                                isNotFound = false,
                                subScreen = AdminDetailSubScreen.DETAIL,
                                availableCategories = categories,
                                selectedCategory = initialSelectedCategory,
                                isNewCategorySelected = app.proposedCategoryName != null && categories.none { it.name.equals(app.proposedCategoryName, ignoreCase = true) },
                                preparedNewCategory = if (app.proposedCategoryName != null && categories.none { it.name.equals(app.proposedCategoryName, ignoreCase = true) }) {
                                    PreparedCategory(
                                        name = app.proposedCategoryName,
                                        statuses = emptyList(),
                                        hasProgress = false,
                                        progressUnit = null
                                    )
                                } else null,
                                tempSelectedCategory = initialSelectedCategory,
                                progressLimitInput = "",
                                catalogSearchQuery = app.title,
                                catalogSearchResults = emptyList()
                            )
                        }

                        searchCatalog(app.title)
                        return@launch
                    }
                }
            } catch (e: Exception) {
                // Ignore
            }

            _uiState.update {
                it.copy(isNotFound = true, application = null)
            }
        }
    }

    private fun searchCatalog(query: String) {
        searchJob?.cancel()
        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            _uiState.update { it.copy(catalogSearchResults = emptyList()) }
            return
        }

        searchJob = viewModelScope.launch {
            try {
                val categories = _uiState.value.availableCategories.ifEmpty {
                    val resCat = NetworkClient.catalogServiceApi.getCategories()
                    if (resCat.isSuccessful && resCat.body() != null) {
                        resCat.body()!!.items.map { dto ->
                            Category(
                                id = dto.id,
                                name = dto.name,
                                listAvailableStatus = dto.capabilities?.allowedStatuses ?: emptyList()
                            )
                        }
                    } else emptyList()
                }

                val res = NetworkClient.catalogServiceApi.getCatalogObjects(query = trimmed)
                if (res.isSuccessful && res.body() != null) {
                    val dtos = res.body()!!.items
                    val results = dtos.map { dto ->
                        CatalogObject(
                            id = dto.id,
                            category = categories.find { it.id == dto.categoryId } ?: Category(dto.categoryId, "Раздел ${dto.categoryId}"),
                            title = dto.title,
                            imageUrl = dto.imageUrl,
                            rating = dto.ratingSummary?.average,
                            ratingsCount = dto.ratingSummary?.count ?: 0
                        )
                    }
                    _uiState.update { it.copy(catalogSearchResults = results) }
                } else {
                    _uiState.update { it.copy(catalogSearchResults = emptyList()) }
                }
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) throw e
                _uiState.update { it.copy(catalogSearchResults = emptyList()) }
            }
        }
    }

    fun onCatalogSearchQueryChange(query: String) {
        _uiState.update {
            it.copy(catalogSearchQuery = query)
        }
        searchCatalog(query)
    }

    fun onProgressLimitChange(limit: String) {
        val digitsOnly = limit.filter { it.isDigit() }
        _uiState.update {
            it.copy(
                progressLimitInput = digitsOnly,
                progressLimitError = null
            )
        }
    }

    fun openCategorySelection() {
        _uiState.update { state ->
            state.copy(
                subScreen = AdminDetailSubScreen.SELECT_CATEGORY,
                tempSelectedCategory = state.selectedCategory
            )
        }
    }

    fun onTempCategorySelect(categoryName: String) {
        _uiState.update { it.copy(tempSelectedCategory = categoryName) }
    }

    fun confirmCategorySelection() {
        _uiState.update { state ->
            val chosen = state.tempSelectedCategory
            val isPrepared = state.preparedNewCategory != null &&
                chosen.equals(state.preparedNewCategory.name, ignoreCase = true) &&
                state.availableCategories.none { it.name.equals(chosen, ignoreCase = true) }

            state.copy(
                selectedCategory = chosen,
                isNewCategorySelected = isPrepared,
                progressLimitError = null,
                subScreen = AdminDetailSubScreen.DETAIL
            )
        }
    }

    fun openCreateCategory() {
        _uiState.update { state ->
            val app = state.application
            val prepared = state.preparedNewCategory
            val initialName = when {
                prepared != null && prepared.name.isNotBlank() -> prepared.name
                app?.proposedNewCategoryName?.isNotBlank() == true -> app.proposedNewCategoryName
                else -> ""
            }
            val initialStatuses = prepared?.statuses ?: app?.proposedCategoryStatuses ?: emptyList()
            val initialHasProgress = prepared?.hasProgress ?: app?.proposedCategoryHasProgress ?: false
            val initialUnit = prepared?.progressUnit ?: app?.proposedCategoryProgressUnit ?: ""

            state.copy(
                subScreen = AdminDetailSubScreen.CREATE_CATEGORY,
                draftCategoryTitle = initialName,
                draftCategoryTitleError = null,
                draftCategoryTitleHelper = null,
                draftStatuses = initialStatuses,
                newStatusInput = "",
                draftHasProgress = initialHasProgress,
                draftProgressUnit = initialUnit,
                draftProgressUnitError = null,
                showCreateCategoryValidationBanner = false
            )
        }
    }

    fun onDraftCategoryTitleChange(title: String) {
        _uiState.update { state ->
            val validation = validateCategoryTitle(title, state.availableCategories, showEmptyError = false)
            state.copy(
                draftCategoryTitle = title,
                draftCategoryTitleError = validation.first,
                draftCategoryTitleHelper = validation.second,
                showCreateCategoryValidationBanner = false
            )
        }
    }

    fun onNewStatusInputChange(value: String) {
        _uiState.update { it.copy(newStatusInput = value) }
    }

    fun addDraftStatus() {
        _uiState.update { state ->
            val trimmed = state.newStatusInput.trim()
            if (trimmed.isEmpty() || state.draftStatuses.any { it.equals(trimmed, ignoreCase = true) }) {
                state.copy(newStatusInput = "")
            } else {
                state.copy(
                    draftStatuses = state.draftStatuses + trimmed,
                    newStatusInput = ""
                )
            }
        }
    }

    fun removeDraftStatus(status: String) {
        _uiState.update { state ->
            state.copy(draftStatuses = state.draftStatuses.filterNot { it == status })
        }
    }

    fun onDraftHasProgressChange(hasProgress: Boolean) {
        _uiState.update {
            it.copy(
                draftHasProgress = hasProgress,
                draftProgressUnitError = null
            )
        }
    }

    fun onDraftProgressUnitChange(unit: String) {
        _uiState.update {
            it.copy(
                draftProgressUnit = unit,
                draftProgressUnitError = null
            )
        }
    }

    private fun validateCategoryTitle(
        title: String,
        existingCategories: List<Category>,
        showEmptyError: Boolean
    ): Pair<String?, String?> {
        val trimmed = title.trim()
        return when {
            trimmed.isEmpty() -> {
                if (showEmptyError) "Введите название раздела" to null else null to null
            }
            trimmed.length > 100 -> {
                "Название раздела не должно превышать 100 символов" to null
            }
            existingCategories.any { it.name.trim().equals(trimmed, ignoreCase = true) } -> {
                "Раздел с таким названием уже существует" to "Пробелы по краям и регистр не учитываются при сравнении. Введённые данные сохраняются."
            }
            else -> null to null
        }
    }

    fun confirmCreateCategory() {
        val state = _uiState.value
        val (titleError, titleHelper) = validateCategoryTitle(
            title = state.draftCategoryTitle,
            existingCategories = state.availableCategories,
            showEmptyError = true
        )
        val unitError = if (state.draftHasProgress && state.draftProgressUnit.trim().isEmpty()) {
            "Укажите единицу измерения прогресса"
        } else {
            null
        }

        if (titleError != null || unitError != null) {
            _uiState.update {
                it.copy(
                    draftCategoryTitleError = titleError,
                    draftCategoryTitleHelper = titleHelper,
                    draftProgressUnitError = unitError,
                    showCreateCategoryValidationBanner = true
                )
            }
            return
        }

        val cleanName = state.draftCategoryTitle.trim()
        val cleanUnit = if (state.draftHasProgress) state.draftProgressUnit.trim() else null
        val prepared = PreparedCategory(
            name = cleanName,
            statuses = state.draftStatuses,
            hasProgress = state.draftHasProgress,
            progressUnit = cleanUnit
        )

        _uiState.update {
            it.copy(
                preparedNewCategory = prepared,
                selectedCategory = cleanName,
                isNewCategorySelected = true,
                progressLimitError = null,
                showCreateCategoryValidationBanner = false,
                subScreen = AdminDetailSubScreen.DETAIL
            )
        }
    }

    fun navigateBackToDetail() {
        _uiState.update {
            it.copy(
                subScreen = AdminDetailSubScreen.DETAIL,
                isRejectServerError = false,
                rejectionReasonError = null
            )
        }
    }

    fun approveApplication() {
        val state = _uiState.value
        val app = state.application ?: return

        if (state.isNewCategorySelected) {
            val prepared = state.preparedNewCategory
            val (titleErr, _) = validateCategoryTitle(
                title = prepared?.name.orEmpty(),
                existingCategories = state.availableCategories,
                showEmptyError = true
            )
            val unitErr = if (prepared?.hasProgress == true && prepared.progressUnit.isNullOrBlank()) {
                "Укажите единицу измерения прогресса"
            } else {
                null
            }
            if (prepared == null || titleErr != null || unitErr != null) {
                openCreateCategory()
                _uiState.update {
                    it.copy(
                        draftCategoryTitleError = titleErr,
                        draftProgressUnitError = unitErr,
                        showCreateCategoryValidationBanner = true
                    )
                }
                return
            }
        }

        val limitValue = if (state.currentCategoryHasProgress) {
            val parsed = state.progressLimitInput.trim().toIntOrNull()
            if (parsed == null || parsed <= 0) {
                _uiState.update {
                    it.copy(progressLimitError = "Укажите предел прогресса (целое число больше 0)")
                }
                return
            }
            parsed
        } else {
            null
        }

        viewModelScope.launch {
            val token = TokenManager.authHeader
            val selectedCatDto = state.availableCategories.find { it.name.equals(state.selectedCategory, ignoreCase = true) }
            val resolvedCategoryName = if (state.isNewCategorySelected) state.preparedNewCategory?.name else state.selectedCategory
            val resolvedCategoryId = if (!state.isNewCategorySelected) selectedCatDto?.id else null

            if (token != null) {
                try {
                    val res = NetworkClient.moderationServiceApi.decideCatalogSubmission(
                        submissionId = app.id,
                        body = DecisionRequestDto(
                            action = "approve",
                            resolvedCategoryId = resolvedCategoryId,
                            resolvedCategoryName = if (resolvedCategoryId == null) resolvedCategoryName else null
                        ),
                        userBearerHeader = token
                    )

                    if (res.isSuccessful) {
                        val body = res.body()
                        val currentDate = SimpleDateFormat("dd.MM.yyyy, HH:mm", Locale.getDefault()).format(Date())
                        val finalCat = resolvedCategoryName ?: state.selectedCategory
                        val resultDesc = if (state.isNewCategorySelected) {
                            "Создан раздел «$finalCat». Объект добавлен в этот раздел."
                        } else {
                            "Выбранный раздел: $finalCat. Объект добавлен в каталог."
                        }
                        val updatedApp = app.copy(
                            status = ApplicationStatus.APPROVED,
                            finalCategory = finalCat,
                            reviewDate = currentDate,
                            resultDescription = resultDesc,
                            objectId = body?.resultObjectId?.toString()
                        )

                        _uiState.update {
                            it.copy(
                                application = updatedApp,
                                isJustApproved = true,
                                isAddObjectError = false,
                                isCreateCategoryError = false,
                                isStatusConflict = false,
                                progressLimitError = null
                            )
                        }
                        return@launch
                    }
                } catch (e: Exception) {
                    // Ignore
                }
            }

            _uiState.update {
                it.copy(isAddObjectError = true)
            }
        }
    }

    fun openRejectForm() {
        _uiState.update {
            it.copy(
                subScreen = AdminDetailSubScreen.REJECT_FORM,
                rejectionReasonError = null,
                isRejectServerError = false
            )
        }
    }

    fun onRejectionReasonChange(reason: String) {
        val error = if (reason.length > 1000) {
            "Причина отклонения не должна превышать 1000 символов"
        } else {
            null
        }
        _uiState.update {
            it.copy(
                rejectionReasonInput = reason,
                rejectionReasonError = error
            )
        }
    }

    fun confirmRejection() {
        val state = _uiState.value
        val app = state.application ?: return

        if (state.rejectionReasonInput.length > 1000) {
            _uiState.update {
                it.copy(rejectionReasonError = "Причина отклонения не должна превышать 1000 символов")
            }
            return
        }

        val cleanReason = state.rejectionReasonInput.trim().ifBlank { null }

        viewModelScope.launch {
            val token = TokenManager.authHeader
            if (token != null) {
                try {
                    val res = NetworkClient.moderationServiceApi.decideCatalogSubmission(
                        submissionId = app.id,
                        body = DecisionRequestDto(
                            action = "reject",
                            reason = cleanReason
                        ),
                        userBearerHeader = token
                    )

                    if (res.isSuccessful) {
                        val currentDate = SimpleDateFormat("dd.MM.yyyy, HH:mm", Locale.getDefault()).format(Date())
                        val updatedApp = app.copy(
                            status = ApplicationStatus.REJECTED,
                            rejectionReason = cleanReason,
                            reviewDate = currentDate
                        )

                        _uiState.update {
                            it.copy(
                                application = updatedApp,
                                isJustRejected = true,
                                isRejectServerError = false,
                                isStatusConflict = false,
                                subScreen = AdminDetailSubScreen.DETAIL
                            )
                        }
                        return@launch
                    }
                } catch (e: Exception) {
                    // Ignore
                }
            }

            _uiState.update {
                it.copy(isRejectServerError = true)
            }
        }
    }
}
