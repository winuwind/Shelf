package ru.shelf.client.android.ui.screens.objects

import android.widget.Space
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.Preview
import coil.compose.AsyncImage
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.viewmodel.compose.viewModel
import ru.shelf.client.android.R
import ru.shelf.client.android.data.ApplicationStatus
import ru.shelf.client.android.data.CURRENT_USER_ID
import ru.shelf.client.android.data.CatalogObject
import ru.shelf.client.android.data.Collection
import ru.shelf.client.android.data.CollectionVisibility
import ru.shelf.client.android.data.Rating
import ru.shelf.client.android.data.Review
import ru.shelf.client.android.ui.components.BannerType
import ru.shelf.client.android.ui.components.FloatingNotificationBannerHost
import ru.shelf.client.android.ui.theme.ShelfTheme
import ru.shelf.client.android.ui.viewModels.ObjectViewModel
import kotlin.collections.List

@Composable
fun ObjectDetailScreen(
    previousScreenName: String = "Лента",
    objectId: String = "1",
    isAuthorized: Boolean = true,
    viewModel: ObjectViewModel = viewModel(),
    onBackClick: () -> Unit = {},
    onCreateCollectionClick: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsState()

    LaunchedEffect(objectId, isAuthorized) {
        viewModel.loadObject(objectId)
        viewModel.setAuthorized(isAuthorized)
    }

    ObjectDetailContent(
        previousScreenName = previousScreenName,
        catalogObject = uiState.catalogObject,
        isAuthorized = uiState.isAuthorized,
        userStatus = uiState.userStatus,
        userProgress = uiState.userProgress,
        selectedCollectionId = uiState.userCollectionId,
        myCollections = uiState.userCollections,
        userRating = uiState.userRating,
        reviews = uiState.reviews,
        ratings = uiState.ratings,
        bannerNotification = uiState.bannerNotification,
        typeBanner = uiState.bannerType,
        isAddCollectionShown = uiState.isAddCollectionShown,
        isRateDialogShown = uiState.isRateDialogShown,
        isUpdateStatusShown = uiState.isStatusChangeShown,
        isDialogRemoveStatusShown = uiState.isStatusRemoveDialogShown,
        isDialogRemoveRatingShown = uiState.isRatingRemoveDialogShown,
        isDialogRemoveReviewShown = uiState.isRatingRemoveReviewShown,
        isUpdateProgressShown = uiState.isProgressChangeShown,
        isAddReviewDialogShown = uiState.isAddReviewDialogShown,
        isEditReviewDialogShown = uiState.isEditReviewDialogShown,
        isMyReviewExist = uiState.myReviewExist,
        selectedRatingInDialog = uiState.selectedRatingInDialog,
        draftReviewText = uiState.draftReviewText,
        onBackClick = onBackClick,
        onStatusUpdate = { viewModel.onUpdateUserStatus() },
        onDismissStatusUpdate = { viewModel.onUpdateUserStatusDismiss() },
        onStatusToggle = { viewModel.toggleUserStatus(it) },
        onSetStatus = { viewModel.onSetStatus(it) },
        onRemoveStatusDialog = { viewModel.onRemoveStatusDialog() },
        onDismissRemoveStatusDialog = { viewModel.onDismissRemoveStatusDialog() },
        onProgressUpdate = { viewModel.onUpdateProgress() },
        onDismissProgressUpdate = { viewModel.onUpdateProgressDismiss() },
        onSetProgress = { viewModel.setUserProgress(it) },
        onRatingClick = { viewModel.openRateDialog() },
        onRemoveRatingClick = { viewModel.removeRating() },
        onAddCollectionClick = { viewModel.openCollectionDialog() },
        onAddReviewClick = { viewModel.openAddReviewDialog() },
        onEditReviewClick = { viewModel.openEditReviewDialog() },
        onRemoveReview = { viewModel.removeReview() },
        onRemoveReviewClick = { viewModel.onRemoveReviewDialog() },
        onDismissBanner = { viewModel.dismissBanner() },
        onDismissCollectionDialog = { viewModel.closeCollectionDialog() },
        onDismissRateDialog = { viewModel.closeRateDialog() },
        onDismissAddReviewDialog = { viewModel.closeAddReviewDialog() },
        onDismissEditReviewDialog = { viewModel.closeEditReviewDialog() },
        onDismissRemoveReviewDialog = { viewModel.onDismissRemoveReviewDialog() },
        onSelectRatingInDialog = { viewModel.selectRatingInDialog(it) },
        onConfirmRating = { viewModel.confirmRating() },
        onResetRating = { viewModel.resetRating() },
        onDismissRemoveRatingDialog = { viewModel.dismissRatingRemove() },
        onDraftReviewTextChange = { viewModel.onDraftReviewTextChange(it) },
        onConfirmAddReview = { viewModel.confirmAddReview() },
        onConfirmEditReview = { viewModel.confirmEditReview() },
        onToggleCollectionSelection = { viewModel.toggleCollectionSelection(it) },
        onConfirmCollectionSelection = { viewModel.confirmCollectionSelection() },
        onNumberException = { viewModel.onNumberException() },
        onCreateCollectionClick = onCreateCollectionClick
    )
}

