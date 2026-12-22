package ru.shelf.client.android.ui.screens.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import coil.compose.AsyncImage
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import ru.shelf.client.android.R
import ru.shelf.client.android.data.ApplicationStatus
import ru.shelf.client.android.data.CatalogObject
import ru.shelf.client.android.data.mockApplicationDune
import ru.shelf.client.android.data.mockApplicationGardens
import ru.shelf.client.android.data.mockApplicationPiranesi
import ru.shelf.client.android.data.mockApplicationWings
import ru.shelf.client.android.data.mockCatalogObjects
import ru.shelf.client.android.data.mockCategory
import ru.shelf.client.android.ui.screens.objects.ApplicationDetail
import ru.shelf.client.android.ui.theme.ShelfTheme
import ru.shelf.client.android.ui.viewModels.AdminApplicationDetailUiState
import ru.shelf.client.android.ui.viewModels.AdminApplicationDetailViewModel
import ru.shelf.client.android.ui.viewModels.AdminDetailSubScreen
import ru.shelf.client.android.ui.viewModels.PreparedCategory
import java.util.Locale

private val BgCream = Color(0xFFFFF9F5)
private val TextPrimary = Color(0xFF352A26)
private val TextLabel = Color(0xFF3D2B1F)
private val TextMuted = Color(0xFF84736B)
private val AccentTerracotta = Color(0xFFA6541F)
private val AccentLink = Color(0xFFA54E32)
private val FieldBg = Color(0xFFFFF8F4)
private val FieldBorder = Color(0xFFF5C4A8)
private val FieldPlaceholder = Color(0xFFC49880)
private val CardBorder = Color(0xFFEEDFD6)
private val BannerPeachBg = Color(0xFFFFE8DA)
private val BannerPeachText = Color(0xFF9C6B52)
private val BannerSuccessBg = Color(0xFFEAF5EC)
private val BannerSuccessText = Color(0xFF286542)
private val BannerErrorBg = Color(0xFFFFF0EE)
private val BannerErrorText = Color(0xFFB43D32)

@Composable
fun AdminApplicationDetailScreen(
    applicationId: String = "1042",
    viewModel: AdminApplicationDetailViewModel = viewModel(),
    onBackClick: () -> Unit = {},
    onNavigateToObject: (String) -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsState()

    LaunchedEffect(applicationId) {
        viewModel.loadApplication(applicationId)
    }

    AdminApplicationDetailContent(
        uiState = uiState,
        onBackClick = onBackClick,
        onNavigateToObject = onNavigateToObject,
        onOpenCategorySelection = { viewModel.openCategorySelection() },
        onTempCategorySelect = { viewModel.onTempCategorySelect(it) },
        onConfirmCategorySelection = { viewModel.confirmCategorySelection() },
        onOpenCreateCategory = { viewModel.openCreateCategory() },
        onDraftCategoryTitleChange = { viewModel.onDraftCategoryTitleChange(it) },
        onNewStatusInputChange = { viewModel.onNewStatusInputChange(it) },
        onAddDraftStatus = { viewModel.addDraftStatus() },
        onRemoveDraftStatus = { viewModel.removeDraftStatus(it) },
        onDraftHasProgressChange = { viewModel.onDraftHasProgressChange(it) },
        onDraftProgressUnitChange = { viewModel.onDraftProgressUnitChange(it) },
        onConfirmCreateCategory = { viewModel.confirmCreateCategory() },
        onProgressLimitChange = { viewModel.onProgressLimitChange(it) },
        onCatalogSearchQueryChange = { viewModel.onCatalogSearchQueryChange(it) },
        onApproveClick = { viewModel.approveApplication() },
        onOpenRejectForm = { viewModel.openRejectForm() },
        onRejectionReasonChange = { viewModel.onRejectionReasonChange(it) },
        onConfirmRejection = { viewModel.confirmRejection() },
        onBackToDetail = { viewModel.navigateBackToDetail() }
    )
}

@Composable
fun AdminApplicationDetailContent(
    uiState: AdminApplicationDetailUiState,
    onBackClick: () -> Unit,
    onNavigateToObject: (String) -> Unit,
    onOpenCategorySelection: () -> Unit,
    onTempCategorySelect: (String) -> Unit,
    onConfirmCategorySelection: () -> Unit,
    onOpenCreateCategory: () -> Unit,
    onDraftCategoryTitleChange: (String) -> Unit,
    onNewStatusInputChange: (String) -> Unit,
    onAddDraftStatus: () -> Unit,
    onRemoveDraftStatus: (String) -> Unit,
    onDraftHasProgressChange: (Boolean) -> Unit,
    onDraftProgressUnitChange: (String) -> Unit,
    onConfirmCreateCategory: () -> Unit,
    onProgressLimitChange: (String) -> Unit,
    onCatalogSearchQueryChange: (String) -> Unit,
    onApproveClick: () -> Unit,
    onOpenRejectForm: () -> Unit,
    onRejectionReasonChange: (String) -> Unit,
    onConfirmRejection: () -> Unit,
    onBackToDetail: () -> Unit
) {
    val application = uiState.application
    if (uiState.isNotFound || application == null) {
        AdminApplicationNotFoundView(
            applicationId = uiState.applicationId,
            onBackClick = onBackClick
        )
        return
    }

    when (uiState.subScreen) {
        AdminDetailSubScreen.SELECT_CATEGORY -> {
            AdminSelectCategorySubScreen(
                application = application,
                availableCategoryNames = uiState.availableCategories.map { it.name },
                preparedCategoryName = uiState.preparedNewCategory?.name,
                tempSelectedCategory = uiState.tempSelectedCategory,
                onBackToDetail = onBackToDetail,
                onCategoryClick = onTempCategorySelect,
                onOpenCreateCategory = onOpenCreateCategory,
                onConfirmSelection = onConfirmCategorySelection
            )
        }
        AdminDetailSubScreen.CREATE_CATEGORY -> {
            AdminCreateCategorySubScreen(
                application = application,
                draftCategoryTitle = uiState.draftCategoryTitle,
                draftCategoryTitleError = uiState.draftCategoryTitleError,
                draftCategoryTitleHelper = uiState.draftCategoryTitleHelper,
                draftStatuses = uiState.draftStatuses,
                newStatusInput = uiState.newStatusInput,
                draftHasProgress = uiState.draftHasProgress,
                draftProgressUnit = uiState.draftProgressUnit,
                draftProgressUnitError = uiState.draftProgressUnitError,
                showValidationBanner = uiState.showCreateCategoryValidationBanner,
                onBackToDetail = onBackToDetail,
                onTitleChange = onDraftCategoryTitleChange,
                onNewStatusInputChange = onNewStatusInputChange,
                onAddStatus = onAddDraftStatus,
                onRemoveStatus = onRemoveDraftStatus,
                onHasProgressChange = onDraftHasProgressChange,
                onProgressUnitChange = onDraftProgressUnitChange,
                onConfirmClick = onConfirmCreateCategory
            )
        }
        AdminDetailSubScreen.REJECT_FORM -> {
            AdminRejectFormSubScreen(
                application = application,
                reasonInput = uiState.rejectionReasonInput,
                reasonError = uiState.rejectionReasonError,
                isRejectServerError = uiState.isRejectServerError,
                onBackToDetail = onBackToDetail,
                onReasonChange = onRejectionReasonChange,
                onConfirmRejection = onConfirmRejection
            )
        }
        AdminDetailSubScreen.DETAIL -> {
            AdminMainDetailView(
                uiState = uiState,
                application = application,
                onBackClick = onBackClick,
                onNavigateToObject = onNavigateToObject,
                onOpenCategorySelection = onOpenCategorySelection,
                onOpenCreateCategory = onOpenCreateCategory,
                onProgressLimitChange = onProgressLimitChange,
                onCatalogSearchQueryChange = onCatalogSearchQueryChange,
                onApproveClick = onApproveClick,
                onOpenRejectForm = onOpenRejectForm
            )
        }
    }
}

