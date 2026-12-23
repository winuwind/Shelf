package ru.shelf.client.android.ui.viewModels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.shelf.client.android.data.ApplicationStatus
import ru.shelf.client.android.data.CatalogObject
import ru.shelf.client.android.data.Category
import ru.shelf.client.android.network.NetworkClient
import ru.shelf.client.android.network.TokenManager
import ru.shelf.client.android.network.moderation.DecisionRequestDto
import ru.shelf.client.android.ui.screens.objects.ApplicationDetail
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

class AdminApplicationDetailViewModel : ViewModel() { //TODO: неясно что с API
    private val _uiState = MutableStateFlow(AdminApplicationDetailUiState())
    val uiState: StateFlow<AdminApplicationDetailUiState> = _uiState.asStateFlow()

    fun loadApplication(id: String) {
        viewModelScope.launch {
            try {
                val token = TokenManager.authHeader
                if(token != null) {
                    val resCat = NetworkClient.catalogServiceApi.getCategories()
                    val categories = if (resCat.isSuccessful && resCat.body() != null) {
                        val catDto = resCat.body()
                        catDto!!.items.map { dto ->
                            Category(
                                id = dto.id,
                                name = dto.name,
                                listAvailableStatus = dto.capabilities?.allowedStatuses
                                    ?: emptyList()
                            )
                        }
                    } else {
                        emptyList()
                    }
                    val resApp = NetworkClient.moderationServiceApi.
                }

                val categories = mockCategory.toList()
                if (app == null) {
                    _uiState.update {
                        AdminApplicationDetailUiState(
                            applicationId = id,
                            application = null,
                            isNotFound = true,
                            availableCategories = categories
                        )
                    }
                    return
                }

                val isExistingCategory =
                    categories.any { it.name.equals(app.proposedCategory, ignoreCase = true) }
                val proposesNewCategory = app.hasNewCategoryProposal ||
                        app.proposedCategory == "Другой раздел" ||
                        !isExistingCategory

                val prepared =
                    if (proposesNewCategory && !app.isNewCategoryCreated && app.status == ApplicationStatus.MODERATION) {
                        val proposedName = app.proposedNewCategoryName?.trim().orEmpty().ifBlank {
                            if (app.proposedCategory == "Другой раздел") "" else app.proposedCategory
                        }
                        PreparedCategory(
                            name = proposedName,
                            statuses = app.proposedCategoryStatuses,
                            hasProgress = app.proposedCategoryHasProgress,
                            progressUnit = app.proposedCategoryProgressUnit
                        )
                    } else {
                        null
                    }

                val initialSelectedCategory = when {
                    app.finalCategory != null -> app.finalCategory
                    prepared != null && prepared.name.isNotBlank() -> prepared.name
                    else -> app.proposedCategory
                }

                _uiState.update {
                    AdminApplicationDetailUiState(
                        applicationId = id,
                        application = app,
                        isNotFound = false,
                        subScreen = AdminDetailSubScreen.DETAIL,
                        availableCategories = categories,
                        selectedCategory = initialSelectedCategory,
                        isNewCategorySelected = prepared != null,
                        preparedNewCategory = prepared,
                        tempSelectedCategory = initialSelectedCategory,
                        progressLimitInput = app.proposedObjectProgressLimit?.toString() ?: "",
                        catalogSearchQuery = app.title,
                        catalogSearchResults = filterCatalog(app.title)
                    )
                }
            }
            catch (e: Exception) {
                //
            }
        }
    }

    private fun filterCatalog(query: String): List<CatalogObject> {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return emptyList()
        return mockCatalogObjects.filter {
            it.title.contains(trimmed, ignoreCase = true)
        }
    }

    fun onCatalogSearchQueryChange(query: String) {
        _uiState.update {
            it.copy(
                catalogSearchQuery = query,
                catalogSearchResults = filterCatalog(query)
            )
        }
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

        val latest = mockApplicationsList.find { it.id == app.id }
        if (latest == null) {
            _uiState.update { it.copy(isNotFound = true, application = null, subScreen = AdminDetailSubScreen.DETAIL) }
            return
        }
        if (latest.status != ApplicationStatus.MODERATION) {
            _uiState.update {
                it.copy(
                    application = latest,
                    isStatusConflict = true,
                    isAddObjectError = false,
                    isCreateCategoryError = false
                )
            }
            return
        }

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
            val resolvedCategory = if (state.isNewCategorySelected) state.preparedNewCategory?.name else state.selectedCategory
            if (token != null) {
                try {
                    NetworkClient.moderationServiceApi.decideCatalogSubmission(
                        submissionId = app.id,
                        body = DecisionRequestDto(
                            action = "approve",
                            resolvedCategoryName = resolvedCategory
                        ),
                        userBearerHeader = token
                    )
                } catch (e: Exception) {
                    // Fallback
                }
            }
        }

