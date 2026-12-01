package ru.shelf.client.android.ui.screens.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.viewmodel.compose.viewModel
import ru.shelf.client.android.R
import ru.shelf.client.android.data.ApplicationStatus
import ru.shelf.client.android.data.mockApplicationPiranesi
import ru.shelf.client.android.ui.components.BannerType
import ru.shelf.client.android.ui.components.FloatingNotificationBannerHost
import ru.shelf.client.android.ui.screens.objects.ApplicationDetail
import ru.shelf.client.android.ui.theme.ShelfTheme
import ru.shelf.client.android.ui.viewModels.AdminApplicationDetailViewModel

@Composable
fun AdminApplicationDetailScreen(
    applicationId: String = "1042",
    viewModel: AdminApplicationDetailViewModel = viewModel(),
    onBackClick: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsState()

    LaunchedEffect(applicationId) {
        viewModel.loadApplication(applicationId)
    }

    AdminApplicationDetailContent(
        application = uiState.application,
        isNotFound = uiState.isNotFound,
        isStatusConflict = uiState.isStatusConflict,
        selectedCategory = uiState.selectedCategory,
        isCreatingNewCategory = uiState.isCreatingNewCategory,
        newCategoryTitle = uiState.newCategoryTitle,
        newCategoryTitleError = uiState.newCategoryTitleError,
        categoryStatuses = uiState.categoryStatuses,
        hasProgress = uiState.hasProgress,
        progressUnit = uiState.progressUnit,
        progressLimit = uiState.progressLimit,
        isRejectionDialogVisible = uiState.isRejectionDialogVisible,
        rejectionReasonInput = uiState.rejectionReasonInput,
        rejectionReasonError = uiState.rejectionReasonError,
        isServerError = uiState.isServerError,
        serverErrorMessage = uiState.serverErrorMessage,
        isApproved = uiState.isApproved,
        isRejected = uiState.isRejected,
        onBackClick = onBackClick,
        onSelectCategory = { viewModel.selectCategory(it) },
        onToggleCreatingNewCategory = { viewModel.toggleCreatingNewCategory(it) },
        onNewCategoryTitleChange = { viewModel.onNewCategoryTitleChange(it) },
        onHasProgressChange = { viewModel.onHasProgressChange(it) },
        onProgressUnitChange = { viewModel.onProgressUnitChange(it) },
        onProgressLimitChange = { viewModel.onProgressLimitChange(it) },
        onApproveClick = { viewModel.approveApplication() },
        onOpenRejectionDialog = { viewModel.openRejectionDialog() },
        onCloseRejectionDialog = { viewModel.closeRejectionDialog() },
        onRejectionReasonChange = { viewModel.onRejectionReasonChange(it) },
        onConfirmRejection = { viewModel.confirmRejection() },
        onDismissServerError = { viewModel.dismissServerError() }
    )
}