@Composable
private fun AdminApplicationNotFoundView(
    applicationId: String,
    onBackClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BgCream)
            .padding(horizontal = 24.dp)
    ) {
        Spacer(modifier = Modifier.height(12.dp))
        AdminBackRow(label = "Заявки", onClick = onBackClick)
        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = if (applicationId.isNotBlank()) "Заявка № $applicationId" else "Заявка",
            fontSize = 24.sp,
            fontWeight = FontWeight.SemiBold,
            color = TextPrimary,
            letterSpacing = (-0.5).sp
        )

        Spacer(modifier = Modifier.height(16.dp))

        AdminBannerBox(
            text = "Заявка не найдена",
            bgColor = BannerErrorBg,
            textColor = BannerErrorText
        )

        Spacer(modifier = Modifier.height(20.dp))

        AdminSecondaryButton(
            text = "К списку заявок",
            onClick = onBackClick
        )
    }
}

@Composable
private fun AdminMainDetailView(
    uiState: AdminApplicationDetailUiState,
    application: ApplicationDetail,
    onBackClick: () -> Unit,
    onNavigateToObject: (String) -> Unit,
    onOpenCategorySelection: () -> Unit,
    onOpenCreateCategory: () -> Unit,
    onProgressLimitChange: (String) -> Unit,
    onCatalogSearchQueryChange: (String) -> Unit,
    onApproveClick: () -> Unit,
    onOpenRejectForm: () -> Unit
) {
    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BgCream)
            .verticalScroll(scrollState)
            .padding(horizontal = 24.dp)
    ) {
        Spacer(modifier = Modifier.height(12.dp))
        AdminBackRow(label = "Заявки", onClick = onBackClick)
        Spacer(modifier = Modifier.height(20.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Заявка № ${application.id}",
                fontSize = 24.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextPrimary,
                letterSpacing = (-0.5).sp
            )

            AdminStatusBadge(status = application.status)
        }

        // Top contextual status/error banner
        when {
            uiState.isStatusConflict -> {
                Spacer(modifier = Modifier.height(14.dp))
                AdminBannerBox(
                    text = "Заявка уже рассмотрена",
                    bgColor = BannerErrorBg,
                    textColor = BannerErrorText
                )
            }
            uiState.isAddObjectError -> {
                Spacer(modifier = Modifier.height(14.dp))
                AdminBannerBox(
                    text = "Не удалось добавить объект в каталог. Попробуйте позже",
                    bgColor = BannerErrorBg,
                    textColor = BannerErrorText
                )
            }
            uiState.isCreateCategoryError -> {
                Spacer(modifier = Modifier.height(14.dp))
                AdminBannerBox(
                    text = "Не удалось создать раздел каталога. Попробуйте позже",
                    bgColor = BannerErrorBg,
                    textColor = BannerErrorText
                )
            }
            uiState.isJustApproved -> {
                Spacer(modifier = Modifier.height(14.dp))
                AdminBannerBox(
                    text = "Заявка одобрена. Объект добавлен в каталог",
                    bgColor = BannerSuccessBg,
                    textColor = BannerSuccessText
                )
            }
            uiState.isJustRejected -> {
                Spacer(modifier = Modifier.height(14.dp))
                AdminBannerBox(
                    text = "Заявка отклонена",
                    bgColor = BannerSuccessBg,
                    textColor = BannerSuccessText
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Application Information Card
        AdminApplicationInfoCard(application = application)

        Spacer(modifier = Modifier.height(18.dp))

        if (uiState.isStatusConflict) {
            val conflictDescription = if (application.status == ApplicationStatus.APPROVED) {
                "Решение уже принято другим администратором. Объект № ${application.objectId ?: "—"} создан в разделе «${application.finalCategory ?: application.proposedCategory}». Текущее решение изменить нельзя."
            } else {
                "Решение уже принято другим администратором. Заявка отклонена. Текущее решение изменить нельзя."
            }

            Text(
                text = conflictDescription,
                fontSize = 14.sp,
                color = TextPrimary,
                lineHeight = 20.sp
            )

            Spacer(modifier = Modifier.height(20.dp))

            AdminSecondaryButton(
                text = "К списку заявок",
                onClick = onBackClick
            )
        } else {
            when (application.status) {
                ApplicationStatus.MODERATION -> {
                    AdminModerationControls(
                        uiState = uiState,
                        onOpenCategorySelection = onOpenCategorySelection,
                        onOpenCreateCategory = onOpenCreateCategory,
                        onProgressLimitChange = onProgressLimitChange,
                        onCatalogSearchQueryChange = onCatalogSearchQueryChange,
                        onApproveClick = onApproveClick,
                        onOpenRejectForm = onOpenRejectForm
                    )
                }
                ApplicationStatus.APPROVED -> {
                    AdminApprovedResultSection(
                        application = application,
                        isJustApproved = uiState.isJustApproved,
                        onNavigateToObject = onNavigateToObject
                    )
                }
                ApplicationStatus.REJECTED -> {
                    AdminRejectedResultSection(
                        application = application,
                        isJustRejected = uiState.isJustRejected,
                        onBackClick = onBackClick
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(28.dp))
    }
}

@Composable
private fun AdminApplicationInfoCard(
    application: ApplicationDetail
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.White, shape = RoundedCornerShape(18.dp))
            .border(1.dp, CardBorder, RoundedCornerShape(18.dp))
            .padding(14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = application.title,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextPrimary
            )

            Text(
                text = "Автор: ${application.authorName}",
                fontSize = 14.sp,
                color = TextPrimary
            )

            Text(
                text = "Отправлена ${application.sendDate}",
                fontSize = 12.sp,
                color = TextMuted
            )

            Text(
                text = "Предложенный раздел: ${application.proposedCategory}",
                fontSize = 14.sp,
                color = TextPrimary
            )

            if (application.hasNewCategoryProposal && !application.proposedNewCategoryName.isNullOrBlank()) {
                Text(
                    text = "Название нового раздела: ${application.proposedNewCategoryName}",
                    fontSize = 14.sp,
                    color = TextPrimary
                )
            }

            if (application.status != ApplicationStatus.MODERATION && application.proposedObjectProgressLimit != null) {
                val unitSuffix = application.proposedCategoryProgressUnit?.let { " $it" } ?: ""
                Text(
                    text = "Предел прогресса: ${application.proposedObjectProgressLimit}$unitSuffix",
                    fontSize = 14.sp,
                    color = TextPrimary
                )
            }

            Text(
                text = application.description,
                fontSize = 14.sp,
                color = TextPrimary,
                lineHeight = 20.sp
            )

            if (application.fileName != null) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(top = 4.dp)
                ) {
                    Text(
                        text = "Изображение объекта",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = TextPrimary
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color.White, shape = RoundedCornerShape(12.dp))
                            .border(1.dp, CardBorder, RoundedCornerShape(12.dp))
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AsyncImage(
                            model = application.fileName,
                            contentDescription = application.fileName,
                            placeholder = painterResource(id = R.drawable.standard_object_cover),
                            error = painterResource(id = R.drawable.standard_object_cover),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(width = 70.dp, height = 92.dp)
                                .clip(RoundedCornerShape(8.dp))
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = application.fileName,
                                fontSize = 14.sp,
                                color = TextPrimary
                            )
                            Text(
                                text = "Приложено к заявке",
                                fontSize = 12.sp,
                                color = TextMuted
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminModerationControls(
    uiState: AdminApplicationDetailUiState,
    onOpenCategorySelection: () -> Unit,
    onOpenCreateCategory: () -> Unit,
    onProgressLimitChange: (String) -> Unit,
    onCatalogSearchQueryChange: (String) -> Unit,
    onApproveClick: () -> Unit,
    onOpenRejectForm: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        // Final category selector
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Окончательный раздел",
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = TextLabel
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .background(FieldBg, shape = RoundedCornerShape(12.dp))
                    .border(1.dp, FieldBorder, RoundedCornerShape(12.dp))
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onOpenCategorySelection() }
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = uiState.selectedCategory.ifBlank { "Выберите раздел" },
                    fontSize = 16.sp,
                    color = if (uiState.selectedCategory.isBlank()) FieldPlaceholder else TextLabel
                )
                Icon(
                    painter = painterResource(id = R.drawable.right_arrow),
                    contentDescription = "Выбрать раздел",
                    tint = Color.Unspecified
                )
            }
        }

        if (uiState.isNewCategorySelected) {
            AdminBannerBox(
                text = "Раздел ещё не создан. Он будет создан только при успешном одобрении заявки.",
                bgColor = BannerPeachBg,
                textColor = BannerPeachText
            )
        }

        // Create category entry row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .background(Color.White, shape = RoundedCornerShape(12.dp))
                .border(1.dp, CardBorder, RoundedCornerShape(12.dp))
                .clip(RoundedCornerShape(12.dp))
                .clickable { onOpenCreateCategory() }
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Создать раздел каталога",
                fontSize = 14.sp,
                fontWeight = FontWeight.Normal,
                color = TextPrimary
            )
            Icon(
                painter = painterResource(id = R.drawable.right_arrow),
                contentDescription = "Создать раздел",
                tint = Color.Unspecified
            )
        }

        // Additional field required by user: Progress limit if selected or proposed new category has progress
        if (uiState.currentCategoryHasProgress) {
            val unitLabel = uiState.currentProgressUnit?.takeIf { it.isNotBlank() }
            val borderColor = if (uiState.progressLimitError != null) BannerErrorText else FieldBorder

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(color = TextLabel)) {
                            append(
                                if (unitLabel != null) "Предел прогресса ($unitLabel)" else "Предел прогресса"
                            )
                        }
                        withStyle(SpanStyle(color = BannerErrorText)) {
                            append(" *")
                        }
                    },
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .background(FieldBg, shape = RoundedCornerShape(12.dp))
                        .border(1.dp, borderColor, RoundedCornerShape(12.dp))
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    BasicTextField(
                        value = uiState.progressLimitInput,
                        onValueChange = onProgressLimitChange,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                        textStyle = TextStyle(
                            fontSize = 16.sp,
                            color = TextLabel
                        ),
                        cursorBrush = SolidColor(AccentTerracotta),
                        decorationBox = { innerTextField ->
                            if (uiState.progressLimitInput.isEmpty()) {
                                Text(
                                    text = "Введите число (например, 350)",
                                    fontSize = 16.sp,
                                    color = FieldPlaceholder
                                )
                            }
                            innerTextField()
                        }
                    )

                    if (unitLabel != null) {
                        Text(
                            text = unitLabel,
                            fontSize = 14.sp,
                            color = TextMuted,
                            modifier = Modifier.padding(start = 8.dp)
                        )
                    }
                }

                if (uiState.progressLimitError != null) {
                    Text(
                        text = uiState.progressLimitError,
                        fontSize = 12.sp,
                        color = BannerErrorText
                    )
                } else {
                    Text(
                        text = "Для выбранного раздела с доступным прогрессом укажите предел для этого объекта.",
                        fontSize = 12.sp,
                        color = TextMuted,
                        lineHeight = 16.sp
                    )
                }
            }
        }

        // Catalog Search
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Поиск в общем каталоге",
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = TextLabel
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .background(FieldBg, shape = RoundedCornerShape(12.dp))
                    .border(1.dp, FieldBorder, RoundedCornerShape(12.dp))
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.search),
                    contentDescription = "Поиск",
                    tint = Color.Unspecified,
                    modifier = Modifier.size(20.dp)
                )

                BasicTextField(
                    value = uiState.catalogSearchQuery,
                    onValueChange = onCatalogSearchQueryChange,
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    textStyle = TextStyle(
                        fontSize = 16.sp,
                        color = TextLabel
                    ),
                    cursorBrush = SolidColor(AccentTerracotta),
                    decorationBox = { innerTextField ->
                        if (uiState.catalogSearchQuery.isEmpty()) {
                            Text(
                                text = "Поиск по названию объекта",
                                fontSize = 16.sp,
                                color = FieldPlaceholder
                            )
                        }
                        innerTextField()
                    }
                )

                if (uiState.catalogSearchQuery.isNotEmpty()) {
                    Icon(
                        painter = painterResource(id = R.drawable.cancel),
                        contentDescription = "Очистить поиск",
                        tint = Color.Unspecified,
                        modifier = Modifier
                            .size(18.dp)
                            .clickable { onCatalogSearchQueryChange("") }
                    )
                }
            }
        }

        // Catalog Matches & Duplicate Warning (680:3749)
        if (uiState.catalogSearchResults.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                uiState.catalogSearchResults.forEach { catalogObj ->
                    CatalogMatchCard(catalogObject = catalogObj)
                }

                val firstMatch = uiState.catalogSearchResults.first()
                AdminBannerBox(
                    text = "Найдено совпадение: «${firstMatch.title}», ${firstMatch.category.name}. Если это тот же объект, отклоните заявку — не создавайте дубликат.",
                    bgColor = BannerPeachBg,
                    textColor = BannerPeachText
                )
            }
        }

        if (uiState.isCreateCategoryError) {
            Text(
                text = "Раздел и объект не созданы. Заявка остаётся на модерации.",
                fontSize = 14.sp,
                color = TextMuted,
                lineHeight = 20.sp
            )
        }

        Spacer(modifier = Modifier.height(4.dp))

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            AdminPrimaryButton(
                text = "Одобрить",
                onClick = onApproveClick
            )
            AdminSecondaryButton(
                text = "Отклонить",
                onClick = onOpenRejectForm
            )
        }
    }
}

