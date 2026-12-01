package ru.shelf.client.android.ui.screens.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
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
import ru.shelf.client.android.data.mockApplicationsList
import ru.shelf.client.android.ui.screens.objects.ApplicationDetail
import ru.shelf.client.android.ui.theme.ShelfTheme
import ru.shelf.client.android.ui.viewModels.AdminModerationViewModel

@Composable
fun AdminModerationScreen(
    viewModel: AdminModerationViewModel = viewModel(),
    onBackClick: () -> Unit = {},
    onApplicationClick: (String) -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsState()

    AdminModerationContent(
        applications = uiState.applications,
        filterStatus = uiState.filterStatus,
        isFilterDialogVisible = uiState.isFilterDialogVisible,
        isLoadingError = uiState.isLoadingError,
        onBackClick = onBackClick,
        onOpenFilterClick = { viewModel.openFilterDialog() },
        onCloseFilterClick = { viewModel.closeFilterDialog() },
        onSelectFilterStatus = { viewModel.setFilterStatus(it) },
        onApplicationClick = onApplicationClick,
        onRetryClick = { viewModel.retryLoading() }
    )
}

@Composable
fun AdminModerationContent(
    applications: List<ApplicationDetail>,
    filterStatus: ApplicationStatus?,
    isFilterDialogVisible: Boolean,
    isLoadingError: Boolean,
    onBackClick: () -> Unit,
    onOpenFilterClick: () -> Unit,
    onCloseFilterClick: () -> Unit,
    onSelectFilterStatus: (ApplicationStatus?) -> Unit,
    onApplicationClick: (String) -> Unit,
    onRetryClick: () -> Unit
) {
    if (isFilterDialogVisible) {
        StatusFilterDialog(
            currentStatus = filterStatus,
            onDismiss = onCloseFilterClick,
            onSelect = onSelectFilterStatus
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFFFF9F5))
    ) {
        // Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(onClick = onBackClick) {
                    Icon(
                        painter = painterResource(id = R.drawable.back_button),
                        contentDescription = "Назад",
                        tint = Color.Unspecified
                    )
                }
                Text(
                    text = "Модерация заявок",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF352A26)
                )
            }
        }

        // Filter Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Статус фильтра:",
                fontSize = 14.sp,
                color = Color(0xFF84736B)
            )

            Surface(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onOpenFilterClick() },
                shape = RoundedCornerShape(8.dp),
                color = filterStatus?.bgColor ?: Color(0xFFFFF8F4),
                border = BorderStroke(1.dp, Color(0xFFEEDFD6))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = filterStatus?.title ?: "Все статусы",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = filterStatus?.textColor ?: Color(0xFF352A26)
                    )
                    Icon(
                        painter = painterResource(id = R.drawable.down_arrow),
                        contentDescription = "Выбрать фильтр",
                        tint = filterStatus?.textColor ?: Color(0xFF352A26),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Content States
        when {
            isLoadingError -> {
                // Load Error View (680-4315)
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "Не удалось загрузить заявки",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF352A26),
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Проверьте подключение к сети и попробуйте позже",
                            fontSize = 14.sp,
                            color = Color(0xFF84736B),
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(20.dp))
                        Button(
                            onClick = onRetryClick,
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFA6541F)),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Повторить", color = Color.White)
                        }
                    }
                }
            }

            applications.isEmpty() -> {
                // Empty List View (680-4274)
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "Заявок нет",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF352A26)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Заявок с выбранным статусом фильтрации пока не поступало",
                            fontSize = 14.sp,
                            color = Color(0xFF84736B),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            else -> {
                // List of Applications (680-3619)
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(applications) { app ->
                        AdminApplicationCard(
                            application = app,
                            onClick = { onApplicationClick(app.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AdminApplicationCard(
    application: ApplicationDetail,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable { onClick() },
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
                    text = "Заявка № ${application.id}",
                    fontSize = 12.sp,
                    color = Color(0xFF84736B)
                )

                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = application.status.bgColor
                ) {
                    Text(
                        text = application.status.title,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = application.status.textColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = application.title,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF352A26)
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = "Раздел: ${application.proposedCategory}",
                fontSize = 13.sp,
                color = Color(0xFF84736B)
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = application.description,
                fontSize = 14.sp,
                color = Color(0xFF5A4A42),
                maxLines = 2
            )

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "Дата подачи: ${application.sendDate}",
                fontSize = 12.sp,
                color = Color(0xFF84736B)
            )
        }
    }
}

@Composable
fun StatusFilterDialog(
    currentStatus: ApplicationStatus?,
    onDismiss: () -> Unit,
    onSelect: (ApplicationStatus?) -> Unit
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
                    text = "Фильтр по статусу",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF352A26)
                )

                Spacer(modifier = Modifier.height(16.dp))

                val options = listOf<Pair<String, ApplicationStatus?>>(
                    "Все статусы" to null,
                    "На модерации" to ApplicationStatus.MODERATION,
                    "Одобрена" to ApplicationStatus.APPROVED,
                    "Отклонена" to ApplicationStatus.REJECTED
                )

                options.forEach { (label, status) ->
                    val isSelected = currentStatus == status
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onSelect(status) }
                            .padding(vertical = 10.dp, horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = label,
                            fontSize = 15.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            color = if (isSelected) Color(0xFFA6541F) else Color(0xFF352A26)
                        )
                        if (isSelected) {
                            Icon(
                                painter = painterResource(id = R.drawable.check),
                                contentDescription = "Выбрано",
                                tint = Color(0xFFA6541F),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                TextButton(onClick = onDismiss) {
                    Text("Закрыть", color = Color(0xFF84736B))
                }
            }
        }
    }
}

@Preview(name = "Admin Moderation Screen", showBackground = true)
@Composable
fun Preview_AdminModerationScreen() {
    ShelfTheme {
        AdminModerationContent(
            applications = mockApplicationsList,
            filterStatus = ApplicationStatus.MODERATION,
            isFilterDialogVisible = false,
            isLoadingError = false,
            onBackClick = {},
            onOpenFilterClick = {},
            onCloseFilterClick = {},
            onSelectFilterStatus = {},
            onApplicationClick = {},
            onRetryClick = {}
        )
    }
}