@Composable
fun ObjectDetailContent(
    previousScreenName: String = "Лента",
    catalogObject: CatalogObject,
    myCollections: List<Collection>,
    isAuthorized: Boolean,
    userStatus: String?,
    userProgress: Int?,
    userRating: Int?,
    selectedCollectionId: String?,
    reviews: List<Review>,
    ratings: List<Rating>,
    bannerNotification: String?,
    typeBanner: BannerType?,
    isAddCollectionShown: Boolean,
    isRateDialogShown: Boolean,
    isUpdateStatusShown: Boolean,
    isDialogRemoveStatusShown: Boolean,
    isDialogRemoveRatingShown: Boolean,
    isDialogRemoveReviewShown: Boolean,
    isUpdateProgressShown: Boolean,
    isAddReviewDialogShown: Boolean,
    isEditReviewDialogShown: Boolean,
    isMyReviewExist: Boolean,
    selectedRatingInDialog: Int,
    draftReviewText: String,
    onBackClick: () -> Unit,
    onStatusUpdate: () -> Unit,
    onDismissStatusUpdate: () -> Unit,
    onStatusToggle: (String) -> Unit,
    onSetStatus: (String?) -> Unit,
    onRemoveStatusDialog: () -> Unit,
    onDismissRemoveStatusDialog: () -> Unit,
    onProgressUpdate: () -> Unit,
    onDismissProgressUpdate: () -> Unit,
    onSetProgress: (Int) -> Unit,
    onRatingClick: () -> Unit,
    onRemoveRatingClick: () -> Unit,
    onAddCollectionClick: () -> Unit,
    onAddReviewClick: () -> Unit,
    onEditReviewClick: () -> Unit,
    onRemoveReviewClick: () -> Unit,
    onRemoveReview: () -> Unit,
    onDismissBanner: () -> Unit,
    onDismissCollectionDialog: () -> Unit,
    onDismissRateDialog: () -> Unit,
    onDismissAddReviewDialog: () -> Unit,
    onDismissEditReviewDialog: () -> Unit,
    onDismissRemoveReviewDialog: () -> Unit,
    onSelectRatingInDialog: (Int) -> Unit,
    onConfirmRating: () -> Unit,
    onResetRating: () -> Unit,
    onDismissRemoveRatingDialog: () -> Unit,
    onDraftReviewTextChange: (String) -> Unit,
    onConfirmAddReview: () -> Unit,
    onConfirmEditReview: () -> Unit,
    onToggleCollectionSelection: (String) -> Unit,
    onConfirmCollectionSelection: () -> Unit,
    onNumberException: () -> Unit,
    onCreateCollectionClick: () -> Unit
) {
    var activeBanner by remember(bannerNotification) { mutableStateOf(bannerNotification) }

    if (isRateDialogShown) {
        RateObjectDialog(
            selectedRating = selectedRatingInDialog,
            onSelectRating = onSelectRatingInDialog,
            onDismiss = onDismissRateDialog,
            onConfirm = onConfirmRating
        )
    } else if (isAddReviewDialogShown) {
        AddReviewDialog(
            reviewText = draftReviewText,
            onReviewTextChange = onDraftReviewTextChange,
            onDismiss = onDismissAddReviewDialog,
            onConfirm = onConfirmAddReview,
            isEdit = false
        )
    } else if (isEditReviewDialogShown) {
        AddReviewDialog(
            reviewText = draftReviewText,
            onReviewTextChange = onDraftReviewTextChange,
            onDismiss = onDismissEditReviewDialog,
            onConfirm = onConfirmEditReview,
            isEdit = true
        )
    } else if (isDialogRemoveStatusShown) {
        RemoveDialog(
            title = "Убрать статус",
            description = "Статус будет удалён. Сохранённый прогресс останется.",
            onConfirm = { onSetStatus(null) },
            onDismiss = onDismissRemoveStatusDialog
        )
    } else if (isDialogRemoveRatingShown) {
        RemoveDialog(
            title = "Удалить оценку",
            description = "Ваша оценка будет удалена из всех коллекций и больше не будет учитываться в средней оценке этого объекта.",
            onConfirm = onResetRating,
            onDismiss = onDismissRemoveRatingDialog
        )
    } else if (isDialogRemoveReviewShown) {
        RemoveDialog(
            title = "Удалить отзыв",
            description = "Ваш отзыв на \"${catalogObject.title}\" будет удален.",
            onConfirm = onRemoveReview,
            onDismiss = onDismissRemoveReviewDialog
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFFFF9F5))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier
                    .clickable { onBackClick() }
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
                    text = previousScreenName,
                    fontSize = 14.sp,
                    color = Color(0xFFA54E32),
                    fontWeight = FontWeight.Medium
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Об объекте",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF352A26)
            )

            Spacer(modifier = Modifier.height(16.dp))

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f),
                contentPadding = PaddingValues(vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .width(140.dp)
                                .height(200.dp),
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

                        Spacer(modifier = Modifier.width(16.dp))

                        Column(
                            modifier = Modifier.weight(1f),
                        )
                        {
                            Text(
                                text = catalogObject.category.name.uppercase(),
                                fontSize = 14.sp,
                                color = Color(0xFFA54E32),
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = catalogObject.title,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF352A26),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                item {
                    Text(
                        text = catalogObject.description,
                        fontSize = 14.sp,
                        color = Color(0xFF5A4A42),
                        lineHeight = 20.sp
                    )
                }

                item {
                    Surface(
                        modifier = Modifier
                            .wrapContentSize(),
                        shape = RoundedCornerShape(16.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, Color(0xFFEEDFD6))
                    ) {
                        if (catalogObject.rating != null) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.Start,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.object_rating),
                                    contentDescription = null,
                                    tint = Color.Unspecified
                                )

                                Column(
                                    modifier = Modifier.padding(start = 8.dp)
                                ) {
                                    val formattedRating =
                                        catalogObject.rating.toString().replace('.', ',')

                                    Text(
                                        text = "$formattedRating / 10",
                                        fontSize = 24.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF352A26),
                                    )
                                    Text(
                                        text = "Полка - ${catalogObject.ratingsCount} действующих оценок",
                                        fontSize = 12.sp,
                                        color = Color(0xFF84736B)
                                    )
                                }
                            }
                        } else {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.Start,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.object_rating),
                                    contentDescription = null,
                                    tint = Color.Unspecified
                                )

                                Column(
                                    modifier = Modifier.padding(start = 8.dp)
                                ) {
                                    Text(
                                        text = "Нет оценок",
                                        fontSize = 24.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF352A26),
                                    )
                                    Text(
                                        text = "Станьте первым, кто оценит",
                                        fontSize = 12.sp,
                                        color = Color(0xFF84736B)
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                    }
                }

                item {
                    if (isAddCollectionShown) {
                        Spacer(modifier = Modifier.height(13.dp))
                        Column(
                            modifier = Modifier
                                .fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(20.dp),
                            horizontalAlignment = Alignment.Start
                        ) {
                            Text(
                                text = "В какую коллекцию добавить?",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF352A26)
                            )

                            if (myCollections.isNotEmpty()) {
                                Text(
                                    text = "Показаны только ваши коллекции",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Normal,
                                    color = Color(0xFF84736B)
                                )

                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                )
                                {
                                    myCollections.forEach { collection ->
                                        CollectionItem(
                                            collection = collection,
                                            isSelected = collection.id == selectedCollectionId,
                                            onSelect = onToggleCollectionSelection
                                        )
                                    }
                                }

                                Button(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp),
                                    shape = RoundedCornerShape(14.dp),
                                    onClick = onConfirmCollectionSelection,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFFDE6B3B)
                                    )
                                ) {
                                    Text(
                                        text = "Добавить в выбранную коллекцию",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White
                                    )
                                }

                                Button(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp),
                                    shape = RoundedCornerShape(14.dp),
                                    onClick = onCreateCollectionClick,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFFFFE8DA)
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            modifier = Modifier.weight(1f),

                                            ) {
                                            Icon(
                                                painter = painterResource(R.drawable.plus),
                                                contentDescription = null,
                                                tint = Color.Unspecified
                                            )
                                            Spacer(modifier = Modifier.weight(1f))
                                        }

                                        Text(
                                            "Создать коллекцию",
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color(0xFFA54E32)
                                        )

                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }

                                Button(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp),
                                    shape = RoundedCornerShape(14.dp),
                                    onClick = onDismissCollectionDialog,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFFFFE8DA)
                                    )
                                ) {
                                    Text(
                                        text = "Отмена",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color(0xFFA54E32)
                                    )
                                }
                            } else {
                                Spacer(modifier = Modifier.height(12.dp))

                                Icon(
                                    painter = painterResource(R.drawable.object_collection_empty),
                                    contentDescription = null,
                                    tint = Color.Unspecified
                                )

                                Text(
                                    text = "У вас пока нет коллекций",
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFF352A26),
                                    textAlign = TextAlign.Center
                                )

                                Text(
                                    text = "Создайте первую коллекцию, чтобы сохранить этот объект.",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Normal,
                                    color = Color(0xFF84736B),
                                    textAlign = TextAlign.Center
                                )

                                Button(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp),
                                    shape = RoundedCornerShape(14.dp),
                                    onClick = onCreateCollectionClick,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFFDE6B3B)
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            modifier = Modifier.weight(1f),

                                            ) {
                                            Icon(
                                                painter = painterResource(R.drawable.plus),
                                                contentDescription = null,
                                                tint = Color.White
                                            )
                                            Spacer(modifier = Modifier.weight(1f))
                                        }

                                        Text(
                                            "Создать коллекцию",
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color.White
                                        )

                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }

                                Button(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp),
                                    shape = RoundedCornerShape(14.dp),
                                    onClick = onDismissCollectionDialog,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFFFFE8DA)
                                    )
                                ) {
                                    Text(
                                        text = "Отмена",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color(0xFFA54E32)
                                    )
                                }
                            }
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0xFFDE6B3B)),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clickable(onClick = { onAddCollectionClick() })
                                    .padding(vertical = 16.dp, horizontal = 16.dp)
                                    .background(Color.Transparent),
                                horizontalArrangement = Arrangement.Center,

                                ) {
                                Box(
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.plus),
                                        contentDescription = null,
                                        tint = Color.White
                                    )
                                }


                                Text(
                                    "Добавить в коллекцию",
                                    color = Color.White,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold
                                )

                                Spacer(
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                if (isAuthorized) {
                    item {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            border = BorderStroke(1.dp, Color(0xFFEEDFD6))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(all = 16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth(),
                                    horizontalArrangement = Arrangement.Start,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.object_rating),
                                        contentDescription = null,
                                        tint = Color.Unspecified
                                    )

                                    Column(
                                        modifier = Modifier.padding(start = 8.dp)
                                    ) {
                                        Text(
                                            text = "Моя оценка",
                                            fontSize = 12.sp,
                                            color = Color(0xFF84736B)
                                        )
                                        var rating = ""
                                        var colorRating = Color.White

                                        if (userRating != null) {
                                            rating = "$userRating / 10"
                                            colorRating = Color(0xFFA54E32)
                                        } else {
                                            rating = "Не оценено"
                                            colorRating = Color(0xFF84736B)
                                        }
                                        Text(
                                            text = rating,
                                            fontSize = 24.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = colorRating,
                                        )
                                    }
                                }

                                if (userRating != null) {
                                    Button(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(50.dp),
                                        shape = RoundedCornerShape(14.dp),
                                        onClick = onRatingClick,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = Color(
                                                0xFFFFE8DA
                                            )
                                        )
                                    ) {
                                        Text(
                                            "Изменить оценку",
                                            color = Color(0xFFA54E32),
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }

                                    Button(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(50.dp),
                                        shape = RoundedCornerShape(14.dp),
                                        onClick = onRemoveRatingClick,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = Color(
                                                0xFFFFE8DA
                                            )
                                        )
                                    ) {
                                        Text(
                                            "Удалить оценку",
                                            color = Color(0xFFA54E32),
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                } else {
                                    Button(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .height(50.dp),
                                        shape = RoundedCornerShape(14.dp),
                                        onClick = onRatingClick,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = Color(
                                                0xFFFFE8DA
                                            )
                                        )
                                    ) {
                                        Text(
                                            "Оценить объект",
                                            color = Color(0xFFA54E32),
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        border = BorderStroke(1.dp, Color(0xFFEEDFD6))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(all = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)

                        ) {
                            Text(
                                "Внешние оценки",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF352A26)
                            )

                            LazyRow(
                                modifier = Modifier,
                                horizontalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                items(ratings) { rating ->
                                    RatingCard(rating)
                                }
                            }
                        }
                    }
                }
                if (isAuthorized) {
                    if (catalogObject.category.listAvailableStatus.isNotEmpty()) {
                        if (isUpdateStatusShown) {
                            item {
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth(),
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = Color.White),
                                    border = BorderStroke(1.dp, Color(0xFFEEDFD6))
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(all = 16.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            "Что-то поменялось? Выберите новый статус:",
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.Normal,
                                            color = Color(0xFF84736B)
                                        )

                                        Column(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            catalogObject.category.listAvailableStatus.forEach { status ->
                                                StatusItem(
                                                    status = status,
                                                    isSelected = status == userStatus,
                                                    onSelect = onStatusToggle
                                                )
                                            }
                                        }

                                        Button(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .height(50.dp),
                                            shape = RoundedCornerShape(14.dp),
                                            onClick = { onSetStatus(userStatus) },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = Color(
                                                    0xFFFFE8DA
                                                )
                                            )
                                        ) {
                                            Text(
                                                "Сохранить статус",
                                                color = Color(0xFFA54E32),
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }

                                        Button(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .height(50.dp),
                                            shape = RoundedCornerShape(14.dp),
                                            onClick = onRemoveStatusDialog,
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = Color(
                                                    0xFFFFE8DA
                                                )
                                            )
                                        ) {
                                            Text(
                                                "Убрать статус",
                                                color = Color(0xFFA54E32),
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }

                                        Button(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .height(50.dp),
                                            shape = RoundedCornerShape(14.dp),
                                            onClick = onDismissStatusUpdate,
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = Color(
                                                    0xFFFFE8DA
                                                )
                                            )
                                        ) {
                                            Text(
                                                "Отмена",
                                                color = Color(0xFFA54E32),
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                }
                            }
                        } else {
                            if (userStatus != null) {
                                item {
                                    Card(
                                        modifier = Modifier
                                            .fillMaxWidth(),
                                        shape = RoundedCornerShape(16.dp),
                                        colors = CardDefaults.cardColors(containerColor = Color.White),
                                        border = BorderStroke(1.dp, Color(0xFFEEDFD6))
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(all = 16.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                "Мой статус",
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Normal,
                                                color = Color(0xFF84736B)
                                            )

                                            Text(
                                                userStatus,
                                                fontSize = 21.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = Color(0xFFA54E32)
                                            )

                                            Button(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .height(50.dp),
                                                shape = RoundedCornerShape(14.dp),
                                                onClick = onStatusUpdate,
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = Color(
                                                        0xFFFFE8DA
                                                    )
                                                )
                                            ) {
                                                Text(
                                                    "Изменить статус",
                                                    color = Color(0xFFA54E32),
                                                    fontSize = 14.sp,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }

                                            Button(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .height(50.dp),
                                                shape = RoundedCornerShape(14.dp),
                                                onClick = onRemoveStatusDialog,
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = Color(
                                                        0xFFFFE8DA
                                                    )
                                                )
                                            ) {
                                                Text(
                                                    "Убрать статус",
                                                    color = Color(0xFFA54E32),
                                                    fontSize = 14.sp,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }
                                        }
                                    }
                                }
                            } else {
                                item {
                                    Card(
                                        modifier = Modifier
                                            .fillMaxWidth(),
                                        shape = RoundedCornerShape(16.dp),
                                        colors = CardDefaults.cardColors(containerColor = Color.White),
                                        border = BorderStroke(1.dp, Color(0xFFEEDFD6))
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(all = 16.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                "Мой статус",
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Normal,
                                                color = Color(0xFF84736B)
                                            )

                                            Text(
                                                "Не установлен",
                                                fontSize = 21.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = Color(0xFF84736B)
                                            )

                                            Button(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .height(50.dp),
                                                shape = RoundedCornerShape(14.dp),
                                                onClick = onStatusUpdate,
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = Color(
                                                        0xFFFFE8DA
                                                    )
                                                )
                                            ) {
                                                Text(
                                                    "Изменить статус",
                                                    color = Color(0xFFA54E32),
                                                    fontSize = 14.sp,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (catalogObject.category.isProgressAvailable) {
                        item {
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = Color.White),
                                border = BorderStroke(1.dp, Color(0xFFEEDFD6))
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(all = 16.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        "Текущий прогресс",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Normal,
                                        color = Color(0xFF84736B)
                                    )

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    )
                                    {
                                        Text(
                                            "${userProgress ?: 0} из ${catalogObject.limitProgress} ${catalogObject.category.unitProgress}",
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color(0xFF352A26)
                                        )

                                        Text(
                                            "${(userProgress ?: 0) * 100 / (catalogObject.limitProgress ?: 100)}%",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Normal,
                                            color = Color(0xFF84736B)
                                        )
                                    }

                                    LinearProgressIndicator(
                                        progress = {
                                            (userProgress
                                                ?: 0).toFloat() / (catalogObject.limitProgress
                                                ?: 100).toFloat()
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(8.dp)
                                            .clip(RoundedCornerShape(50)),
                                        color = Color(0xFFDE6B3B),
                                        trackColor = Color(0xFFFFE8DA),
                                        gapSize = 0.dp,
                                        drawStopIndicator = {}
                                    )

                                    if (isUpdateProgressShown) {
                                        Text(
                                            "Установите прогресс",
                                            fontSize = 20.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color(0xFF352A26)
                                        )
                                        var chosen by rememberSaveable { mutableStateOf(false) }
                                        var progressPercent by rememberSaveable {
                                            mutableStateOf(
                                                ((userProgress
                                                    ?: 0) * 100 / (catalogObject.limitProgress
                                                    ?: 100))
                                            )
                                        }
                                        var progress by rememberSaveable {
                                            mutableStateOf(
                                                userProgress ?: 0
                                            )
                                        }

                                        var line by rememberSaveable { mutableStateOf(if (chosen) progressPercent.toString() else progress.toString()) }


                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth(),

                                            ) {
                                            Button(
                                                modifier = Modifier
                                                    .weight(1f),
                                                shape = RoundedCornerShape(14.dp),
                                                onClick = {
                                                    if (chosen) {
                                                        chosen = false
                                                        line = progress.toString()
                                                    }
                                                },
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = if (chosen) Color.White else Color(
                                                        0xFFFFE8DA
                                                    )
                                                )
                                            ) {
                                                Text(
                                                    "Единицы",
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.Normal,
                                                    color = Color(0xFFA54E32)
                                                )
                                            }
                                            Button(
                                                modifier = Modifier
                                                    .weight(1f),
                                                shape = RoundedCornerShape(14.dp),
                                                onClick = {
                                                    if (!chosen) {
                                                        line = progressPercent.toString()
                                                        chosen = true
                                                    }
                                                },
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = if (!chosen) Color.White else Color(
                                                        0xFFFFE8DA
                                                    )
                                                )
                                            ) {
                                                Text(
                                                    "Проценты",
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.Normal,
                                                    color = Color(0xFFA54E32)
                                                )
                                            }
                                        }

                                        Text(
                                            "Прогресс, ${if (chosen) "%" else catalogObject.category.unitProgress}",
                                            color = Color(0xFF352A26),
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Medium
                                        )


                                        val inputTextStyle = TextStyle(
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Normal,
                                            color = Color(0xFF352A26)
                                        )

                                        OutlinedTextField(
                                            value = line,
                                            onValueChange = {
                                                try {
                                                    var x = if (it.isNotEmpty()) it.toInt() else 0

                                                    if (chosen) {
                                                        progressPercent = x
                                                        progress = (catalogObject.limitProgress
                                                            ?: 100) * progressPercent / 100
                                                    } else {
                                                        progress = x
                                                        progressPercent = (progress
                                                                * 100 / (catalogObject.limitProgress
                                                            ?: 100))
                                                    }

                                                    if (progress > (catalogObject.limitProgress
                                                            ?: 100) || progress < 0 || progressPercent > 100 || progressPercent < 0
                                                    ) {
                                                        x = line.toInt()
                                                        if (chosen) {
                                                            progressPercent = x
                                                            progress = (catalogObject.limitProgress
                                                                ?: 100) * progressPercent / 100
                                                        } else {
                                                            progress = x
                                                            progressPercent = (progress
                                                                    * 100 / (catalogObject.limitProgress
                                                                ?: 100))
                                                        }
                                                    } else {
                                                        line = it
                                                    }
                                                } catch (_: NumberFormatException) {
                                                    if (it.isNotEmpty()) {
                                                        onNumberException()
                                                    }
                                                }
                                            },
                                            placeholder = {
                                                Text(
                                                    "Введите число от 0 до ${if (chosen) 100 else catalogObject.limitProgress ?: 100}",
                                                    color = Color(0xFF84736B)
                                                )
                                            },
                                            textStyle = inputTextStyle,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(52.dp),
                                            shape = RoundedCornerShape(12.dp),
                                            colors = OutlinedTextFieldDefaults.colors(
                                                focusedBorderColor = Color(0xFFF5C4A8),
                                                unfocusedBorderColor = Color(0xFFF5C4A8),
                                                focusedContainerColor = Color.White,
                                                unfocusedContainerColor = Color.White,
                                                focusedTextColor = Color(0xFF352A26),
                                                unfocusedTextColor = Color(0xFF352A26)
                                            ),
                                            singleLine = true
                                        )

                                        Button(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .height(50.dp),
                                            shape = RoundedCornerShape(14.dp),
                                            onClick = { onSetProgress(progress) },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = Color(
                                                    0xFFDE6B3B
                                                )
                                            )
                                        ) {
                                            Text(
                                                "Сохранить прогресс",
                                                color = Color.White,
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }

                                        Button(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .height(50.dp),
                                            shape = RoundedCornerShape(14.dp),
                                            onClick = onDismissProgressUpdate,
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = Color(
                                                    0xFFFFE8DA
                                                )
                                            )
                                        ) {
                                            Text(
                                                "Отмена",
                                                color = Color(0xFFA54E32),
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    } else {
                                        Button(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .height(50.dp),
                                            shape = RoundedCornerShape(14.dp),
                                            onClick = onProgressUpdate,
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = Color(
                                                    0xFFFFE8DA
                                                )
                                            )
                                        ) {
                                            Text(
                                                "Изменить прогресс",
                                                color = Color(0xFFA54E32),
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Отзывы",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF352A26)
                        )
                        Text(
                            text = "${catalogObject.reviewsCount}",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Normal,
                            color = Color(0xFF84736B)
                        )
                    }
                }


                if (catalogObject.reviewsCount == 0) {
                    item {
                        Column(
                            modifier = Modifier,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Spacer(modifier = Modifier.height(32.dp))

                            Icon(
                                painter = painterResource(R.drawable.object_review_unavailable),
                                contentDescription = null,
                                tint = Color.Unspecified
                            )

                            Spacer(modifier = Modifier.height(16.dp))

                            Text(
                                text = "У этого объекта пока нет отзывов",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF352A26)
                            )

                            Spacer(modifier = Modifier.height(16.dp))

                            Text(
                                text = "Расскажите о своих впечатлениях первым",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Normal,
                                color = Color(0xFF84736B)
                            )

                            Spacer(modifier = Modifier.height(32.dp))
                        }
                    }
                }

                if (isAuthorized) {
                    item {
                        if (isMyReviewExist) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .height(50.dp),
                                    shape = RoundedCornerShape(14.dp),
                                    onClick = onEditReviewClick,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(
                                            0xFFFFE8DA
                                        )
                                    )
                                ) {
                                    Text(
                                        "Редактировать отзыв",
                                        color = Color(0xFFA54E32),
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }

                                Button(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .height(50.dp),
                                    shape = RoundedCornerShape(14.dp),
                                    onClick = onRemoveReviewClick,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(
                                            0xFFFFE8DA
                                        )
                                    )
                                ) {
                                    Text(
                                        "Удалить отзыв",
                                        color = Color(0xFFA54E32),
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        } else {
                            Button(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp),
                                onClick = onAddReviewClick,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(
                                        0xFFDE6B3B
                                    )
                                )
                            ) {
                                Text(
                                    text = "Написать отзыв",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }

                items(reviews) { review ->
                    ReviewCard(
                        review = review
                    )
                }
            }
        }

        FloatingNotificationBannerHost(
            modifier = Modifier.align(Alignment.TopCenter),
            message = activeBanner,
            typeError = typeBanner ?: BannerType.Success,
            onDismiss = {
                activeBanner = null
                onDismissBanner()
            }
        )
    }
}

