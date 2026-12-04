package ru.shelf.client.android.ui.screens.collections

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import ru.shelf.client.android.R
import ru.shelf.client.android.ui.theme.ShelfTheme
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import ru.shelf.client.android.ui.viewModels.EditCollectionViewModel

@Composable
fun EditCollectionScreen(
    collectionId: String,
    viewModel: EditCollectionViewModel = viewModel(),
    onBackClick: () -> Unit = {},
    onCancelClick: () -> Unit = onBackClick,
    onSaved: () -> Unit = {}
) {
    LaunchedEffect(collectionId) {
        viewModel.loadCollection(collectionId)
    }

    val uiState by viewModel.uiState.collectAsState()

    EditCollectionContent(
        name = uiState.name,
        description = uiState.description,
        nameError = uiState.nameError,
        descriptionError = uiState.descriptionError,
        isLoadFailed = uiState.isLoadFailed,
        isSaveFailed = uiState.isSaveFailed,
        onNameChange = { value ->
            viewModel.onNameChange(value)
        },
        onDescriptionChange = { value ->
            viewModel.onDescriptionChange(value)
        },
        onBackClick = onBackClick,
        onCancelClick = onCancelClick,
        onRetryLoadClick = {
            viewModel.retryLoad()
        },
        onSaveClick = {
            viewModel.saveCollection(onSaved)
        }
    )
}

@Composable
fun EditCollectionContent(
    name: String,
    description: String,
    nameError: String? = null,
    descriptionError: String? = null,
    isLoadFailed: Boolean = false,
    isSaveFailed: Boolean = false,
    onNameChange: (String) -> Unit = {},
    onDescriptionChange: (String) -> Unit = {},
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
            title = "Редактировать коллекцию",
            onBackClick = onBackClick
        )

        if (isLoadFailed) {
            CollectionMessageView(
                iconRes = R.drawable.search_and_collection_errors,
                message = "Не удалось загрузить данные коллекции. Попробуйте позже",
                buttonText = "Повторить",
                onButtonClick = onRetryLoadClick
            )
        } else {
            if (isSaveFailed) {
                CollectionErrorBanner(message = "Не удалось сохранить изменения. Попробуйте позже")
                Spacer(modifier = Modifier.height(16.dp))
            }

            CollectionFormField(
                label = "Название коллекции",
                value = name,
                onValueChange = onNameChange,
                placeholder = "Введите название (1–100 символов)",
                maxLength = COLLECTION_NAME_MAX_LENGTH,
                isRequired = true,
                error = nameError
            )

            Spacer(modifier = Modifier.height(16.dp))

            CollectionFormField(
                label = "Описание коллекции",
                value = description,
                onValueChange = onDescriptionChange,
                placeholder = "Добавьте описание (до 1000 символов)",
                maxLength = COLLECTION_DESCRIPTION_MAX_LENGTH,
                error = descriptionError,
                fieldModifier = Modifier.height(200.dp),
                maxLines = Int.MAX_VALUE
            )

            Spacer(modifier = Modifier.height(20.dp))

            CollectionPrimaryButton(text = "Сохранить", onClick = onSaveClick)

            Spacer(modifier = Modifier.height(12.dp))

            CollectionSecondaryButton(text = "Отмена", onClick = onCancelClick)

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Preview(name = "1. Редактирование коллекции", showBackground = true)
@Composable
fun Preview_EditCollection_Default() {
    ShelfTheme {
        EditCollectionContent(
            name = "Книги на моей полке",
            description = "Здесь я собираю истории, которые хочется перечитывать и обсуждать с близкими."
        )
    }
}

@Preview(name = "2. Редактирование: пустое название", showBackground = true)
@Composable
fun Preview_EditCollection_EmptyName() {
    ShelfTheme {
        EditCollectionContent(
            name = "",
            description = "Здесь я собираю истории, которые хочется перечитывать и обсуждать с близкими.",
            nameError = validateCollectionName("")
        )
    }
}

@Preview(name = "3. Редактирование: ошибка загрузки", showBackground = true)
@Composable
fun Preview_EditCollection_LoadFailed() {
    ShelfTheme {
        EditCollectionContent(
            name = "",
            description = "",
            isLoadFailed = true
        )
    }
}

@Preview(name = "4. Редактирование: ошибка сохранения", showBackground = true)
@Composable
fun Preview_EditCollection_SaveFailed() {
    ShelfTheme {
        EditCollectionContent(
            name = "Любимые истории",
            description = "Книги и фильмы, которые остаются со мной надолго.",
            isSaveFailed = true
        )
    }
}