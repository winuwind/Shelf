package ru.shelf.client.android.ui.screens.collections

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import ru.shelf.client.android.R
import ru.shelf.client.android.data.CatalogObject
import ru.shelf.client.android.data.CollectionsRepository
import ru.shelf.client.android.data.mockCatalogObjects
import ru.shelf.client.android.data.mockUserMe
import ru.shelf.client.android.ui.theme.ShelfTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.lifecycle.viewmodel.compose.viewModel
import ru.shelf.client.android.ui.viewModels.AddObjectToCollectionViewModel

@Composable
fun AddObjectToCollectionScreen(
    collectionId: String,
    isCompactSearch: Boolean = false,
    onBackClick: () -> Unit = {},
    onAdded: () -> Unit = {},
    viewModel: AddObjectToCollectionViewModel = viewModel()
) {
    LaunchedEffect(collectionId) {
        viewModel.loadCollection(collectionId)
    }

    val uiState by viewModel.uiState.collectAsState()

    if (uiState.isCollectionNotFound) {
        CollectionMessageView(
            iconRes = R.drawable.search_and_collection_errors,
            message = "Коллекция не найдена",
            buttonText = "Назад",
            onButtonClick = onBackClick
        )
        return
    }

    AddObjectToCollectionContent(
        collectionName = uiState.collectionName,
        ownerName = uiState.ownerName,
        catalog = uiState.catalog,
        query = uiState.query,
        selectedIds = uiState.selectedIds,
        alreadyAddedIds = uiState.alreadyAddedIds,
        isCompactSearch = isCompactSearch,
        isSearchFailed = uiState.isSearchFailed,
        isAddFailed = uiState.isAddFailed,
        onQueryChange = viewModel::onQueryChange,
        onObjectClick = viewModel::toggleObject,
        onBackClick = onBackClick,
        onAddClick = {
            viewModel.addSelectedObjects(onAdded)
        },
        onRetrySearchClick = viewModel::retrySearch
    )
}

@Composable
fun AddObjectToCollectionContent(
    collectionName: String,
    ownerName: String,
    catalog: List<CatalogObject>,
    query: String,
    selectedIds: Set<String>,
    alreadyAddedIds: Set<String> = emptySet(),
    isCompactSearch: Boolean = false,
    isSearchFailed: Boolean = false,
    isAddFailed: Boolean = false,
    onQueryChange: (String) -> Unit = {},
    onObjectClick: (String) -> Unit = {},
    onBackClick: () -> Unit = {},
    onAddClick: () -> Unit = {},
    onRetrySearchClick: () -> Unit = {}
) {
    val trimmedQuery = query.trim()
    val isQueryTooShort = trimmedQuery.length < 2

    val foundObjects = when {
        isCompactSearch && isQueryTooShort -> emptyList()
        trimmedQuery.isEmpty() -> catalog
        else -> catalog.filter { it.title.contains(trimmedQuery, ignoreCase = true) }
    }
    val shownObjects = if (isCompactSearch) {
        foundObjects
    } else {
        foundObjects.sortedByDescending { it.id in selectedIds }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFFFF9F5))
    ) {
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp)
        ) {
            item {
                CollectionBackRow(
                    label = if (isCompactSearch) collectionName else "К коллекции",
                    onClick = onBackClick,
                    modifier = Modifier.padding(vertical = 4.dp)
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "Добавить объект",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF352A26)
                )

                Spacer(modifier = Modifier.height(16.dp))

                TargetCollectionCard(
                    collectionName = collectionName,
                    ownerName = ownerName
                )

                Spacer(modifier = Modifier.height(16.dp))

                if (isAddFailed) {
                    CollectionErrorBanner(
                        message = "Не удалось добавить объекты в коллекцию. Попробуйте позже"
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                }

                if (isCompactSearch) {
                    Text(
                        text = "Найти объект в каталоге",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF352A26)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                }

                CollectionSearchField(
                    query = query,
                    onQueryChange = onQueryChange
                )

                Spacer(modifier = Modifier.height(12.dp))
            }

            when {
                isSearchFailed -> {
                    item { SearchFailedCard(onRetryClick = onRetrySearchClick) }
                }
                isCompactSearch && isQueryTooShort -> {
                    item {
                        Text(
                            text = "Введите не менее 2 символов для поиска",
                            fontSize = 12.sp,
                            color = Color(0xFF84736B),
                            modifier = Modifier.padding(vertical = 4.dp)
                        )
                    }
                }
                shownObjects.isEmpty() -> {
                    item {
                        CollectionMessageView(
                            iconRes = R.drawable.search_no_users_found,
                            message = "Объекты не найдены",
                            messageColor = Color(0xFF352A26),
                            messageWeight = FontWeight.Medium
                        )
                    }
                }
                isCompactSearch -> {
                    items(shownObjects) { catalogObject ->
                        CompactObjectRow(
                            catalogObject = catalogObject,
                            isSelected = catalogObject.id in selectedIds,
                            isAlreadyAdded = catalogObject.id in alreadyAddedIds,
                            onClick = { onObjectClick(catalogObject.id) }
                        )
                    }
                }
                else -> {
                    items(shownObjects) { catalogObject ->
                        Box(modifier = Modifier.padding(bottom = 12.dp)) {
                            SelectableObjectCard(
                                catalogObject = catalogObject,
                                isSelected = catalogObject.id in selectedIds,
                                isAlreadyAdded = catalogObject.id in alreadyAddedIds,
                                onClick = { onObjectClick(catalogObject.id) }
                            )
                        }
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFFFFF9F5))
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            CollectionPrimaryButton(
                text = "Добавить в коллекцию",
                onClick = onAddClick,
                enabled = selectedIds.isNotEmpty()
            )
        }
    }
}