@Composable
fun CollectionItem(
    collection: Collection,
    isSelected: Boolean,
    onSelect: (String) -> Unit
) {
    val backgroundColor = if (isSelected) Color(0xFFFFF1E8) else Color.White
    val borderColor = if (isSelected) Color(0xFFDE6B3B) else Color(0xFFEEDFD6)
    val contentColor = Color(0xFF352A26)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(68.dp)
            .clickable { onSelect(collection.id) },
        shape = RoundedCornerShape(14.dp),
        color = backgroundColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(all = 14.dp),
            verticalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Start
            ) {
                Row(
                    modifier = Modifier,
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Start
                ) {
                    RadioButton(
                        selected = isSelected,
                        onClick = { onSelect(collection.id) },
                        colors = RadioButtonDefaults.colors(
                            selectedColor = Color(0xFF352A26),
                            unselectedColor = Color(0xFF352A26)
                        ),
                        modifier = Modifier.size(20.dp),
                    )

                    Spacer(modifier = Modifier.width(8.dp))

                    Text(
                        text = collection.name,
                        fontSize = 15.sp,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        color = contentColor
                    )
                }

                Spacer(modifier = Modifier.weight(1f))

                Text(
                    text = collection.visibility.name,
                    fontSize = 10.sp,
                    fontStyle = FontStyle.Normal,
                    color = Color(0xFF84736B)
                )
            }

            var str = "объектов"
            if (collection.countObject % 10 == 1 && collection.countObject % 100 != 11) {
                str = "объект"
            } else if (collection.countObject % 10 in 2..4 && collection.countObject % 100 !in 12..14) {
                str = "объекта"
            }

            Text(
                text = "${collection.countObject} $str",
                fontSize = 10.sp,
                fontWeight = FontWeight.Normal,
                color = Color(0xFF84736B)
            )
        }
    }
}