        var createdNewCategory = false
        val preparedCat = state.preparedNewCategory
        val targetCategory: Category = if (state.isNewCategorySelected && preparedCat != null) {
            val newCat = Category(
                id = (mockCategory.size + 1).toString(),
                name = preparedCat.name,
                listAvailableStatus = preparedCat.statuses,
                isProgressAvailable = preparedCat.hasProgress,
                unitProgress = preparedCat.progressUnit
            )
            mockCategory.add(newCat)
            createdNewCategory = true
            newCat
        } else {
            state.availableCategories.find { it.name.equals(state.selectedCategory, ignoreCase = true) }
                ?: Category(
                    id = (mockCategory.size + 1).toString(),
                    name = state.selectedCategory.ifBlank { app.proposedCategory },
                    listAvailableStatus = emptyList(),
                    isProgressAvailable = false,
                    unitProgress = null
                )
        }

        val newObjectId = (2000..9999).random().toString()
        val newCatalogObject = CatalogObject(
            id = newObjectId,
            category = targetCategory,
            title = app.title,
            description = app.description,
            imageUrl = null,
            rating = null,
            ratingsCount = 0,
            reviewsCount = 0,
            limitProgress = limitValue
        )
        mockCatalogObjects.add(newCatalogObject)

        val dateFormat = SimpleDateFormat("dd.MM.yyyy, HH:mm", Locale.getDefault())
        val currentDate = dateFormat.format(Date())
        val finalCatName = targetCategory.name
        val resultDesc = if (createdNewCategory) {
            "Создан раздел «$finalCatName». Объект добавлен в этот раздел."
        } else {
            "Выбранный раздел: $finalCatName. Объект добавлен в каталог."
        }

        val updatedApp = app.copy(
            status = ApplicationStatus.APPROVED,
            finalCategory = finalCatName,
            isNewCategoryCreated = createdNewCategory,
            proposedObjectProgressLimit = limitValue,
            resultDescription = resultDesc,
            reviewDate = currentDate,
            objectId = newObjectId,
            reviewerName = "Мария Орлова"
        )

        val index = mockApplicationsList.indexOfFirst { it.id == app.id }
        if (index != -1) {
            mockApplicationsList[index] = updatedApp
        }

        _uiState.update {
            it.copy(
                application = updatedApp,
                availableCategories = mockCategory.toList(),
                isJustApproved = true,
                isAddObjectError = false,
                isCreateCategoryError = false,
                isStatusConflict = false,
                progressLimitError = null
            )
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

        val latest = mockApplicationsList.find { it.id == app.id }
        if (latest == null) {
            _uiState.update {
                it.copy(
                    isNotFound = true,
                    application = null,
                    subScreen = AdminDetailSubScreen.DETAIL
                )
            }
            return
        }
        if (latest.status != ApplicationStatus.MODERATION) {
            _uiState.update {
                it.copy(
                    application = latest,
                    isStatusConflict = true,
                    subScreen = AdminDetailSubScreen.DETAIL
                )
            }
            return
        }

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
                    NetworkClient.moderationServiceApi.decideCatalogSubmission(
                        submissionId = app.id,
                        body = DecisionRequestDto(
                            action = "reject",
                            reason = cleanReason
                        ),
                        userBearerHeader = token
                    )
                } catch (e: Exception) {
                    // Fallback
                }
            }
        }

        val dateFormat = SimpleDateFormat("dd.MM.yyyy, HH:mm", Locale.getDefault())
        val currentDate = dateFormat.format(Date())

        val updatedApp = app.copy(
            status = ApplicationStatus.REJECTED,
            rejectionReason = cleanReason,
            reviewDate = currentDate,
            reviewerName = "Мария Орлова"
        )

        val index = mockApplicationsList.indexOfFirst { it.id == app.id }
        if (index != -1) {
            mockApplicationsList[index] = updatedApp
        }

        _uiState.update {
            it.copy(
                application = updatedApp,
                isJustRejected = true,
                isRejectServerError = false,
                isStatusConflict = false,
                subScreen = AdminDetailSubScreen.DETAIL
            )
        }
    }
}
