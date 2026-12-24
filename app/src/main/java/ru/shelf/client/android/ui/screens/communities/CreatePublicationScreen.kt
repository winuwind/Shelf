package ru.shelf.client.android.ui.screens.communities

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import ru.shelf.client.android.R
import ru.shelf.client.android.data.CatalogObject
import ru.shelf.client.android.data.Collection
import ru.shelf.client.android.data.PublicationItem
import ru.shelf.client.android.data.PublicationRules
import ru.shelf.client.android.ui.theme.ShelfTheme
import ru.shelf.client.android.ui.viewModels.CreatePublicationUiState
import ru.shelf.client.android.ui.viewModels.CreatePublicationViewModel

@Composable
fun CreatePublicationScreen(
    communityId: String,
    currentUserId: String?,
    viewModel: CreatePublicationViewModel = viewModel(),
    onBackClick: () -> Unit = {},
    onSubmitSuccess: () -> Unit = {}
) {
    PublicationEditorScreen(communityId, currentUserId, false, viewModel, onBackClick, onSubmitSuccess)
}

@Composable
internal fun PublicationEditorScreen(
    communityId: String,
    currentUserId: String?,
    isSuggestion: Boolean,
    viewModel: CreatePublicationViewModel,
    onBackClick: () -> Unit,
    onSubmitSuccess: () -> Unit
) {
    LaunchedEffect(communityId, isSuggestion, currentUserId) {
        viewModel.load(communityId, isSuggestion, currentUserId)
    }

    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        viewModel.onImagePicked(context, uri)
    }

    CreatePublicationContent(
        uiState = uiState,
        onBackClick = { viewModel.showCancelDialog(true) },
        onTextChange = { viewModel.onTextChange(it) },
        onAddImageClick = {
            imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        },
        onRemoveImageClick = { viewModel.onRemoveImage(it) },
        onCatalogSearchQueryChange = { viewModel.onCatalogSearchQueryChange(it) },
        onAttachCatalogObject = { viewModel.onAttachCatalogObject(it) },
        onRemoveCatalogObject = { viewModel.onRemoveCatalogObject(it) },
        onToggleCollectionSelector = { viewModel.toggleCollectionSelector(it) },
        onAttachCollection = { viewModel.onAttachCollection(it) },
        onRemoveCollection = { viewModel.onRemoveCollection(it) },
        onAnonymousToggle = { viewModel.onAnonymousToggle(it) },
        onConfirmCancel = onBackClick,
        onDismissCancel = { viewModel.showCancelDialog(false) },
        onPublishClick = {
            viewModel.publish(context, onSuccess = onSubmitSuccess)
        }
    )
}