@Composable
fun StatusItem(
    status: String,
    isSelected: Boolean,
    onSelect: (String) -> Unit
) {
    val backgroundColor = if (isSelected) Color(0xFFFFF1E8) else Color.White
    val borderColor = if (isSelected) Color(0xFFDE6B3B) else Color(0xFFEEDFD6)
    val contentColor = Color(0xFF352A26)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable { onSelect(status) },
        shape = RoundedCornerShape(12.dp),
        color = backgroundColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RadioButton(
                selected = isSelected,
                onClick = { onSelect(status) },
                colors = RadioButtonDefaults.colors(
                    selectedColor = Color(0xFF352A26),
                    unselectedColor = Color(0xFF352A26)
                )
            )

            Spacer(modifier = Modifier.width(8.dp))

            Text(
                text = status,
                fontSize = 15.sp,
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                color = contentColor
            )
        }
    }
}

@Composable
fun RatingCard(
    rating: Rating
) {
    Card(
        modifier = Modifier
            .fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF1E8)),
        border = BorderStroke(1.dp, Color(0xFFEEDFD6)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(all = 12.dp),

            ) {
            Text(
                rating.platformName,
                color = Color(0xFFA54E32),
                fontSize = 12.sp,
                fontWeight = FontWeight.Normal
            )

            Text(
                "${rating.rating} / 10",
                fontSize = 24.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFF352A26)
            )

            Text(
                "Шкала от 0 до 10",
                fontSize = 11.sp,
                fontWeight = FontWeight.Normal,
                color = Color(0xFF84736B)
            )
        }
    }
}