@Composable
private fun CatalogMatchCard(catalogObject: CatalogObject) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.White, shape = RoundedCornerShape(18.dp))
            .border(1.dp, CardBorder, RoundedCornerShape(18.dp))
            .padding(14.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AsyncImage(
            model = catalogObject.imageUrl,
            contentDescription = catalogObject.title,
            placeholder = painterResource(id = R.drawable.standard_object_cover),
            error = painterResource(id = R.drawable.standard_object_cover),
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(width = 58.dp, height = 80.dp)
                .clip(RoundedCornerShape(8.dp))
        )

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = catalogObject.category.name.uppercase(),
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = AccentLink,
                letterSpacing = 0.5.sp
            )
            Text(
                text = catalogObject.title,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextPrimary
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.object_rating),
                    contentDescription = null,
                    tint = Color.Unspecified,
                    modifier = Modifier.size(16.dp)
                )
                val ratingText = if (catalogObject.rating != null) {
                    "${String.format(Locale.forLanguageTag("ru"), "%.1f", catalogObject.rating)} Полка"
                } else {
                    "Нет оценок"
                }
                Text(
                    text = ratingText,
                    fontSize = 13.sp,
                    color = TextPrimary
                )
            }
        }
    }
}

@Composable
private fun AdminApprovedResultSection(
    application: ApplicationDetail,
    isJustApproved: Boolean,
    onNavigateToObject: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.White, shape = RoundedCornerShape(18.dp))
                .border(1.dp, CardBorder, RoundedCornerShape(18.dp))
                .padding(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Результат рассмотрения",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary
                )

                val categoryName = application.finalCategory ?: application.proposedCategory

                if (isJustApproved) {
                    val summaryLine = if (application.isNewCategoryCreated) {
                        "Создан раздел «$categoryName». Объект добавлен в этот раздел."
                    } else {
                        "Выбранный раздел: $categoryName. Объект добавлен в каталог."
                    }
                    Text(
                        text = summaryLine,
                        fontSize = 14.sp,
                        color = TextPrimary,
                        lineHeight = 20.sp
                    )
                    Text(
                        text = "ID объекта: ${application.objectId ?: "—"} сохранён в заявке № ${application.id}",
                        fontSize = 14.sp,
                        color = TextPrimary
                    )
                    val meta = listOfNotNull(application.reviewDate, application.reviewerName)
                        .filter { it.isNotBlank() }
                        .joinToString(" ")
                    if (meta.isNotBlank()) {
                        Text(
                            text = meta,
                            fontSize = 12.sp,
                            color = TextMuted
                        )
                    }
                } else {
                    Text(
                        text = "Выбранный раздел: $categoryName",
                        fontSize = 14.sp,
                        color = TextPrimary
                    )
                    Text(
                        text = "Идентификатор созданного объекта: ${application.objectId ?: "—"}",
                        fontSize = 14.sp,
                        color = TextPrimary
                    )
                    Text(
                        text = "Объект добавлен в каталог ${application.reviewDate ?: ""}.",
                        fontSize = 14.sp,
                        color = TextPrimary,
                        lineHeight = 20.sp
                    )
                    Text(
                        text = "Рассмотрение завершено. Повторное решение недоступно.",
                        fontSize = 12.sp,
                        color = TextMuted
                    )
                }
            }
        }

        AdminPrimaryButton(
            text = "Перейти к объекту в каталоге",
            onClick = { application.objectId?.let(onNavigateToObject) }
        )

        if (isJustApproved) {
            Text(
                text = "Рассмотрение завершено. Повторное решение недоступно.",
                fontSize = 12.sp,
                color = TextMuted
            )
        }
    }
}