@Composable
private fun TargetCollectionCard(
    collectionName: String,
    ownerName: String
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFFFFE8DA))
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = "В коллекцию «$collectionName»",
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color(0xFF352A26)
        )
        Text(
            text = "Владелец: $ownerName",
            fontSize = 12.sp,
            color = Color(0xFFA54E32)
        )
    }
}

@Composable
private fun SelectableObjectCard(
    catalogObject: CatalogObject,
    isSelected: Boolean,
    isAlreadyAdded: Boolean,
    onClick: () -> Unit
) {
    val rating = catalogObject.rating

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) Color(0xFFFFE8DA) else Color.White
        ),
        border = BorderStroke(1.dp, if (isSelected) Color(0xFFF4D5C5) else Color(0xFFEEDFD6)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = !isAlreadyAdded) { onClick() }
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ObjectCover(imageUrl = catalogObject.imageUrl, width = 46.dp, height = 64.dp, corner = 6.dp)

            Column(
                modifier = Modifier.weight(1f),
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
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF352A26),
                    lineHeight = 20.sp
                )

                if (rating != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.object_rating),
                            contentDescription = null,
                            tint = Color.Unspecified,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "${rating.toString().replace('.', ',')} Полка",
                            fontSize = 12.sp,
                            color = Color(0xFFA54E32)
                        )
                    }
                } else {
                    Text(
                        text = "Нет оценок",
                        fontSize = 12.sp,
                        color = Color(0xFF84736B)
                    )
                }

                if (isAlreadyAdded) {
                    Text(
                        text = "Уже в этой коллекции",
                        fontSize = 11.sp,
                        color = Color(0xFF84736B)
                    )
                }
            }

            CollectionRadio(isSelected = isSelected)
        }
    }
}

@Composable
private fun CompactObjectRow(
    catalogObject: CatalogObject,
    isSelected: Boolean,
    isAlreadyAdded: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = !isAlreadyAdded) { onClick() }
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ObjectCover(width = 40.dp, height = 56.dp, corner = 6.dp)

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = catalogObject.title,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = Color(0xFF352A26)
            )
            Text(
                text = catalogObject.category.name,
                fontSize = 12.sp,
                color = Color(0xFF84736B)
            )
        }

        CollectionRadio(isSelected = isSelected)
    }
    HorizontalDivider(color = Color(0xFFEEDFD6), thickness = 1.dp)
}