@Composable
fun ReviewCard(
    review: Review
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, Color(0xFFEEDFD6))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AsyncImage(
                        model = null,
                        contentDescription = review.authorName,
                        placeholder = painterResource(id = R.drawable.standard_avatar),
                        error = painterResource(id = R.drawable.standard_avatar),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                    )

                    Column(
                        modifier = Modifier,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = review.authorName,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFFA54E32),
                            textDecoration = TextDecoration.Underline
                        )

                        if (review.id == CURRENT_USER_ID) {
                            Text(
                                text = "Ваш отзыв",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Normal,
                                color = Color(0xFF84736B)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = review.text,
                fontSize = 14.sp,
                fontWeight = FontWeight.Normal,
                color = Color(0xFF5A4A42)
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Опубликовано ${review.dateCreated}",
                fontSize = 11.sp,
                fontWeight = FontWeight.Normal,
                color = Color(0xFF84736B),
            )

            if (review.dateChanged != null) {
                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "Изменено ${review.dateChanged}",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Normal,
                    color = Color(0xFF84736B)
                )
            }
        }
    }
}

@Composable
fun RateObjectDialog(
    selectedRating: Int,
    onSelectRating: (Int) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF9F5)),
            border = BorderStroke(width = 1.dp, color = Color(0xFFEEDFD6)),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Ваша новая оценка",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF352A26)
                )
                Spacer(modifier = Modifier.height(20.dp))

                LazyRow(
                    modifier = Modifier,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items((0..5).toList()) { i ->
                        Column(
                            modifier = Modifier,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Card(
                                modifier = Modifier
                                    .size(52.dp)
                                    .clickable(onClick = { onSelectRating(i) }),
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (selectedRating == i) Color(0xFFDE6B3B) else Color.White
                                ),
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = if (selectedRating == i) Color(0xFFDE6B3B) else Color(
                                        0xFFEEDFD6
                                    )
                                )
                            )
                            {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        "$i",
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (selectedRating == i) Color.White else Color(
                                            0xFF352A26
                                        )
                                    )
                                }
                            }

                            if (i != 5) {
                                Card(
                                    modifier = Modifier
                                        .size(52.dp)
                                        .clickable(onClick = { onSelectRating(i + 6) }),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (selectedRating == i + 6) Color(
                                            0xFFDE6B3B
                                        ) else Color.White
                                    ),
                                    border = BorderStroke(
                                        width = 1.dp,
                                        color = if (selectedRating == i + 6) Color(0xFFDE6B3B) else Color(
                                            0xFFEEDFD6
                                        )
                                    )
                                )
                                {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize(),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            "${i + 6}",
                                            fontSize = 18.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (selectedRating == i + 6) Color.White else Color(
                                                0xFF352A26
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(66.dp),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = Color.White
                    ),
                    border = BorderStroke(width = 1.dp, color = Color(0xFFEEDFD6)),
                ) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "$selectedRating / 10",
                            fontSize = 28.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFFA54E32)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(20.dp))
                Button(
                    onClick = onConfirm,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDE6B3B)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Text(
                        "Сохранить оценку",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))
                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFE8DA)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Text(
                        "Отмена",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFFA54E32)
                    )
                }
            }
        }
    }
}