@Composable
private fun AdminRejectedResultSection(
    application: ApplicationDetail,
    isJustRejected: Boolean,
    onBackClick: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text(
            text = "Причина отклонения",
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            color = TextPrimary
        )

        AdminBannerBox(
            text = application.rejectionReason?.takeIf { it.isNotBlank() }
                ?: "Заявка отклонена без указания причины.",
            bgColor = BannerErrorBg,
            textColor = BannerErrorText
        )

        if (isJustRejected) {
            val datePrefix = application.reviewDate?.takeIf { it.isNotBlank() }?.let { "$it " } ?: ""
            Text(
                text = "${datePrefix}Новый объект и новый раздел не созданы. Повторное рассмотрение недоступно.",
                fontSize = 12.sp,
                color = TextMuted,
                lineHeight = 18.sp
            )

            Spacer(modifier = Modifier.height(6.dp))

            AdminSecondaryButton(
                text = "К списку заявок",
                onClick = onBackClick
            )
        } else {
            val datePart = application.reviewDate?.takeIf { it.isNotBlank() } ?: ""
            Text(
                text = "Рассмотрена $datePart. Объект не создан. Повторное рассмотрение недоступно.",
                fontSize = 12.sp,
                color = TextMuted,
                lineHeight = 18.sp
            )
        }
    }
}

