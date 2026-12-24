package ru.shelf.client.android.ui.screens.collections

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import ru.shelf.client.android.R
import ru.shelf.client.android.data.CURRENT_USER_ID
import ru.shelf.client.android.data.CatalogObject
import ru.shelf.client.android.data.Collection
import ru.shelf.client.android.data.CollectionVisibility
import ru.shelf.client.android.ui.components.BannerType
import ru.shelf.client.android.ui.components.FloatingNotificationBannerHost
import ru.shelf.client.android.ui.viewModels.CollectionViewModel

enum class CollectionErrorType(val message: String) {
    NOT_FOUND("Коллекция не найдена"),
    LOAD_FAILED("Не удалось загрузить коллекцию. Попробуйте позже")
}

@Composable
fun CollectionScreen(
    collectionId: String,
    currentUserId: String = CURRENT_USER_ID,
    savedStateHandle: androidx.lifecycle.SavedStateHandle? = null,
    viewModel: CollectionViewModel = viewModel(),
    bannerMessage: String? = null,
    onBackClick: () -> Unit = {},
    onOpenProfileClick: (ownerId: String) -> Unit = {},
    onObjectClick: (CatalogObject) -> Unit = {},
    onAddObjectClick: () -> Unit = {},
    onEditClick: () -> Unit = {},
    onAccessSettingsClick: () -> Unit = {},
    onCollectionDeleted: (collectionName: String) -> Unit = {}
) {
    LaunchedEffect(collectionId, currentUserId) {
        viewModel.loadCollection(collectionId, currentUserId)
    }

    val uiState by viewModel.uiState.collectAsState()
    val collection = uiState.collection

    val handleBanner = savedStateHandle?.get<String>("banner_message")
    val effectiveBanner = bannerMessage ?: handleBanner

    LaunchedEffect(handleBanner) {
        if (savedStateHandle != null && !handleBanner.isNullOrBlank()) {
            savedStateHandle.remove<String>("banner_message")
        }
    }

    CollectionContent(
        collection = collection,
        ownerName = uiState.ownerName,
        query = uiState.query,
        isOwner = uiState.isOwner,
        bannerMessage = effectiveBanner,
        errorType = uiState.errorType,
        isDeleteDialogVisible = uiState.isDeleteDialogVisible,
        isDeleteFailed = uiState.isDeleteFailed,
        isLoadingMore = uiState.isLoadingMore,
        onQueryChange = viewModel::onQueryChange,
        onBackClick = onBackClick,
        onOpenProfileClick = {
            collection?.let { onOpenProfileClick(it.ownerId) }
        },
        onObjectClick = onObjectClick,
        onAddObjectClick = onAddObjectClick,
        onEditClick = onEditClick,
        onAccessSettingsClick = onAccessSettingsClick,
        onDeleteClick = viewModel::onDeleteClick,
        onDeleteConfirm = {
            viewModel.confirmDelete(onCollectionDeleted)
        },
        onDeleteDismiss = viewModel::onDeleteDismiss,
        onRetryClick = viewModel::retry,
        onLoadMore = viewModel::loadNextPage
    )
}