@Composable
fun RemoveDialog(
    title: String,
    description: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp),
            colors = CardDefaults.cardColors(
                containerColor = Color(0xFFFFF9F5),
            ),
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(width = 1.dp, color = Color(0xFFEEDFD6)),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(all = 24.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
                horizontalAlignment = Alignment.Start
            )
            {
                Text(
                    "$title?",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF352A26)
                )

                Text(
                    description,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Normal,
                    color = Color(0xFF84736B)
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                )
                {
                    Button(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        shape = RoundedCornerShape(14.dp),
                        onClick = onConfirm,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(
                                0xFFB44736
                            )
                        )
                    ) {
                        Text(
                            title,
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Button(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        shape = RoundedCornerShape(14.dp),
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(
                                0xFFFFE8DA
                            )
                        )
                    ) {
                        Text(
                            "Отмена",
                            color = Color(0xFFA54E32),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AddReviewDialog(
    reviewText: String,
    onReviewTextChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
    isEdit: Boolean
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp),
            colors = CardDefaults.cardColors(
                containerColor = Color(0xFFFFF9F5),
            ),
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(width = 1.dp, color = Color(0xFFEEDFD6)),
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = if (!isEdit) "Поделитесь впечатлениями!" else "Ваш отзыв",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Normal,
                    color = Color(0xFF84736B)
                )
                Spacer(modifier = Modifier.height(20.dp))
                Text(
                    text = "Текст отзыва *",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color(0xFF352A26)
                )
                OutlinedTextField(
                    value = reviewText,
                    onValueChange = onReviewTextChange,
                    placeholder = {
                        Text(
                            "Что вам понравилось? Что запомнилось?",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Normal,
                            color = Color(0xFF84736B)
                        )
                    },
                    textStyle = TextStyle(
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Normal,
                        color = Color(0xFF352A26)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color(0xFFEEDFD6),
                        unfocusedBorderColor = Color(0xFFEEDFD6),
                        disabledBorderColor = Color(0xFFEEDFD6),

                        focusedContainerColor = Color.White,
                        unfocusedContainerColor = Color.White,
                        disabledContainerColor = Color.White
                    )
                )
                Text(
                    "${reviewText.length} / 5000",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Normal,
                    color = Color(0xFF84736B),
                    textAlign = TextAlign.End
                )

                Spacer(modifier = Modifier.height(20.dp))
                Button(
                    onClick = onConfirm,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDE6B3B)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Text(
                        if (isEdit) "Сохранить изменения" else "Опубликовать",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))
                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFE8DA)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Text(
                        "Отмена",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFFA54E32)
                    )
                }
            }
        }
    }
}