@Composable
private fun AdminSelectCategorySubScreen(
    application: ApplicationDetail,
    availableCategoryNames: List<String>,
    preparedCategoryName: String?,
    tempSelectedCategory: String,
    onBackToDetail: () -> Unit,
    onCategoryClick: (String) -> Unit,
    onOpenCreateCategory: () -> Unit,
    onConfirmSelection: () -> Unit
) {
    val scrollState = rememberScrollState()
    val allOptions = buildList {
        addAll(availableCategoryNames)
        if (!preparedCategoryName.isNullOrBlank() &&
            none { it.equals(preparedCategoryName, ignoreCase = true) }
        ) {
            add(preparedCategoryName)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BgCream)
            .verticalScroll(scrollState)
            .padding(horizontal = 24.dp)
    ) {
        Spacer(modifier = Modifier.height(12.dp))
        AdminBackRow(label = "Заявка № ${application.id}", onClick = onBackToDetail)
        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = "Окончательный раздел",
            fontSize = 24.sp,
            fontWeight = FontWeight.SemiBold,
            color = TextPrimary,
            letterSpacing = (-0.5).sp
        )

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = application.title,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = TextPrimary
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = "Раздел, указанный пользователем: ${application.proposedCategory}",
            fontSize = 14.sp,
            color = TextPrimary
        )

        Spacer(modifier = Modifier.height(18.dp))

        Text(
            text = "Раздел, выбранный администратором",
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = TextLabel
        )

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .background(FieldBg, shape = RoundedCornerShape(12.dp))
                .border(1.dp, FieldBorder, RoundedCornerShape(12.dp))
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = tempSelectedCategory.ifBlank { "Не выбран" },
                fontSize = 16.sp,
                color = if (tempSelectedCategory.isBlank()) FieldPlaceholder else TextLabel
            )
            Icon(
                painter = painterResource(id = R.drawable.down_arrow),
                contentDescription = null,
                tint = Color.Unspecified
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            allOptions.forEach { categoryName ->
                val isSelected = categoryName.equals(tempSelectedCategory, ignoreCase = true)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .background(
                            color = if (isSelected) BannerPeachBg else Color.White,
                            shape = RoundedCornerShape(12.dp)
                        )
                        .border(1.dp, CardBorder, RoundedCornerShape(12.dp))
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onCategoryClick(categoryName) }
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = categoryName,
                        fontSize = 14.sp,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (isSelected) AccentTerracotta else TextPrimary
                    )
                    Icon(
                        painter = painterResource(
                            id = if (isSelected) R.drawable.check else R.drawable.right_arrow
                        ),
                        contentDescription = null,
                        tint = Color.Unspecified
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .background(Color.White, shape = RoundedCornerShape(12.dp))
                    .border(1.dp, CardBorder, RoundedCornerShape(12.dp))
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onOpenCreateCategory() }
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Создать раздел каталога",
                    fontSize = 14.sp,
                    color = TextPrimary
                )
                Icon(
                    painter = painterResource(id = R.drawable.right_arrow),
                    contentDescription = null,
                    tint = Color.Unspecified
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Text(
            text = "При одобрении объект будет создан в разделе «${tempSelectedCategory.ifBlank { application.proposedCategory }}».",
            fontSize = 12.sp,
            color = TextMuted,
            lineHeight = 16.sp
        )

        Spacer(modifier = Modifier.height(20.dp))

        AdminPrimaryButton(
            text = "Подтвердить выбор",
            onClick = onConfirmSelection
        )

        Spacer(modifier = Modifier.height(28.dp))
    }
}