@Composable
private fun ObjectCover(
    imageUrl: String? = null,
    width: Dp,
    height: Dp,
    corner: Dp
) {
    Box(
        modifier = Modifier
            .size(width = width, height = height)
            .clip(RoundedCornerShape(corner))
            .background(Color(0xFFFFE8DA)),
        contentAlignment = Alignment.Center
    ) {
        AsyncImage(
            model = imageUrl,
            contentDescription = null,
            placeholder = painterResource(id = R.drawable.standard_object_cover),
            error = painterResource(id = R.drawable.standard_object_cover),
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
private fun SearchFailedCard(onRetryClick: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Не удалось найти объекты. Попробуйте ещё раз",
            fontSize = 14.sp,
            color = Color(0xFFB44736),
            lineHeight = 20.sp,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xFFFFF0EB))
                .border(1.dp, Color(0xFFEBC5B9), RoundedCornerShape(14.dp))
                .padding(14.dp)
        )

        Spacer(modifier = Modifier.height(12.dp))

        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFFFFE8DA))
                .clickable { onRetryClick() }
                .padding(horizontal = 20.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Повторить",
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFFA54E32)
            )
        }
    }
}

@Preview(name = "1. Добавить объект: весь каталог", showBackground = true)
@Composable
fun Preview_AddObject_Catalog() {
    ShelfTheme {
        val collection = CollectionsRepository.getById("col_1")!!
        var selectedIds by remember { mutableStateOf(setOf<String>()) }

        AddObjectToCollectionContent(
            collectionName = collection.name,
            ownerName = mockUserMe.name,
            catalog = mockCatalogObjects,
            query = "",
            selectedIds = selectedIds,
            alreadyAddedIds = emptySet(),
            onObjectClick = { objectId ->
                selectedIds = if (objectId in selectedIds) {
                    selectedIds - objectId
                } else {
                    selectedIds + objectId
                }
            }
        )
    }
}

@Preview(name = "2. Добавить объект: выбранные элементы", showBackground = true)
@Composable
fun Preview_AddObject_Selected() {
    ShelfTheme {
        val collection = CollectionsRepository.getById("col_1")!!
        AddObjectToCollectionContent(
            collectionName = collection.name,
            ownerName = mockUserMe.name,
            catalog = mockCatalogObjects,
            query = "",
            selectedIds = setOf("4", "5", "13"),
            alreadyAddedIds = setOf("12")
        )
    }
}

@Preview(name = "3. Компактный поиск: результаты", showBackground = true)
@Composable
fun Preview_AddObject_CompactResults() {
    ShelfTheme {
        val collection = CollectionsRepository.getById("col_1")!!
        AddObjectToCollectionContent(
            collectionName = collection.name,
            ownerName = mockUserMe.name,
            catalog = mockCatalogObjects,
            query = "ма",
            selectedIds = emptySet(),
            isCompactSearch = true
        )
    }
}

@Preview(name = "4. Компактный поиск: нет совпадений", showBackground = true)
@Composable
fun Preview_AddObject_CompactNoResults() {
    ShelfTheme {
        val collection = CollectionsRepository.getById("col_1")!!
        AddObjectToCollectionContent(
            collectionName = collection.name,
            ownerName = mockUserMe.name,
            catalog = mockCatalogObjects,
            query = "щщ",
            selectedIds = emptySet(),
            isCompactSearch = true
        )
    }
}

@Preview(name = "5. Компактный поиск: ошибка", showBackground = true)
@Composable
fun Preview_AddObject_CompactError() {
    ShelfTheme {
        val collection = CollectionsRepository.getById("col_1")!!
        AddObjectToCollectionContent(
            collectionName = collection.name,
            ownerName = mockUserMe.name,
            catalog = mockCatalogObjects,
            query = "ма",
            selectedIds = emptySet(),
            isCompactSearch = true,
            isSearchFailed = true
        )
    }
}

@Preview(name = "6. Компактный поиск: пустой запрос", showBackground = true)
@Composable
fun Preview_AddObject_CompactEmptyQuery() {
    ShelfTheme {
        val collection = CollectionsRepository.getById("col_1")!!
        AddObjectToCollectionContent(
            collectionName = collection.name,
            ownerName = mockUserMe.name,
            catalog = mockCatalogObjects,
            query = "",
            selectedIds = emptySet(),
            isCompactSearch = true
        )
    }
}