@Composable
fun ObjectNotFoundScreen(
    namePreviousScreen: String,
    onBackClick: () -> Unit,
    onCatalogClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFFFF9F5))
            .padding(20.dp),
    ) {
        Row(
            modifier = Modifier
                .clickable { onBackClick() }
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
                text = namePreviousScreen,
                fontSize = 14.sp,
                color = Color(0xFFA54E32),
                fontWeight = FontWeight.Medium
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "Об объекте",
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF352A26)
        )

        Spacer(modifier = Modifier.height(20.dp))

        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(modifier = Modifier.height(32.dp))
            Box(
                modifier = Modifier,
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.object_unavailable),
                    contentDescription = null,
                    tint = Color.Unspecified
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "Объект недоступен",
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFF352A26),
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "Объект больше недоступен в каталоге. Невозможно опубликовать отзыв, оценить объект, добавить в коллекцию, изменить статус или прогресс.",
                fontSize = 14.sp,
                fontWeight = FontWeight.Normal,
                color = Color(0xFF84736B),
                textAlign = TextAlign.Center
            )
        }

        Spacer(modifier = Modifier.height(32.dp))

        Button(
            onClick = onCatalogClick,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDE6B3B)),
            shape = RoundedCornerShape(14.dp),
        ) {
            Text(
                text = "Перейти в каталог",
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color.White
            )
        }

        Spacer(modifier = Modifier.weight(1f))
    }
}