@Composable
private fun AdminCreateCategorySubScreen(
    application: ApplicationDetail,
    draftCategoryTitle: String,
    draftCategoryTitleError: String?,
    draftCategoryTitleHelper: String?,
    draftStatuses: List<String>,
    newStatusInput: String,
    draftHasProgress: Boolean,
    draftProgressUnit: String,
    draftProgressUnitError: String?,
    showValidationBanner: Boolean,
    onBackToDetail: () -> Unit,
    onTitleChange: (String) -> Unit,
    onNewStatusInputChange: (String) -> Unit,
    onAddStatus: () -> Unit,
    onRemoveStatus: (String) -> Unit,
    onHasProgressChange: (Boolean) -> Unit,
    onProgressUnitChange: (String) -> Unit,
    onConfirmClick: () -> Unit
) {
    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BgCream)
            .verticalScroll(scrollState)
            .padding(horizontal = 24.dp)
    ) {
        Spacer(modifier = Modifier.height(12.dp))
        AdminBackRow(label = "Заявка № ${application.id}", onClick = onBackToDetail)
        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = "Создать раздел каталога",
            fontSize = 24.sp,
            fontWeight = FontWeight.SemiBold,
            color = TextPrimary,
            letterSpacing = (-0.5).sp
        )

        Spacer(modifier = Modifier.height(12.dp))

        val subtitleText = if (application.hasNewCategoryProposal || !application.proposedNewCategoryName.isNullOrBlank()) {
            val proposedName = application.proposedNewCategoryName ?: application.proposedCategory
            "Для объекта «${application.title}» пользователь предложил раздел «$proposedName»."
        } else {
            "Для объекта «${application.title}» будет подготовлен новый раздел каталога."
        }

        Text(
            text = subtitleText,
            fontSize = 14.sp,
            color = TextPrimary,
            lineHeight = 20.sp
        )

        if (showValidationBanner) {
            Spacer(modifier = Modifier.height(16.dp))
            AdminBannerBox(
                text = "Раздел ещё не создан. Исправьте значение перед подтверждением.",
                bgColor = BannerPeachBg,
                textColor = BannerPeachText
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Category title field (680:3881 & 680:4357)
        val trimmedLen = draftCategoryTitle.trim().length
        val titleHasError = draftCategoryTitleError != null || trimmedLen > 100
        AdminInputField(
            title = "Название раздела",
            isRequired = true,
            value = draftCategoryTitle,
            onValueChange = onTitleChange,
            placeholder = "Введите название раздела",
            maxLength = 100,
            currentLength = trimmedLen,
            hasError = titleHasError,
            errorMessage = draftCategoryTitleError,
            helperText = draftCategoryTitleHelper ?: "От 1 до 100 символов без пробелов по краям"
        )

        Spacer(modifier = Modifier.height(20.dp))

        // User requirement: Editable list of available statuses proposed by user (may be empty)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Доступные статусы раздела",
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = TextLabel
            )

            Text(
                text = "Список статусов, предложенный пользователем (может быть пустым). Вы можете добавить или удалить статусы.",
                fontSize = 12.sp,
                color = TextMuted,
                lineHeight = 16.sp
            )

            if (draftStatuses.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(FieldBg, shape = RoundedCornerShape(12.dp))
                        .border(1.dp, CardBorder, RoundedCornerShape(12.dp))
                        .padding(14.dp)
                ) {
                    Text(
                        text = "Список статусов пуст",
                        fontSize = 14.sp,
                        color = TextMuted
                    )
                }
            } else {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    draftStatuses.forEach { statusItem ->
                        Row(
                            modifier = Modifier
                                .background(BannerPeachBg, shape = RoundedCornerShape(10.dp))
                                .border(1.dp, FieldBorder, RoundedCornerShape(10.dp))
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = statusItem,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = TextPrimary
                            )
                            Icon(
                                painter = painterResource(id = R.drawable.cancel),
                                contentDescription = "Удалить статус $statusItem",
                                tint = Color.Unspecified,
                                modifier = Modifier
                                    .size(14.dp)
                                    .clickable { onRemoveStatus(statusItem) }
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .background(FieldBg, shape = RoundedCornerShape(12.dp))
                        .border(1.dp, FieldBorder, RoundedCornerShape(12.dp))
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    BasicTextField(
                        value = newStatusInput,
                        onValueChange = onNewStatusInputChange,
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        textStyle = TextStyle(fontSize = 14.sp, color = TextLabel),
                        cursorBrush = SolidColor(AccentTerracotta),
                        decorationBox = { innerTextField ->
                            if (newStatusInput.isEmpty()) {
                                Text(
                                    text = "Новый статус",
                                    fontSize = 14.sp,
                                    color = FieldPlaceholder
                                )
                            }
                            innerTextField()
                        }
                    )
                }

                Row(
                    modifier = Modifier
                        .height(48.dp)
                        .background(BannerPeachBg, shape = RoundedCornerShape(12.dp))
                        .border(1.dp, FieldBorder, RoundedCornerShape(12.dp))
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onAddStatus() }
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.plus),
                        contentDescription = "Добавить статус",
                        tint = Color.Unspecified,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Добавить",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = AccentLink
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // User requirement: Boolean flag for whether progress is available
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(FieldBg, shape = RoundedCornerShape(12.dp))
                .border(1.dp, FieldBorder, RoundedCornerShape(12.dp))
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 12.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "Доступен прогресс",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = TextLabel
                )
                Text(
                    text = "Разрешить отслеживание прогресса для объектов этого раздела",
                    fontSize = 12.sp,
                    color = TextMuted,
                    lineHeight = 16.sp
                )
            }

            Switch(
                checked = draftHasProgress,
                onCheckedChange = onHasProgressChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = AccentTerracotta,
                    uncheckedThumbColor = AccentLink,
                    uncheckedTrackColor = BannerPeachBg,
                    uncheckedBorderColor = FieldBorder
                )
            )
        }

        // User requirement: Progress unit field if progress is available
        if (draftHasProgress) {
            Spacer(modifier = Modifier.height(16.dp))

            AdminInputField(
                title = "Единица измерения прогресса",
                isRequired = true,
                value = draftProgressUnit,
                onValueChange = onProgressUnitChange,
                placeholder = "Например: стр., мин., частей",
                maxLength = 30,
                currentLength = draftProgressUnit.length,
                hasError = draftProgressUnitError != null,
                errorMessage = draftProgressUnitError,
                helperText = "Например, для книг — «стр.», для фильмов — «мин.»"
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        AdminBannerBox(
            text = "Новый раздел будет создан исключительно при успешном одобрении заявки.",
            bgColor = BannerPeachBg,
            textColor = BannerPeachText
        )

        Spacer(modifier = Modifier.height(20.dp))

        AdminPrimaryButton(
            text = "Подтвердить",
            onClick = onConfirmClick
        )

        Spacer(modifier = Modifier.height(12.dp))

        AdminSecondaryButton(
            text = "Отмена",
            onClick = onBackToDetail
        )

        Spacer(modifier = Modifier.height(28.dp))
    }
}

@Composable
private fun AdminRejectFormSubScreen(
    application: ApplicationDetail,
    reasonInput: String,
    reasonError: String?,
    isRejectServerError: Boolean,
    onBackToDetail: () -> Unit,
    onReasonChange: (String) -> Unit,
    onConfirmRejection: () -> Unit
) {
    val scrollState = rememberScrollState()
    val isTooLong = reasonInput.length > 1000
    val hasError = isTooLong || reasonError != null

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BgCream)
            .verticalScroll(scrollState)
            .padding(horizontal = 24.dp)
    ) {
        Spacer(modifier = Modifier.height(12.dp))
        AdminBackRow(label = "Заявка № ${application.id}", onClick = onBackToDetail)
        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = "Отклонить заявку",
            fontSize = 24.sp,
            fontWeight = FontWeight.SemiBold,
            color = TextPrimary,
            letterSpacing = (-0.5).sp
        )

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${application.title} заявка № ${application.id}",
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextPrimary,
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 12.dp)
            )
            AdminStatusBadge(status = ApplicationStatus.MODERATION)
        }

        if (isRejectServerError) {
            Spacer(modifier = Modifier.height(14.dp))
            AdminBannerBox(
                text = "Не удалось отклонить заявку. Попробуйте позже",
                bgColor = BannerErrorBg,
                textColor = BannerErrorText
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        AdminInputField(
            title = "Причина отклонения",
            isRequired = false,
            value = reasonInput,
            onValueChange = onReasonChange,
            placeholder = "Укажите причину",
            maxLength = 1000,
            currentLength = reasonInput.length,
            minHeight = 120.dp,
            singleLine = false,
            hasError = hasError,
            errorMessage = reasonError,
            helperText = when {
                hasError -> "Сократите текст. Введённая причина сохранена."
                isRejectServerError -> "Необязательно введённая причина сохранена"
                else -> "Необязательно можно отклонить без причины"
            }
        )

        Spacer(modifier = Modifier.height(24.dp))

        Button(
            onClick = onConfirmRejection,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            colors = ButtonDefaults.buttonColors(containerColor = BannerErrorText),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text(
                text = "Отклонить заявку",
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color.White
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        AdminSecondaryButton(
            text = "Отмена",
            onClick = onBackToDetail
        )

        Spacer(modifier = Modifier.height(28.dp))
    }
}

@Composable
private fun AdminBackRow(
    label: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .clickable { onClick() }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            painter = painterResource(id = R.drawable.back_button),
            contentDescription = "Назад",
            tint = Color.Unspecified,
            modifier = Modifier.size(38.dp, 36.dp)
        )
        Text(
            text = label,
            fontSize = 14.sp,
            color = AccentLink,
            fontWeight = FontWeight.Normal
        )
    }
}