@Composable
fun AdminApplicationDetailContent(
    application: ApplicationDetail?,
    isNotFound: Boolean,
    isStatusConflict: Boolean,
    selectedCategory: String,
    isCreatingNewCategory: Boolean,
    newCategoryTitle: String,
    newCategoryTitleError: String?,
    categoryStatuses: List<String>,
    hasProgress: Boolean,
    progressUnit: String,
    progressLimit: String,
    isRejectionDialogVisible: Boolean,
    rejectionReasonInput: String,
    rejectionReasonError: String?,
    isServerError: Boolean,
    serverErrorMessage: String?,
    isApproved: Boolean,
    isRejected: Boolean,
    onBackClick: () -> Unit,
    onSelectCategory: (String) -> Unit,
    onToggleCreatingNewCategory: (Boolean) -> Unit,
    onNewCategoryTitleChange: (String) -> Unit,
    onHasProgressChange: (Boolean) -> Unit,
    onProgressUnitChange: (String) -> Unit,
    onProgressLimitChange: (String) -> Unit,
    onApproveClick: () -> Unit,
    onOpenRejectionDialog: () -> Unit,
    onCloseRejectionDialog: () -> Unit,
    onRejectionReasonChange: (String) -> Unit,
    onConfirmRejection: () -> Unit,
    onDismissServerError: () -> Unit
) {
    if (isRejectionDialogVisible) {
        RejectionReasonDialog(
            reasonInput = rejectionReasonInput,
            reasonError = rejectionReasonError,
            onReasonChange = onRejectionReasonChange,
            onDismiss = onCloseRejectionDialog,
            onConfirm = onConfirmRejection
        )
    }

    if (isNotFound || application == null) {
        // Application Not Found View (680-4462)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFFFFF9F5))
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "Заявка не найдена",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF352A26)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Заявка была удалена пользователем или не существует",
                fontSize = 14.sp,
                color = Color(0xFF84736B),
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(24.dp))
            Button(
                onClick = onBackClick,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFA6541F)),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Вернуться в список", color = Color.White)
            }
        }
        return
    }

    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFFFF9F5))
            .verticalScroll(scrollState)
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        // Top Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBackClick) {
                Icon(
                    painter = painterResource(id = R.drawable.back_button),
                    contentDescription = "Назад",
                    tint = Color.Unspecified
                )
            }
            Text(
                text = "Модерация заявки № ${application.id}",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF352A26)
            )
        }

        if (isServerError && serverErrorMessage != null) {
            Spacer(modifier = Modifier.height(8.dp))
            FloatingNotificationBannerHost(
                message = serverErrorMessage,
                typeError = BannerType.Failed,
                onDismiss = onDismissServerError
            )
        }

        if (isStatusConflict) {
            Spacer(modifier = Modifier.height(8.dp))
            FloatingNotificationBannerHost(
                message = "Статус заявки был изменен другим модератором",
                typeError = BannerType.Failed,
                onDismiss = {}
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Application Card Header
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            border = BorderStroke(1.dp, Color(0xFFEEDFD6))
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Подано: ${application.sendDate}",
                        fontSize = 12.sp,
                        color = Color(0xFF84736B)
                    )

                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = application.status.bgColor
                    ) {
                        Text(
                            text = application.status.title,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = application.status.textColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = application.title,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF352A26)
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = "Предложенный раздел: ${application.proposedCategory}",
                    fontSize = 14.sp,
                    color = Color(0xFF84736B)
                )

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "Описание:",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF352A26)
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = application.description,
                    fontSize = 14.sp,
                    color = Color(0xFF5A4A42),
                    lineHeight = 20.sp
                )

                if (application.fileName != null) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Прикрепленный файл: ${application.fileName}",
                        fontSize = 12.sp,
                        color = Color(0xFFA6541F)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Moderation Form / Category Management (only if pending)
        if (application.status == ApplicationStatus.MODERATION) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, Color(0xFFEEDFD6))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Настройки раздела каталога",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF352A26)
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    val existingCategories = listOf("Книги", "Фильмы", "Манга", "Аниме", "Видеоигры", "Фигурки", "Сериалы")

                    Text(
                        text = "Выберите раздел для объекта:",
                        fontSize = 13.sp,
                        color = Color(0xFF84736B)
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        existingCategories.forEach { cat ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        onToggleCreatingNewCategory(false)
                                        onSelectCategory(cat)
                                    }
                                    .padding(vertical = 6.dp, horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = !isCreatingNewCategory && selectedCategory == cat,
                                    onClick = {
                                        onToggleCreatingNewCategory(false)
                                        onSelectCategory(cat)
                                    },
                                    colors = RadioButtonDefaults.colors(selectedColor = Color(0xFFA6541F))
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(text = cat, fontSize = 14.sp, color = Color(0xFF352A26))
                            }
                        }

                        // Option to create new category (680-3881, 680-3924)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onToggleCreatingNewCategory(true) }
                                .padding(vertical = 6.dp, horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = isCreatingNewCategory,
                                onClick = { onToggleCreatingNewCategory(true) },
                                colors = RadioButtonDefaults.colors(selectedColor = Color(0xFFA6541F))
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "+ Создать новый раздел",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFA6541F)
                            )
                        }
                    }

                    // Form for new category
                    if (isCreatingNewCategory) {
                        Spacer(modifier = Modifier.height(16.dp))

                        OutlinedTextField(
                            value = newCategoryTitle,
                            onValueChange = onNewCategoryTitleChange,
                            placeholder = { Text("Название нового раздела") },
                            modifier = Modifier.fillMaxWidth(),
                            isError = newCategoryTitleError != null,
                            shape = RoundedCornerShape(12.dp)
                        )

                        if (newCategoryTitleError != null) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = newCategoryTitleError,
                                fontSize = 12.sp,
                                color = Color(0xFFB43D32)
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // Category Statuses
                        Text(
                            text = "Доступные статусы раздела:",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF352A26)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            categoryStatuses.forEach { statusTag ->
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = Color(0xFFFFF3EC),
                                    border = BorderStroke(1.dp, Color(0xFFF5C4A8))
                                ) {
                                    Text(
                                        text = statusTag,
                                        fontSize = 12.sp,
                                        color = Color(0xFF352A26),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // Progress Toggle & Unit
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Доступен прогресс:",
                                fontSize = 14.sp,
                                color = Color(0xFF352A26)
                            )
                            Switch(
                                checked = hasProgress,
                                onCheckedChange = onHasProgressChange,
                                colors = SwitchDefaults.colors(checkedThumbColor = Color(0xFFA6541F))
                            )
                        }

                        if (hasProgress) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                OutlinedTextField(
                                    value = progressUnit,
                                    onValueChange = onProgressUnitChange,
                                    label = { Text("Ед. измерения") },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(12.dp)
                                )

                                OutlinedTextField(
                                    value = progressLimit,
                                    onValueChange = onProgressLimitChange,
                                    label = { Text("Предел прогресса") },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(12.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Action Buttons (Approve / Reject) (680-3985, 680-4038)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onOpenRejectionDialog,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, Color(0xFFB43D32))
                ) {
                    Text("Отклонить", fontSize = 15.sp, color = Color(0xFFB43D32))
                }

                Button(
                    onClick = onApproveClick,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF286542)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Одобрить", fontSize = 15.sp, color = Color.White)
                }
            }
        } else {
            // Already Processed State (Approved 680-4130 / Rejected 680-4081)
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, Color(0xFFEEDFD6))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Результат модерации",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF352A26)
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    if (application.status == ApplicationStatus.APPROVED) {
                        Text(
                            text = application.resultDescription ?: "Заявка одобрена и объект добавлен в каталог.",
                            fontSize = 14.sp,
                            color = Color(0xFF286542)
                        )
                    } else if (application.status == ApplicationStatus.REJECTED) {
                        Text(
                            text = "Причина отклонения:",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFB43D32)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = application.rejectionReason ?: "Заявка отклонена модератором.",
                            fontSize = 14.sp,
                            color = Color(0xFF5A4A42)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun RejectionReasonDialog(
    reasonInput: String,
    reasonError: String?,
    onReasonChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF9F5))
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Причина отклонения",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF352A26)
                )

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = reasonInput,
                    onValueChange = onReasonChange,
                    placeholder = { Text("Укажите причину отклонения заявки...") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp),
                    isError = reasonError != null,
                    shape = RoundedCornerShape(12.dp)
                )

                if (reasonError != null) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = reasonError,
                        fontSize = 12.sp,
                        color = Color(0xFFB43D32)
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Отмена", color = Color(0xFF84736B))
                    }

                    Button(
                        onClick = onConfirm,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFB43D32)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                    ) {
                        Text("Отклонить", color = Color.White)
                    }
                }
            }
        }
    }
}

@Preview(name = "Admin Application Detail Screen", showBackground = true)
@Composable
fun Preview_AdminApplicationDetailScreen() {
    ShelfTheme {
        AdminApplicationDetailContent(
            application = mockApplicationPiranesi,
            isNotFound = false,
            isStatusConflict = false,
            selectedCategory = "Книги",
            isCreatingNewCategory = false,
            newCategoryTitle = "",
            newCategoryTitleError = null,
            categoryStatuses = listOf("Читаю", "Просмотрено"),
            hasProgress = true,
            progressUnit = "стр.",
            progressLimit = "350",
            isRejectionDialogVisible = false,
            rejectionReasonInput = "",
            rejectionReasonError = null,
            isServerError = false,
            serverErrorMessage = null,
            isApproved = false,
            isRejected = false,
            onBackClick = {},
            onSelectCategory = {},
            onToggleCreatingNewCategory = {},
            onNewCategoryTitleChange = {},
            onHasProgressChange = {},
            onProgressUnitChange = {},
            onProgressLimitChange = {},
            onApproveClick = {},
            onOpenRejectionDialog = {},
            onCloseRejectionDialog = {},
            onRejectionReasonChange = {},
            onConfirmRejection = {},
            onDismissServerError = {}
        )
    }
}