@Preview(name = "3. Экран: Объект не найден", showBackground = true)
@Composable
fun Preview_ObjectNotFound() {
    ShelfTheme {
        ObjectNotFoundScreen("Каталог", onBackClick = {}, onCatalogClick = {})
    }
}

@Preview(name = "4. Превью с viewModel", showBackground = true, heightDp = 2000)
@Composable
fun Preview_All() {
    ShelfTheme {
        ObjectDetailScreen {

        }
    }
}

@Preview(name = "5. Превью диалог удаления", showBackground = true)
@Composable
fun Preview_RemoveDialog() {
    ShelfTheme() {
        Box(
            modifier = Modifier.fillMaxSize()
        ) {

            RemoveDialog(
                title = "Удалить оценку",
                description = "Ваша оценка будет удалена из всех коллекций и больше не будет учитываться в средней оценке этого объекта.",
                onConfirm = {},
                onDismiss = {}
            )
        }
    }
}

@Preview(name = "6. Превью диалог оценки", showBackground = true, widthDp = 380)
@Composable
fun Preview_DialogRating() {
    ShelfTheme() {
        Box(
            modifier = Modifier.fillMaxSize()
        ) {

            RateObjectDialog(
                selectedRating = 7,
                onSelectRating = {},
                onConfirm = {},
                onDismiss = {}
            )
        }
    }
}

@Preview(name = "7. Кнопка выбора коллекции", showBackground = true, widthDp = 380)
@Composable
fun Preview_AddCollectionItem() {
    ShelfTheme() {
        Box(
            modifier = Modifier.fillMaxSize()
        ) {

            CollectionItem(
                collection = Collection("1", "Книги", visibility = CollectionVisibility.PUBLIC),
                isSelected = true,
                onSelect = {},
            )
        }
    }
}