@Composable
fun CreatePublicationContent(
    uiState: CreatePublicationUiState,
    onBackClick: () -> Unit,
    onTextChange: (String) -> Unit,
    onAddImageClick: () -> Unit,
    onRemoveImageClick: (Int) -> Unit,
    onCatalogSearchQueryChange: (String) -> Unit,
    onAttachCatalogObject: (CatalogObject) -> Unit,
    onRemoveCatalogObject: (String) -> Unit,
    onToggleCollectionSelector: (Boolean?) -> Unit,
    onAttachCollection: (Collection) -> Unit,
    onRemoveCollection: (String) -> Unit,
    onAnonymousToggle: (Boolean) -> Unit,
    onConfirmCancel: () -> Unit,
    onDismissCancel: () -> Unit,
    onPublishClick: () -> Unit
) {
    val scrollState = rememberScrollState()

    if (uiState.isCancelDialogVisible) {
        CancelPublicationDialog(
            onDismiss = onDismissCancel,
            onConfirm = onConfirmCancel
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFFFF9F5))
            .verticalScroll(scrollState)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onBackClick() },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                painter = painterResource(id = R.drawable.back_arrow_to_certain_screen),
                contentDescription = "Назад",
                tint = Color.Unspecified,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = "Сообщество",
                fontSize = 14.sp,
                color = Color(0xFFA54E32)
            )
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = if (uiState.isSuggestion) "Предложить публикацию" else "Создать публикацию",
                fontSize = 24.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFF352A26),
                letterSpacing = (-0.5).sp
            )
            if (uiState.communityTitle.isNotEmpty()) {
                Text(
                    text = "Сообщество «${uiState.communityTitle}»",
                    fontSize = 13.sp,
                    color = Color(0xFF84736B)
                )
            }
        }

        if (uiState.isSuggestion && uiState.accessError == null) {
            Card(
                shape = RoundedCornerShape(10.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF0E5)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Публикация появится в сообществе после проверки",
                    fontSize = 12.sp,
                    color = Color(0xFF84736B),
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        val formError = uiState.accessError ?: uiState.generalError
        if (formError != null) {
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF0EB)),
                border = BorderStroke(1.dp, Color(0xFFEBC5B9)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = formError,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color(0xFFB44736),
                    modifier = Modifier.padding(14.dp)
                )
            }
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Текст публикации",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF352A26)
                )
                Text(
                    text = "${uiState.text.length}/${PublicationRules.MAX_TEXT_LENGTH}",
                    fontSize = 11.sp,
                    color = Color(0xFF84736B)
                )
            }

            OutlinedTextField(
                value = uiState.text,
                onValueChange = onTextChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 160.dp),
                placeholder = {
                    Text(
                        text = "О чём хотите рассказать участникам сообщества?",
                        fontSize = 14.sp,
                        color = Color(0xFF84736B)
                    )
                },
                isError = uiState.textError != null,
                shape = RoundedCornerShape(10.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = Color.White,
                    unfocusedContainerColor = Color.White,
                    errorContainerColor = Color.White,
                    focusedBorderColor = Color(0xFFEEDFD6),
                    unfocusedBorderColor = Color(0xFFEEDFD6),
                    errorBorderColor = Color(0xFFB44736),
                    focusedTextColor = Color(0xFF352A26),
                    unfocusedTextColor = Color(0xFF352A26),
                    errorTextColor = Color(0xFF352A26)
                )
            )

            if (uiState.textError != null) {
                Text(
                    text = uiState.textError,
                    fontSize = 12.sp,
                    color = Color(0xFFB44736)
                )
            }
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (uiState.imageUrls.isNotEmpty()) {
                Text(
                    text = "${uiState.imageUrls.size} / ${PublicationItem.MAX_IMAGES} файлов, каждое не более ${PublicationRules.MAX_IMAGE_SIZE_MB} МБ",
                    fontSize = 11.sp,
                    color = Color(0xFF84736B)
                )

                OptIn(ExperimentalLayoutApi::class)
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    uiState.imageUrls.forEachIndexed { index, imageUrl ->
                        PublicationImageThumbnail(
                            imageUrl = imageUrl,
                            index = index + 1,
                            onRemove = { onRemoveImageClick(index) }
                        )
                    }
                }
            }

            val canPickImage = uiState.imageUrls.size < PublicationItem.MAX_IMAGES &&
                !uiState.isCheckingImage && !uiState.isLoading
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (canPickImage) Color(0xFFFFE8DA) else Color(0xFFF5EEE8))
                    .clickable(enabled = canPickImage) { onAddImageClick() },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (uiState.isCheckingImage) "Проверяем изображение…" else "Добавить изображение",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (canPickImage) Color(0xFF352A26) else Color(0xFF84736B)
                )
            }

            if (uiState.imageUrls.isEmpty()) {
                Text(
                    text = "До ${PublicationItem.MAX_IMAGES} изображений, каждое не более ${PublicationRules.MAX_IMAGE_SIZE_MB} МБ",
                    fontSize = 11.sp,
                    color = Color(0xFF84736B)
                )
            }

            if (uiState.imageError != null) {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF0EB)),
                    border = BorderStroke(1.dp, Color(0xFFEBC5B9)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = uiState.imageError,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFFB44736),
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }

            uiState.imageErrorsList.forEach { errMessage ->
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF0EB)),
                    border = BorderStroke(1.dp, Color(0xFFEBC5B9)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = errMessage,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFFB44736),
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Объекты каталога",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF352A26)
                )
                if (uiState.attachedCatalogObjects.isNotEmpty() || uiState.unavailableObjectError) {
                    Text(
                        text = "${uiState.attachedCatalogObjects.size + if (uiState.unavailableObjectError) 1 else 0}/${PublicationItem.MAX_CATALOG_OBJECTS}",
                        fontSize = 11.sp,
                        color = Color(0xFF84736B)
                    )
                }
            }

            uiState.attachedCatalogObjects.forEach { catalogObject ->
                AttachedCatalogObjectCard(
                    catalogObject = catalogObject,
                    onRemove = { onRemoveCatalogObject(catalogObject.id.toString()) }
                )
            }

            if (uiState.unavailableObjectError) {
                UnavailableCard(title = "Объект недоступен")
            }

            if (uiState.catalogError != null) {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF0EB)),
                    border = BorderStroke(1.dp, Color(0xFFEBC5B9)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = uiState.catalogError,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFFB44736),
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }

            if (uiState.attachedCatalogObjects.size < 5) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    OutlinedTextField(
                        value = uiState.catalogSearchQuery,
                        onValueChange = onCatalogSearchQueryChange,
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = {
                            Text(
                                text = "Поиск объектов",
                                fontSize = 14.sp,
                                color = Color(0xFF84736B)
                            )
                        },
                        trailingIcon = {
                            if (uiState.catalogSearchQuery.isNotEmpty()) {
                                IconButton(onClick = { onCatalogSearchQueryChange("") }) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Очистить",
                                        tint = Color(0xFF84736B)
                                    )
                                }
                            }
                        },
                        shape = RoundedCornerShape(10.dp),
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

                    Text(
                        text = "Введите не менее 2 символов",
                        fontSize = 11.sp,
                        color = Color(0xFF84736B)
                    )
                }
            }

            if (uiState.isCatalogSearchActive && uiState.catalogSearchResults.isNotEmpty()) {
                Card(
                    shape = RoundedCornerShape(10.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, Color(0xFFEEDFD6)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        uiState.catalogSearchResults.take(10).forEach { item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onAttachCatalogObject(item) }
                                    .padding(vertical = 6.dp, horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(width = 34.dp, height = 42.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(Color(0xFFE8D5D5)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        painter = painterResource(id = R.drawable.standard_object_cover),
                                        contentDescription = null,
                                        tint = Color.Unspecified,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }

                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = item.title,
                                        fontSize = 13.sp,
                                        color = Color(0xFF352A26),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = item.category.name,
                                        fontSize = 10.sp,
                                        color = Color(0xFF84736B)
                                    )
                                }

                                Icon(
                                    painter = painterResource(id = R.drawable.plus),
                                    contentDescription = "Добавить",
                                    tint = Color.Unspecified,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Коллекции",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF352A26)
                )
                if (uiState.attachedCollections.isNotEmpty() || uiState.unavailableCollectionError) {
                    Text(
                        text = "${uiState.attachedCollections.size + if (uiState.unavailableCollectionError) 1 else 0}/${PublicationItem.MAX_COLLECTIONS}",
                        fontSize = 11.sp,
                        color = Color(0xFF84736B)
                    )
                }
            }

            uiState.attachedCollections.forEach { collection ->
                AttachedCollectionCard(
                    collection = collection,
                    onRemove = { onRemoveCollection(collection.id.toString()) }
                )
            }

            if (uiState.unavailableCollectionError) {
                UnavailableCard(title = "Коллекция недоступна")
            }

            if (uiState.collectionError != null) {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF0EB)),
                    border = BorderStroke(1.dp, Color(0xFFEBC5B9)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = uiState.collectionError,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFFB44736),
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }

            if (uiState.attachedCollections.size < 3) {
                CollectionSelectorCard(
                    isOpen = uiState.isCollectionSelectorOpen,
                    collections = uiState.availableUserCollections,
                    attachedCollections = uiState.attachedCollections,
                    onToggleOpen = { onToggleCollectionSelector(null) },
                    onAttachCollection = onAttachCollection,
                    onRemoveCollection = onRemoveCollection
                )
            }
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Подпись",
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFF352A26)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (!uiState.isAnonymous) Color(0xFFF7C5AC) else Color(0xFFFFE8DA))
                        .clickable { onAnonymousToggle(false) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (!uiState.isAnonymous) "● От своего имени" else "○ От своего имени",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF352A26)
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (uiState.isAnonymous) Color(0xFFF7C5AC) else Color(0xFFFFE8DA))
                        .clickable(enabled = uiState.allowAnonymousOption) { onAnonymousToggle(true) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (uiState.isAnonymous) "● Анонимно" else "○ Анонимно",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (uiState.allowAnonymousOption) Color(0xFF352A26) else Color(0xFF84736B)
                    )
                }
            }

            if (uiState.isAnonymous) {
                Card(
                    shape = RoundedCornerShape(10.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF0E5)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Ваше имя и аватар не будут показаны в публикации. Администраторы платформы смогут узнать автора при нарушении правил.",
                        fontSize = 12.sp,
                        color = Color(0xFF84736B),
                        lineHeight = 17.sp,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }

        val hintText = if (uiState.attachedCatalogObjects.isNotEmpty() || uiState.attachedCollections.isNotEmpty()) {
            "Добавьте текст или хотя бы одно изображение. Объекты каталога и коллекции сами по себе недостаточны."
        } else {
            "Добавьте текст или хотя бы одно изображение."
        }

        Text(
            text = hintText,
            fontSize = 11.sp,
            color = Color(0xFF84736B)
        )

        if (uiState.unavailableCollectionError) {
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF0EB)),
                border = BorderStroke(1.dp, Color(0xFFEBC5B9)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Удалённая коллекция",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color(0xFFB44736),
                    modifier = Modifier.padding(14.dp)
                )
            }
        }

        if (uiState.unavailableObjectError) {
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF0EB)),
                border = BorderStroke(1.dp, Color(0xFFEBC5B9)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Недоступный объект каталога",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color(0xFFB44736),
                    modifier = Modifier.padding(14.dp)
                )
            }
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (uiState.canPublish) Color(0xFFF7C5AC) else Color(0xFFF5EEE8))
                    .clickable(enabled = uiState.canPublish) { onPublishClick() },
                contentAlignment = Alignment.Center
            ) {
                if (uiState.isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        color = Color(0xFF352A26)
                    )
                } else {
                    Text(
                        text = if (uiState.isSuggestion) "Отправить на проверку" else "Опубликовать",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (uiState.canPublish) Color(0xFF352A26) else Color(0xFF84736B)
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFFFFE8DA))
                    .clickable { onBackClick() },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Отмена",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF352A26)
                )
            }
        }
    }
}

@Preview(name = "1. Предложить публикацию (Figma 667:66027)", showBackground = true)
@Composable
fun Preview_SuggestPublicationScreen() {
    ShelfTheme {
        CreatePublicationContent(
            uiState = CreatePublicationUiState(
                communityTitle = "Книжный клуб",
                isSuggestion = true
            ),
            onBackClick = {},
            onTextChange = {},
            onAddImageClick = {},
            onRemoveImageClick = {},
            onCatalogSearchQueryChange = {},
            onAttachCatalogObject = {},
            onRemoveCatalogObject = {},
            onToggleCollectionSelector = {},
            onAttachCollection = {},
            onRemoveCollection = {},
            onAnonymousToggle = {},
            onConfirmCancel = {},
            onDismissCancel = {},
            onPublishClick = {}
        )
    }
}
