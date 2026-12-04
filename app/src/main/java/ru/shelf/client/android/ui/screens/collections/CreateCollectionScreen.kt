package ru.shelf.client.android.ui.screens.collections

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.shelf.client.android.R
import ru.shelf.client.android.data.CollectionVisibility
import ru.shelf.client.android.ui.theme.ShelfTheme

const val COLLECTION_NAME_MAX_LENGTH = 100
const val COLLECTION_DESCRIPTION_MAX_LENGTH = 1000
const val COLLECTION_VISIBILITY_ERROR = "Выберите допустимый уровень видимости"

@Composable
fun CreateCollectionScreen(
    onBackClick: () -> Unit = {},
    onCancelClick: () -> Unit = onBackClick,
    onCreateClick: (
        name: String,
        description: String,
        visibility: CollectionVisibility,
        onResult: (Boolean) -> Unit
    ) -> Unit = { _, _, _, onResult -> onResult(true) },
    onCreated: () -> Unit = {}
) {
    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var visibility by remember { mutableStateOf<CollectionVisibility?>(CollectionVisibility.PRIVATE) }
    var nameError by remember { mutableStateOf<String?>(null) }
    var descriptionError by remember { mutableStateOf<String?>(null) }
    var visibilityError by remember { mutableStateOf<String?>(null) }
    var isCreateFailed by remember { mutableStateOf(false) }

    CreateCollectionContent(
        name = name,
        description = description,
        visibility = visibility,
        nameError = nameError,
        descriptionError = descriptionError,
        visibilityError = visibilityError,
        isCreateFailed = isCreateFailed,
        onNameChange = {
            name = it
            nameError = null
        },
        onDescriptionChange = {
            description = it
            descriptionError = null
        },
        onVisibilityChange = {
            visibility = it
            visibilityError = null
        },
        onBackClick = onBackClick,
        onCancelClick = onCancelClick,
        onCreateClick = {
            val selectedVisibility = visibility
            nameError = validateCollectionName(name)
            descriptionError = validateCollectionDescription(description)
            visibilityError = if (selectedVisibility == null) COLLECTION_VISIBILITY_ERROR else null

            if (nameError == null && descriptionError == null && selectedVisibility != null) {
                isCreateFailed = false
                onCreateClick(name.trim(), description.trim(), selectedVisibility) { success ->
                    if (success) onCreated() else isCreateFailed = true
                }
            }
        }
    )
}

@Composable
fun CreateCollectionContent(
    name: String,
    description: String,
    visibility: CollectionVisibility?,
    nameError: String? = null,
    descriptionError: String? = null,
    visibilityError: String? = null,
    isCreateFailed: Boolean = false,
    onNameChange: (String) -> Unit = {},
    onDescriptionChange: (String) -> Unit = {},
    onVisibilityChange: (CollectionVisibility) -> Unit = {},
    onBackClick: () -> Unit = {},
    onCancelClick: () -> Unit = {},
    onCreateClick: () -> Unit = {}
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFFFF9F5))
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
    ) {
        CollectionFormHeader(
            backLabel = "Коллекции",
            title = "Создать коллекцию",
            onBackClick = onBackClick
        )

        if (isCreateFailed) {
            CollectionErrorBanner(message = "Не удалось создать коллекцию. Попробуйте позже")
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

        CollectionPrimaryButton(text = "Создать", onClick = onCreateClick)

        Spacer(modifier = Modifier.height(12.dp))

        CollectionSecondaryButton(text = "Отмена", onClick = onCancelClick)

        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
fun CollectionFormHeader(
    backLabel: String,
    title: String,
    onBackClick: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        CollectionBackRow(
            label = backLabel,
            onClick = onBackClick,
            modifier = Modifier.padding(vertical = 12.dp)
        )

        Text(
            text = title,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF352A26)
        )

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
fun CollectionFormField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    maxLength: Int,
    modifier: Modifier = Modifier,
    isRequired: Boolean = false,
    error: String? = null,
    fieldModifier: Modifier = Modifier,
    maxLines: Int = 4
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = if (isRequired) "$label *" else label,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = Color(0xFF352A26)
        )

        Spacer(modifier = Modifier.height(8.dp))

        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = fieldModifier.fillMaxWidth(),
            placeholder = {
                Text(placeholder, color = Color(0xFF84736B), fontSize = 14.sp)
            },
            textStyle = TextStyle(
                fontSize = 14.sp,
                lineHeight = 22.sp,
                color = Color(0xFF352A26)
            ),
            isError = error != null,
            maxLines = maxLines,
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = Color.White,
                unfocusedContainerColor = Color.White,
                errorContainerColor = Color.White,
                focusedBorderColor = Color(0xFFEEDFD6),
                unfocusedBorderColor = Color(0xFFEEDFD6),
                errorBorderColor = Color(0xFFB44736),
                focusedTextColor = Color(0xFF352A26),
                unfocusedTextColor = Color(0xFF352A26),
                errorTextColor = Color(0xFF352A26),
                cursorColor = Color(0xFFA54E32),
                errorCursorColor = Color(0xFFA54E32)
            )
        )

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = "${value.length} / $maxLength",
            fontSize = 11.sp,
            color = if (value.length > maxLength) Color(0xFFB44736) else Color(0xFF84736B),
            modifier = Modifier.align(Alignment.End)
        )

        if (error != null) {
            Text(
                text = error,
                fontSize = 11.sp,
                color = Color(0xFFB44736),
                modifier = Modifier.padding(top = 2.dp)
            )
        }
    }
}