@Composable
fun CollectionContent(
    collection: Collection?,
    ownerName: String,
    query: String,
    isOwner: Boolean,
    bannerMessage: String? = null,
    errorType: CollectionErrorType? = null,
    isDeleteDialogVisible: Boolean = false,
    isDeleteFailed: Boolean = false,
    isLoadingMore: Boolean = false,
    onQueryChange: (String) -> Unit = {},
    onBackClick: () -> Unit = {},
    onOpenProfileClick: () -> Unit = {},
    onObjectClick: (CatalogObject) -> Unit = {},
    onAddObjectClick: () -> Unit = {},
    onEditClick: () -> Unit = {},
    onAccessSettingsClick: () -> Unit = {},
    onDeleteClick: () -> Unit = {},
    onDeleteConfirm: () -> Unit = {},
    onDeleteDismiss: () -> Unit = {},
    onRetryClick: () -> Unit = {},
    onLoadMore: () -> Unit = {}
) {
    val listState = rememberLazyListState()

    val shouldLoadMore = remember {
        derivedStateOf {
            val totalItems = listState.layoutInfo.totalItemsCount
            val lastVisibleItem = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            totalItems > 0 && lastVisibleItem >= totalItems - 3
        }
    }

    LaunchedEffect(shouldLoadMore.value) {
        if (shouldLoadMore.value) {
            onLoadMore()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFFFF9F5))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFFFFF9F5))
        ) {
            CollectionBackRow(
                label = "Коллекции",
                onClick = onBackClick,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)
            )

            if (errorType != null) {
                CollectionErrorState(
                    title = collection?.name.orEmpty(),
                    errorType = errorType,
                    onBackClick = onBackClick,
                    onRetryClick = onRetryClick
                )
            } else if (collection != null) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        horizontal = 20.dp,
                        vertical = 8.dp
                    )
                ) {
                    item {
                        CollectionHeader(
                            name = collection.name,
                            description = collection.description,
                            ownerName = ownerName,
                            objectsCount = collection.objects.size,
                            visibility = if (isOwner) collection.visibility else null,
                            onOpenProfileClick = if (isOwner) null else onOpenProfileClick
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        CollectionSearchField(
                            query = query,
                            onQueryChange = onQueryChange
                        )

                        Spacer(modifier = Modifier.height(8.dp))
                    }

                    collectionObjectsContent(
                        objects = collection.objects,
                        query = query,
                        onObjectClick = onObjectClick
                    )

                    if (isLoadingMore) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(
                                    color = Color(0xFFA54E32),
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                    }

                    if (isOwner) {
                        item {
                            Spacer(modifier = Modifier.height(4.dp))

                            AddObjectButton(onClick = onAddObjectClick)

                            Spacer(modifier = Modifier.height(16.dp))

                            CollectionActionsCard(
                                onEditClick = onEditClick,
                                onAccessSettingsClick = onAccessSettingsClick,
                                onDeleteClick = onDeleteClick
                            )

                            Spacer(modifier = Modifier.height(24.dp))
                        }
                    }
                }
            }
        }

        FloatingNotificationBannerHost(
            modifier = Modifier.align(Alignment.TopCenter),
            message = if (isOwner && errorType == null) bannerMessage else null,
            typeError = BannerType.Success
        )
    }

    if (isOwner && isDeleteDialogVisible && collection != null) {
        DeleteCollectionDialog(
            collectionName = collection.name,
            isError = isDeleteFailed,
            onConfirm = onDeleteConfirm,
            onDismiss = onDeleteDismiss
        )
    }
}

@Composable
fun CollectionBackRow(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clickable { onClick() }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            painter = painterResource(id = R.drawable.back_arrow_to_certain_screen),
            contentDescription = "Назад",
            tint = Color.Unspecified
        )
        Text(
            text = label,
            fontSize = 14.sp,
            color = Color(0xFFA54E32),
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
fun CollectionHeader(
    name: String,
    description: String,
    ownerName: String,
    objectsCount: Int,
    visibility: CollectionVisibility? = null,
    onOpenProfileClick: (() -> Unit)? = null
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = name,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF352A26),
                modifier = Modifier.weight(1f)
            )

            if (visibility != null) {
                Text(
                    text = collectionVisibilityLabel(visibility),
                    fontSize = 12.sp,
                    color = Color(0xFF84736B),
                    modifier = Modifier.padding(start = 12.dp, top = 8.dp)
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Владелец: $ownerName",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFFA54E32)
            )

            if (onOpenProfileClick != null) {
                Row(
                    modifier = Modifier.clickable { onOpenProfileClick() },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Открыть профиль",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFFA54E32)
                    )
                    Icon(
                        painter = painterResource(id = R.drawable.right_arrow),
                        contentDescription = null,
                        tint = Color.Unspecified,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }

        if (description.isNotBlank()) {
            Text(
                text = description,
                fontSize = 13.sp,
                color = Color(0xFF84736B),
                lineHeight = 20.sp
            )
        }

        Text(
            text = collectionObjectsCountText(objectsCount),
            fontSize = 12.sp,
            color = Color(0xFF84736B)
        )
    }
}

@Composable
fun CollectionSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "Поиск объектов по названию"
) {
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = modifier.fillMaxWidth(),
        placeholder = {
            Text(placeholder, color = Color(0xFF84736B), fontSize = 14.sp)
        },
        leadingIcon = {
            Icon(
                painter = painterResource(id = R.drawable.search),
                contentDescription = "Поиск",
                tint = Color.Unspecified
            )
        },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(
                        painter = painterResource(id = R.drawable.cancel),
                        contentDescription = "Очистить",
                        tint = Color.Unspecified
                    )
                }
            }
        },
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = Color.White,
            unfocusedContainerColor = Color.White,
            focusedBorderColor = Color(0xFFEEDFD6),
            unfocusedBorderColor = Color(0xFFEEDFD6),
            focusedTextColor = Color(0xFF352A26),
            unfocusedTextColor = Color(0xFF352A26)
        ),
        singleLine = true
    )
}

