package ru.shelf.client.android.ui.screens.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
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
import ru.shelf.client.android.ui.components.BannerType
import ru.shelf.client.android.ui.components.FloatingNotificationBannerHost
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

    LaunchedEffect(Unit) {
        viewModel.loadApplications()
    }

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
        onRetryClick = { viewModel.retryLoading() },
        onLoadMore = { viewModel.loadMoreApplications() }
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
    onRetryClick: () -> Unit,
    onLoadMore: () -> Unit = {}
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFFFF9F5))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 10.dp)
        ) {
        Row(
            modifier = Modifier
                .fillMaxWidth(),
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
                    text = "Профиль",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Normal,
                    color = Color(0xFFA54E32)
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = "Административная панель",
            fontSize = 24.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color(0xFF352A26)
        )

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = "Заявки на добавление объектов",
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color(0xFF352A26)
        )

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = "Статус",
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color(0xFF352A26)
        )

        OutlinedButton(
            onClick = onOpenFilterClick,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color(0xFFFFF8F4)
            ),
            border = BorderStroke(width = 1.dp, color = Color(0xFFF5C4A8))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = filterStatus?.title ?: "Все статусы",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Normal,
                    color = Color(0xFF3D2B1F)
                )

                if (isFilterDialogVisible) {
                    Icon(
                        painter = painterResource(id = R.drawable.up_arrow),
                        contentDescription = "Выбрать фильтр",
                        tint = Color.Unspecified,
                    )
                } else {
                    Icon(
                        painter = painterResource(id = R.drawable.down_arrow),
                        contentDescription = "Выбрать фильтр",
                        tint = Color.Unspecified,
                    )
                }
            }
        }

        if(isFilterDialogVisible){
            Spacer(modifier = Modifier.height(20.dp))

            FilterButton(
                onClick = { onSelectFilterStatus(null) },
                filterName = "Все",
                filterStatus = filterStatus
            )

            Spacer(modifier = Modifier.height(8.dp))

            FilterButton(
                onClick = { onSelectFilterStatus(ApplicationStatus.MODERATION) },
                filterName = ApplicationStatus.MODERATION.title,
                filterStatus = filterStatus
            )

            Spacer(modifier = Modifier.height(8.dp))

            FilterButton(
                onClick = { onSelectFilterStatus(ApplicationStatus.APPROVED) },
                filterName = ApplicationStatus.APPROVED.title,
                filterStatus = filterStatus
            )

            Spacer(modifier = Modifier.height(8.dp))

            FilterButton(
                onClick = { onSelectFilterStatus(ApplicationStatus.REJECTED) },
                filterName = ApplicationStatus.REJECTED.title,
                filterStatus = filterStatus
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "Сначала ранние заявки",
            fontSize = 12.sp,
            fontWeight = FontWeight.Normal,
            color = Color(0xFF84736B)
        )

        Spacer(modifier = Modifier.height(20.dp))

        when {
            isLoadingError -> {
                Spacer(modifier = Modifier.height(12.dp))

                OutlinedButton(
                    onClick = onRetryClick,
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFFFF8F4)
                    ),
                    border = BorderStroke(width = 1.dp, color = Color(0xFFF5C4A8))
                ) {
                    Text(
                        text = "Повторить загрузку",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFFA6541F)
                    )
                }
            }

            applications.isEmpty() -> {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        ,
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = Color.White
                    ),
                    border = BorderStroke(width = 1.dp, color = Color(0xFFEEDFD6))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(all = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Заявки не найдены",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF352A26)
                        )
                        Text(
                            text = "По выбранному статусу заявок нет. Попробуйте изменить фильтр.",
                            fontSize = 14.sp,
                            color = Color(0xFF84736B),
                            fontWeight = FontWeight.Normal
                        )
                    }
                }
            }

            else -> {
                val listState = rememberLazyListState()
                val shouldLoadMore = remember {
                    derivedStateOf {
                        val totalItems = listState.layoutInfo.totalItemsCount
                        val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
                        totalItems > 0 && lastVisible >= totalItems - 3
                    }
                }
                LaunchedEffect(shouldLoadMore.value) {
                    if (shouldLoadMore.value) onLoadMore()
                }

                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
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

        if (isLoadingError) {
            FloatingNotificationBannerHost(
                modifier = Modifier.align(Alignment.TopCenter),
                message = "Не удалось загрузить заявки. Попробуйте позже",
                typeError = BannerType.Failed
            )
        }
    }
}

@Composable
fun FilterButton(
    onClick: () -> Unit,
    filterName: String,
    filterStatus: ApplicationStatus?,
){
    val isChoose = filterStatus == null && filterName == "Все" || filterStatus?.title == filterName

    OutlinedButton(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = if(isChoose) Color(0xFFEEDFD6) else Color.White
        ),
        border = BorderStroke(width = 1.dp, color = Color(0xFFEEDFD6))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = filterName,
                fontSize = 16.sp,
                fontWeight = FontWeight.Normal,
                color = if(isChoose) Color(0xFFA6541F) else Color(0xFF352A26)
            )

            if (isChoose) {
                Icon(
                    painter = painterResource(id = R.drawable.check),
                    contentDescription = null,
                    tint = Color.Unspecified,
                )
            } else {
                Icon(
                    painter = painterResource(id = R.drawable.right_arrow),
                    contentDescription = null,
                    tint = Color.Unspecified,
                )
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

            Text(
                text = "Заявка № ${application.id}",
                fontSize = 12.sp,
                color = Color(0xFF84736B)
            )

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = application.title,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF352A26)
                )

                Icon(
                    painter = painterResource(R.drawable.right_arrow),
                    contentDescription = null,
                    tint = Color.Unspecified
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = "Раздел: ${application.proposedCategory}",
                fontSize = 13.sp,
                color = Color(0xFF84736B)
            )

            Spacer(modifier = Modifier.height(8.dp))


            Text(
                text = "Дата подачи: ${application.sendDate}",
                fontSize = 12.sp,
                color = Color(0xFF84736B)
            )

            Spacer(modifier = Modifier.height(12.dp))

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
//        AdminModerationContent(
//            applications = mockApplicationsList,
//            filterStatus = ApplicationStatus.MODERATION,
//            isFilterDialogVisible = false,
//            isLoadingError = false,
//            onBackClick = {},
//            onOpenFilterClick = {},
//            onCloseFilterClick = {},
//            onSelectFilterStatus = {},
//            onApplicationClick = {},
//            onRetryClick = {}
//        )
        AdminModerationScreen ()
    }
}

@Preview(name = "Admin Moderation Screen Empty", showBackground = true)
@Composable
fun Preview_AdminModerationEmptyScreen() {
    ShelfTheme {
        AdminModerationContent(
            applications = listOf(),
            filterStatus = ApplicationStatus.MODERATION,
            isFilterDialogVisible = true,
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

@Preview(name = "Admin Moderation Screen Error", showBackground = true)
@Composable
fun Preview_AdminModerationErrorScreen() {
    ShelfTheme {
        AdminModerationContent(
            applications = listOf(),
            filterStatus = ApplicationStatus.MODERATION,
            isFilterDialogVisible = false,
            isLoadingError = true,
            onBackClick = {},
            onOpenFilterClick = {},
            onCloseFilterClick = {},
            onSelectFilterStatus = {},
            onApplicationClick = {},
            onRetryClick = {}
        )
    }
}