@Composable
fun CollectionVisibilitySelector(
    selected: CollectionVisibility?,
    onSelect: (CollectionVisibility) -> Unit,
    error: String? = null
) {
    val options = listOf(
        Triple(CollectionVisibility.PRIVATE, "Только я", "Только владелец"),
        Triple(CollectionVisibility.FRIENDS_ONLY, "Только друзья", "Владелец и друзья"),
        Triple(CollectionVisibility.PUBLIC, "Все", "Все, включая гостей")
    )

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        options.forEach { (visibility, title, subtitle) ->
            val isSelected = visibility == selected
            val borderColor = when {
                error != null -> Color(0xFFB44736)
                isSelected -> Color(0xFFDE6B3B)
                else -> Color(0xFFEEDFD6)
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (isSelected) Color(0xFFFFF1E8) else Color.White)
                    .border(1.dp, borderColor, RoundedCornerShape(14.dp))
                    .clickable { onSelect(visibility) }
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CollectionRadio(isSelected = isSelected, hasError = error != null)

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = title,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF352A26)
                    )
                    Text(
                        text = subtitle,
                        fontSize = 12.sp,
                        color = Color(0xFF84736B)
                    )
                }
            }
        }

        if (error != null) {
            Text(
                text = error,
                fontSize = 11.sp,
                color = Color(0xFFB44736)
            )
        }
    }
}

@Composable
fun CollectionRadio(
    isSelected: Boolean,
    modifier: Modifier = Modifier,
    hasError: Boolean = false
) {
    val ringColor = when {
        hasError -> Color(0xFFB44736)
        isSelected -> Color(0xFFDE6B3B)
        else -> Color(0xFF84736B)
    }

    Box(
        modifier = modifier
            .size(20.dp)
            .border(1.5.dp, ringColor, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (isSelected) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(ringColor)
            )
        }
    }
}

@Composable
fun CollectionErrorBanner(message: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFFFFF0EB))
            .border(1.dp, Color(0xFFF6E7E0), RoundedCornerShape(14.dp))
            .padding(horizontal = 14.dp, vertical = 14.dp),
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
            text = message,
            fontSize = 13.sp,
            color = Color(0xFFB44736),
            lineHeight = 19.sp
        )
    }
}

@Composable
fun CollectionPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .fillMaxWidth()
            .height(50.dp),
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color(0xFFDE6B3B),
            contentColor = Color.White,
            disabledContainerColor = Color(0xFFEEDFD6),
            disabledContentColor = Color(0xFFA89589)
        ),
        elevation = ButtonDefaults.buttonElevation(0.dp)
    ) {
        Text(
            text = text,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
fun CollectionSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Button(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .height(50.dp),
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color(0xFFFFE8DA),
            contentColor = Color(0xFFA54E32)
        ),
        elevation = ButtonDefaults.buttonElevation(0.dp)
    ) {
        Text(
            text = text,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

fun validateCollectionName(name: String): String? {
    return when {
        name.isBlank() -> "Введите название коллекции"
        name.length > COLLECTION_NAME_MAX_LENGTH -> "Название коллекции не должно превышать 100 символов"
        else -> null
    }
}

fun validateCollectionDescription(description: String): String? {
    return if (description.length > COLLECTION_DESCRIPTION_MAX_LENGTH) {
        "Описание коллекции не должно превышать 1000 символов"
    } else {
        null
    }
}

@Preview(name = "1. Создание коллекции", showBackground = true)
@Composable
fun Preview_CreateCollection_Default() {
    ShelfTheme {
        CreateCollectionContent(
            name = "",
            description = "",
            visibility = CollectionVisibility.PRIVATE
        )
    }
}