fun LazyListScope.collectionObjectsContent(
    objects: List<CatalogObject>,
    query: String,
    onObjectClick: (CatalogObject) -> Unit
) {
    val isSearching = query.isNotBlank()

    if (isSearching) {
        item {
            Text(
                text = "Найдено: ${objects.size}",
                fontSize = 12.sp,
                color = Color(0xFF84736B),
                modifier = Modifier.padding(vertical = 8.dp)
            )
        }
    }

    if (objects.isEmpty()) {
        item {
            CollectionMessageView(
                iconRes = R.drawable.collection_no_objects_in,
                message = if (isSearching) {
                    "В коллекции нет объектов по вашему запросу"
                } else {
                    "В коллекции пока нет объектов"
                }
            )
        }
    } else {
        items(objects) { catalogObject ->
            Box(modifier = Modifier.padding(bottom = 12.dp)) {
                CollectionObjectCard(
                    catalogObject = catalogObject,
                    onClick = { onObjectClick(catalogObject) }
                )
            }
        }
    }
}

@Composable
fun CollectionObjectCard(
    catalogObject: CatalogObject,
    onClick: () -> Unit = {}
) {
    val status = catalogObject.status
    val myRating = catalogObject.myRating
    val progressText = collectionObjectProgressText(catalogObject)
    val availableStatuses = catalogObject.category.listAvailableStatus
    val isCompleted = availableStatuses.size > 1 && availableStatuses.last() == status

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, Color(0xFFEEDFD6)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Box(
                    modifier = Modifier
                        .size(width = 58.dp, height = 80.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFFFFE8DA)),
                    contentAlignment = Alignment.Center
                ) {
                    AsyncImage(
                        model = catalogObject.imageUrl,
                        contentDescription = catalogObject.title,
                        placeholder = painterResource(id = R.drawable.standard_object_cover),
                        error = painterResource(id = R.drawable.standard_object_cover),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(top = 2.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = catalogObject.category.name.uppercase(),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFFA54E32)
                    )
                    Text(
                        text = catalogObject.title,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF352A26),
                        lineHeight = 22.sp
                    )
                    if (progressText != null) {
                        Text(
                            text = progressText,
                            fontSize = 12.sp,
                            color = Color(0xFF84736B)
                        )
                    }
                }
            }

            if (status != null || myRating != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    if (status != null) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFFFFE8DA))
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (isCompleted) {
                                Icon(
                                    painter = painterResource(id = R.drawable.check),
                                    contentDescription = null,
                                    tint = Color.Unspecified,
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                            Text(
                                text = status,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color(0xFFA54E32)
                            )
                        }
                    } else {
                        Spacer(modifier = Modifier)
                    }

                    if (myRating != null) {
                        Text(
                            text = "Оценка $myRating/10",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFFA54E32)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CollectionMessageView(
    iconRes: Int,
    message: String,
    modifier: Modifier = Modifier,
    messageColor: Color = Color(0xFF84736B),
    messageWeight: FontWeight = FontWeight.Normal,
    buttonText: String? = null,
    onButtonClick: () -> Unit = {}
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 56.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            painter = painterResource(id = iconRes),
            contentDescription = null,
            tint = Color.Unspecified,
            modifier = Modifier.size(56.dp)
        )

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = message,
            fontSize = 14.sp,
            fontWeight = messageWeight,
            color = messageColor,
            textAlign = TextAlign.Center,
            lineHeight = 21.sp
        )

        if (buttonText != null) {
            Spacer(modifier = Modifier.height(20.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFFFFE8DA))
                    .clickable { onButtonClick() },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = buttonText,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFFA54E32)
                )
            }
        }
    }
}

@Composable
fun CollectionErrorState(
    title: String,
    errorType: CollectionErrorType,
    onBackClick: () -> Unit,
    onRetryClick: () -> Unit
) {
    val isNotFound = errorType == CollectionErrorType.NOT_FOUND

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
    ) {
        Text(
            text = title,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF352A26)
        )

        CollectionMessageView(
            iconRes = if (isNotFound) R.drawable.collection_no_objects_in else R.drawable.search_and_collection_errors,
            message = errorType.message,
            buttonText = if (isNotFound) "Назад" else "Повторить",
            onButtonClick = if (isNotFound) onBackClick else onRetryClick
        )
    }
}