@Composable
private fun AdminStatusBadge(status: ApplicationStatus) {
    Box(
        modifier = Modifier
            .background(status.bgColor, shape = RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 7.dp)
    ) {
        Text(
            text = status.title,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = status.textColor
        )
    }
}

@Composable
private fun AdminBannerBox(
    text: String,
    bgColor: Color,
    textColor: Color
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(bgColor, shape = RoundedCornerShape(12.dp))
            .padding(14.dp)
    ) {
        Text(
            text = text,
            fontSize = 14.sp,
            color = textColor,
            lineHeight = 20.sp
        )
    }
}

@Composable
private fun AdminPrimaryButton(
    text: String,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp),
        colors = ButtonDefaults.buttonColors(containerColor = AccentTerracotta),
        shape = RoundedCornerShape(12.dp)
    ) {
        Text(
            text = text,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color.White
        )
    }
}

@Composable
private fun AdminSecondaryButton(
    text: String,
    onClick: () -> Unit
) {
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp),
        colors = ButtonDefaults.outlinedButtonColors(containerColor = FieldBg),
        border = BorderStroke(1.dp, FieldBorder),
        shape = RoundedCornerShape(12.dp)
    ) {
        Text(
            text = text,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            color = AccentTerracotta
        )
    }
}

@Composable
private fun AdminInputField(
    title: String,
    isRequired: Boolean,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    maxLength: Int,
    currentLength: Int,
    minHeight: Dp = 52.dp,
    singleLine: Boolean = true,
    hasError: Boolean = false,
    errorMessage: String? = null,
    helperText: String? = null
) {
    val isExceeded = currentLength > maxLength
    val showRed = hasError || isExceeded
    val borderColor = if (showRed) BannerErrorText else FieldBorder

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = buildAnnotatedString {
                withStyle(SpanStyle(color = TextLabel)) {
                    append(title)
                }
                if (isRequired) {
                    withStyle(SpanStyle(color = BannerErrorText)) {
                        append(" *")
                    }
                }
            },
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = minHeight)
                .background(FieldBg, shape = RoundedCornerShape(12.dp))
                .border(1.dp, borderColor, RoundedCornerShape(12.dp))
                .padding(16.dp)
        ) {
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = singleLine,
                modifier = Modifier.fillMaxWidth(),
                textStyle = TextStyle(
                    fontSize = 16.sp,
                    color = TextLabel,
                    lineHeight = 22.sp
                ),
                cursorBrush = SolidColor(AccentTerracotta),
                decorationBox = { innerTextField ->
                    if (value.isEmpty()) {
                        Text(
                            text = placeholder,
                            color = FieldPlaceholder,
                            fontSize = 16.sp,
                            lineHeight = 22.sp
                        )
                    }
                    innerTextField()
                }
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (showRed && errorMessage != null) {
                    Text(
                        text = errorMessage,
                        fontSize = 12.sp,
                        color = BannerErrorText,
                        lineHeight = 16.sp
                    )
                }
                if (helperText != null && (!showRed || errorMessage != helperText)) {
                    Text(
                        text = helperText,
                        fontSize = 12.sp,
                        color = TextMuted,
                        lineHeight = 16.sp
                    )
                }
            }

            Text(
                text = "$currentLength / $maxLength",
                fontSize = 12.sp,
                color = if (isExceeded) BannerErrorText else TextMuted,
                modifier = Modifier.padding(start = 8.dp)
            )
        }
    }
}

private fun previewBaseState(app: ApplicationDetail) = AdminApplicationDetailUiState(
    applicationId = app.id,
    application = app,
    availableCategories = mockCategory.toList(),
    selectedCategory = app.finalCategory ?: app.proposedNewCategoryName ?: app.proposedCategory,
    progressLimitInput = app.proposedObjectProgressLimit?.toString() ?: "",
    catalogSearchQuery = app.title
)

@Preview(name = "1. На модерации (Пиранези)", showBackground = true, device = "id:pixel_5")
@Composable
fun Preview_AdminDetail_Moderation() {
    ShelfTheme {
        AdminApplicationDetailContent(
            uiState = previewBaseState(mockApplicationPiranesi),
            onBackClick = {},
            onNavigateToObject = {},
            onOpenCategorySelection = {},
            onTempCategorySelect = {},
            onConfirmCategorySelection = {},
            onOpenCreateCategory = {},
            onDraftCategoryTitleChange = {},
            onNewStatusInputChange = {},
            onAddDraftStatus = {},
            onRemoveDraftStatus = {},
            onDraftHasProgressChange = {},
            onDraftProgressUnitChange = {},
            onConfirmCreateCategory = {},
            onProgressLimitChange = {},
            onCatalogSearchQueryChange = {},
            onApproveClick = {},
            onOpenRejectForm = {},
            onRejectionReasonChange = {},
            onConfirmRejection = {},
            onBackToDetail = {}
        )
    }
}

@Preview(name = "2. Найдено совпадение в каталоге (Дюна)", showBackground = true, device = "id:pixel_5")
@Composable
fun Preview_AdminDetail_DuplicateMatch() {
    val duneModeration = mockApplicationDune.copy(status = ApplicationStatus.MODERATION)
    ShelfTheme {
        AdminApplicationDetailContent(
            uiState = previewBaseState(duneModeration).copy(
                catalogSearchResults = mockCatalogObjects.filter { it.title == "Дюна" }
            ),
            onBackClick = {},
            onNavigateToObject = {},
            onOpenCategorySelection = {},
            onTempCategorySelect = {},
            onConfirmCategorySelection = {},
            onOpenCreateCategory = {},
            onDraftCategoryTitleChange = {},
            onNewStatusInputChange = {},
            onAddDraftStatus = {},
            onRemoveDraftStatus = {},
            onDraftHasProgressChange = {},
            onDraftProgressUnitChange = {},
            onConfirmCreateCategory = {},
            onProgressLimitChange = {},
            onCatalogSearchQueryChange = {},
            onApproveClick = {},
            onOpenRejectForm = {},
            onRejectionReasonChange = {},
            onConfirmRejection = {},
            onBackToDetail = {}
        )
    }
}

