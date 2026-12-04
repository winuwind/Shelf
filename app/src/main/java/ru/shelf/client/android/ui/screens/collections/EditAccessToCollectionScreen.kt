package ru.shelf.client.android.ui.screens.collections


import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.shelf.client.android.R
import ru.shelf.client.android.data.CollectionVisibility
import ru.shelf.client.android.ui.theme.ShelfTheme

@Composable
fun EditAccessToCollectionScreen(
    collectionName: String,
    initialVisibility: CollectionVisibility? = CollectionVisibility.PRIVATE,
    isLoadFailed: Boolean = false,
    onBackClick: () -> Unit = {},
    onCancelClick: () -> Unit = onBackClick,
    onSaveClick: (
        visibility: CollectionVisibility,
        onResult: (Boolean) -> Unit
    ) -> Unit = { _, onResult -> onResult(true) },
    onSaved: () -> Unit = {},
    onRetryLoadClick: () -> Unit = {}
) {
    var visibility by remember { mutableStateOf(initialVisibility) }
    var visibilityError by remember { mutableStateOf<String?>(null) }
    var isSaveFailed by remember { mutableStateOf(false) }

    EditAccessToCollectionContent(
        collectionName = collectionName,
        visibility = visibility,
        visibilityError = visibilityError,
        isLoadFailed = isLoadFailed,
        isSaveFailed = isSaveFailed,
        onVisibilityChange = {
            visibility = it
            visibilityError = null
        },
        onBackClick = onBackClick,
        onCancelClick = onCancelClick,
        onRetryLoadClick = onRetryLoadClick,
        onSaveClick = {
            val selectedVisibility = visibility

            if (selectedVisibility == null) {
                visibilityError = COLLECTION_VISIBILITY_ERROR
            } else {
                isSaveFailed = false
                onSaveClick(selectedVisibility) { success ->
                    if (success) onSaved() else isSaveFailed = true
                }
            }
        }
    )
}

@Composable
fun EditAccessToCollectionContent(
    collectionName: String,
    visibility: CollectionVisibility?,
    visibilityError: String? = null,
    isLoadFailed: Boolean = false,
    isSaveFailed: Boolean = false,
    onVisibilityChange: (CollectionVisibility) -> Unit = {},
    onBackClick: () -> Unit = {},
    onCancelClick: () -> Unit = {},
    onSaveClick: () -> Unit = {},
    onRetryLoadClick: () -> Unit = {}
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFFFF9F5))
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
    ) {
        CollectionFormHeader(
            backLabel = "К коллекции",
            title = "Настройки доступа",
            onBackClick = onBackClick
        )

        if (isLoadFailed) {
            CollectionMessageView(
                iconRes = R.drawable.search_and_collection_errors,
                message = "Не удалось загрузить настройки доступа. Попробуйте позже",
                buttonText = "Повторить",
                onButtonClick = onRetryLoadClick
            )
        } else {
            Text(
                text = "Коллекция: $collectionName",
                fontSize = 14.sp,
                color = Color(0xFF84736B)
            )

            Spacer(modifier = Modifier.height(16.dp))

            if (isSaveFailed) {
                CollectionErrorBanner(message = "Не удалось сохранить настройки доступа. Попробуйте позже")
                Spacer(modifier = Modifier.height(16.dp))
            }

            Text(
                text = "Уровень видимости",
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFF352A26)
            )

            Spacer(modifier = Modifier.height(12.dp))

            CollectionVisibilitySelector(
                selected = visibility,
                onSelect = onVisibilityChange,
                error = visibilityError
            )

            Spacer(modifier = Modifier.height(20.dp))

            CollectionPrimaryButton(text = "Сохранить", onClick = onSaveClick)

            Spacer(modifier = Modifier.height(12.dp))

            CollectionSecondaryButton(text = "Отмена", onClick = onCancelClick)

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Preview(name = "1. Настройки доступа", showBackground = true)
@Composable
fun Preview_EditAccess_Default() {
    ShelfTheme {
        EditAccessToCollectionContent(
            collectionName = "Книги на моей полке",
            visibility = CollectionVisibility.PRIVATE
        )
    }
}

@Preview(name = "2. Доступ: недопустимое значение", showBackground = true)
@Composable
fun Preview_EditAccess_InvalidValue() {
    ShelfTheme {
        EditAccessToCollectionContent(
            collectionName = "Книги на моей полке",
            visibility = null,
            visibilityError = COLLECTION_VISIBILITY_ERROR
        )
    }
}

@Preview(name = "3. Доступ: ошибка загрузки", showBackground = true)
@Composable
fun Preview_EditAccess_LoadFailed() {
    ShelfTheme {
        EditAccessToCollectionContent(
            collectionName = "Книги на моей полке",
            visibility = null,
            isLoadFailed = true
        )
    }
}

@Preview(name = "4. Доступ: ошибка сохранения", showBackground = true)
@Composable
fun Preview_EditAccess_SaveFailed() {
    ShelfTheme {
        EditAccessToCollectionContent(
            collectionName = "Книги на моей полке",
            visibility = CollectionVisibility.PUBLIC,
            isSaveFailed = true
        )
    }
}