fun collectionVisibilityLabel(visibility: CollectionVisibility): String {
    return when (visibility) {
        CollectionVisibility.PUBLIC -> "Все"
        CollectionVisibility.PRIVATE -> "Только я"
        CollectionVisibility.FRIENDS_ONLY -> "Только друзья"
    }
}

fun collectionObjectsCountText(count: Int): String {
    val word = when {
        count % 100 in 11..14 -> "объектов"
        count % 10 == 1 -> "объект"
        count % 10 in 2..4 -> "объекта"
        else -> "объектов"
    }
    return "$count $word"
}

private fun collectionObjectProgressText(catalogObject: CatalogObject): String? {
    val limit = catalogObject.limitProgress ?: return null
    if (!catalogObject.category.isProgressAvailable) return null

    val unit = when (val unitProgress = catalogObject.category.unitProgress) {
        null -> ""
        "str." -> "страниц"
        "min." -> "минут"
        else -> unitProgress
    }
    return "$limit $unit".trim()
}

@Composable
private fun AddObjectButton(onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFFFFE8DA))
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(id = R.drawable.plus),
            contentDescription = null,
            tint = Color.Unspecified,
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 16.dp)
                .size(18.dp)
        )
        Text(
            text = "Добавить объект",
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color(0xFFA54E32)
        )
    }
}

@Composable
private fun CollectionActionsCard(
    onEditClick: () -> Unit,
    onAccessSettingsClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, Color(0xFFEEDFD6)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(vertical = 4.dp)) {
            CollectionActionRow(
                iconRes = R.drawable.collection_edit,
                text = "Редактировать коллекцию",
                onClick = onEditClick
            )
            CollectionActionRow(
                iconRes = R.drawable.collection_access_settings,
                text = "Настройки доступа",
                onClick = onAccessSettingsClick
            )
            CollectionActionRow(
                iconRes = R.drawable.collection_delete,
                text = "Удалить коллекцию",
                onClick = onDeleteClick
            )
        }
    }
}

@Composable
private fun CollectionActionRow(
    iconRes: Int,
    text: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            painter = painterResource(id = iconRes),
            contentDescription = null,
            tint = Color.Unspecified,
            modifier = Modifier.size(17.dp)
        )
        Text(
            text = text,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = Color(0xFFA54E32),
            modifier = Modifier.weight(1f)
        )
        Icon(
            painter = painterResource(id = R.drawable.right_arrow),
            contentDescription = null,
            tint = Color.Unspecified,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
fun DeleteCollectionDialog(
    collectionName: String,
    isError: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        DeleteCollectionDialogContent(
            collectionName = collectionName,
            isError = isError,
            onConfirm = onConfirm,
            onDismiss = onDismiss
        )
    }
}

@Composable
fun DeleteCollectionDialogContent(
    collectionName: String,
    isError: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = Color(0xFFFFF9F5),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.back_button),
                    contentDescription = null,
                    tint = Color.Unspecified,
                    modifier = Modifier.size(40.dp)
                )
                Text(
                    text = "Удалить коллекцию «$collectionName»?",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF352A26),
                    lineHeight = 26.sp,
                    modifier = Modifier.weight(1f)
                )
            }

            Text(
                text = "Вы действительно хотите удалить коллекцию «$collectionName»? " +
                        "Коллекция и её элементы будут удалены. " +
                        "Статусы, прогресс, оценки и отзывы об объектах сохранятся. " +
                        "Это действие нельзя отменить.",
                fontSize = 14.sp,
                color = Color(0xFF352A26),
                lineHeight = 22.sp
            )

            if (isError) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFFFFF0EB))
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.triangle_alert),
                        contentDescription = null,
                        tint = Color.Unspecified,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Не удалось удалить коллекцию. Попробуйте позже",
                        fontSize = 13.sp,
                        color = Color(0xFFA54E32),
                        lineHeight = 19.sp
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                CollectionPrimaryButton(text = "Удалить", onClick = onConfirm)
                CollectionSecondaryButton(text = "Отмена", onClick = onDismiss)
            }
        }
    }
}

@Composable
fun CollectionPrimaryButton(
    text: String,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color(0xFFA6541F)
        ),
        shape = RoundedCornerShape(12.dp)
    ) {
        Text(text = text)
    }
}

@Composable
private fun CollectionSecondaryButton(
    text: String,
    onClick: () -> Unit
) {
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color(0xFFFFE8DA)
        ),
        shape = RoundedCornerShape(12.dp)
    ) {
        Text(
            text = text,
            color = Color(0xFFA6541F),
            fontWeight = FontWeight.Bold
        )
    }
}