@Preview(name = "3. Окончательный раздел", showBackground = true, device = "id:pixel_5")
@Composable
fun Preview_AdminDetail_SelectCategory() {
    ShelfTheme {
        AdminApplicationDetailContent(
            uiState = previewBaseState(mockApplicationPiranesi).copy(
                subScreen = AdminDetailSubScreen.SELECT_CATEGORY,
                tempSelectedCategory = "Книги"
            ),
            onBackClick = {},
            onNavigateToObject = {},
            onOpenCategorySelection = {},
            onTempCategorySelect = {},
            onConfirmCategorySelection = {},
            onOpenCreateCategory = {},
            onDraftCategoryTitleChange = {},
            onNewStatusInputChange = {},
            onAddDraftStatus = {},
            onRemoveDraftStatus = {},
            onDraftHasProgressChange = {},
            onDraftProgressUnitChange = {},
            onConfirmCreateCategory = {},
            onProgressLimitChange = {},
            onCatalogSearchQueryChange = {},
            onApproveClick = {},
            onOpenRejectForm = {},
            onRejectionReasonChange = {},
            onConfirmRejection = {},
            onBackToDetail = {}
        )
    }
}

@Preview(name = "4. Создать раздел каталога", showBackground = true, device = "id:pixel_5")
@Composable
fun Preview_AdminDetail_CreateCategory() {
    ShelfTheme {
        AdminApplicationDetailContent(
            uiState = previewBaseState(mockApplicationWings).copy(
                subScreen = AdminDetailSubScreen.CREATE_CATEGORY,
                draftCategoryTitle = "Настольные игры",
                draftStatuses = listOf("Хочу сыграть", "Играю", "Сыграна"),
                draftHasProgress = true,
                draftProgressUnit = "партий"
            ),
            onBackClick = {},
            onNavigateToObject = {},
            onOpenCategorySelection = {},
            onTempCategorySelect = {},
            onConfirmCategorySelection = {},
            onOpenCreateCategory = {},
            onDraftCategoryTitleChange = {},
            onNewStatusInputChange = {},
            onAddDraftStatus = {},
            onRemoveDraftStatus = {},
            onDraftHasProgressChange = {},
            onDraftProgressUnitChange = {},
            onConfirmCreateCategory = {},
            onProgressLimitChange = {},
            onCatalogSearchQueryChange = {},
            onApproveClick = {},
            onOpenRejectForm = {},
            onRejectionReasonChange = {},
            onConfirmRejection = {},
            onBackToDetail = {}
        )
    }
}

@Preview(name = "5. Заявка с новым разделом (Крылья)", showBackground = true, device = "id:pixel_5")
@Composable
fun Preview_AdminDetail_NewCategoryProposal() {
    ShelfTheme {
        AdminApplicationDetailContent(
            uiState = previewBaseState(mockApplicationWings).copy(
                isNewCategorySelected = true,
                preparedNewCategory = PreparedCategory(
                    name = "Настольные игры",
                    statuses = mockApplicationWings.proposedCategoryStatuses,
                    hasProgress = false,
                    progressUnit = null
                )
            ),
            onBackClick = {},
            onNavigateToObject = {},
            onOpenCategorySelection = {},
            onTempCategorySelect = {},
            onConfirmCategorySelection = {},
            onOpenCreateCategory = {},
            onDraftCategoryTitleChange = {},
            onNewStatusInputChange = {},
            onAddDraftStatus = {},
            onRemoveDraftStatus = {},
            onDraftHasProgressChange = {},
            onDraftProgressUnitChange = {},
            onConfirmCreateCategory = {},
            onProgressLimitChange = {},
            onCatalogSearchQueryChange = {},
            onApproveClick = {},
            onOpenRejectForm = {},
            onRejectionReasonChange = {},
            onConfirmRejection = {},
            onBackToDetail = {}
        )
    }
}

@Preview(name = "6. Форма отклонения", showBackground = true, device = "id:pixel_5")
@Composable
fun Preview_AdminDetail_RejectForm() {
    ShelfTheme {
        AdminApplicationDetailContent(
            uiState = previewBaseState(mockApplicationPiranesi).copy(
                subScreen = AdminDetailSubScreen.REJECT_FORM
            ),
            onBackClick = {},
            onNavigateToObject = {},
            onOpenCategorySelection = {},
            onTempCategorySelect = {},
            onConfirmCategorySelection = {},
            onOpenCreateCategory = {},
            onDraftCategoryTitleChange = {},
            onNewStatusInputChange = {},
            onAddDraftStatus = {},
            onRemoveDraftStatus = {},
            onDraftHasProgressChange = {},
            onDraftProgressUnitChange = {},
            onConfirmCreateCategory = {},
            onProgressLimitChange = {},
            onCatalogSearchQueryChange = {},
            onApproveClick = {},
            onOpenRejectForm = {},
            onRejectionReasonChange = {},
            onConfirmRejection = {},
            onBackToDetail = {}
        )
    }
}

@Preview(name = "7. Уже одобрена", showBackground = true, device = "id:pixel_5")
@Composable
fun Preview_AdminDetail_Approved() {
    ShelfTheme {
        AdminApplicationDetailContent(
            uiState = previewBaseState(mockApplicationGardens),
            onBackClick = {},
            onNavigateToObject = {},
            onOpenCategorySelection = {},
            onTempCategorySelect = {},
            onConfirmCategorySelection = {},
            onOpenCreateCategory = {},
            onDraftCategoryTitleChange = {},
            onNewStatusInputChange = {},
            onAddDraftStatus = {},
            onRemoveDraftStatus = {},
            onDraftHasProgressChange = {},
            onDraftProgressUnitChange = {},
            onConfirmCreateCategory = {},
            onProgressLimitChange = {},
            onCatalogSearchQueryChange = {},
            onApproveClick = {},
            onOpenRejectForm = {},
            onRejectionReasonChange = {},
            onConfirmRejection = {},
            onBackToDetail = {}
        )
    }
}

@Preview(name = "8. Заявка не найдена", showBackground = true, device = "id:pixel_5")
@Composable
fun Preview_AdminDetail_NotFound() {
    ShelfTheme {
        AdminApplicationDetailContent(
            uiState = AdminApplicationDetailUiState(
                applicationId = "9999",
                isNotFound = true
            ),
            onBackClick = {},
            onNavigateToObject = {},
            onOpenCategorySelection = {},
            onTempCategorySelect = {},
            onConfirmCategorySelection = {},
            onOpenCreateCategory = {},
            onDraftCategoryTitleChange = {},
            onNewStatusInputChange = {},
            onAddDraftStatus = {},
            onRemoveDraftStatus = {},
            onDraftHasProgressChange = {},
            onDraftProgressUnitChange = {},
            onConfirmCreateCategory = {},
            onProgressLimitChange = {},
            onCatalogSearchQueryChange = {},
            onApproveClick = {},
            onOpenRejectForm = {},
            onRejectionReasonChange = {},
            onConfirmRejection = {},
            onBackToDetail = {}
        )
    }
}
