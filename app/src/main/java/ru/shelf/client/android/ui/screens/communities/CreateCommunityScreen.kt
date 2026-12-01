package ru.shelf.client.android.ui.screens.communities

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.viewmodel.compose.viewModel
import ru.shelf.client.android.R
import ru.shelf.client.android.data.AnonymousOption
import ru.shelf.client.android.data.CommunityAccessType
import ru.shelf.client.android.data.ProposalOption
import ru.shelf.client.android.data.WhoCanPublishOption
import ru.shelf.client.android.ui.components.BannerType
import ru.shelf.client.android.ui.components.CommunityAvatarImage
import ru.shelf.client.android.ui.components.CommunityBannerImage
import ru.shelf.client.android.ui.components.FloatingNotificationBannerHost
import ru.shelf.client.android.ui.theme.ShelfTheme
import ru.shelf.client.android.ui.viewModels.CreateCommunityUiState
import ru.shelf.client.android.ui.viewModels.CreateCommunityViewModel

@Composable
fun CreateCommunityScreen(
    viewModel: CreateCommunityViewModel = viewModel(),
    onBackClick: () -> Unit = {},
    onCommunityCreated: (String) -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current

    LaunchedEffect(uiState.createdCommunityId) {
        uiState.createdCommunityId?.let { id ->
            onCommunityCreated(id)
        }
    }

    val avatarPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        viewModel.onAvatarPicked(context, uri)
    }

    val bannerPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        viewModel.onBannerPicked(context, uri)
    }

    BackHandler {
        viewModel.requestExit(onBackClick)
    }

    CreateCommunityContent(
        uiState = uiState,
        onBackClick = { viewModel.requestExit(onBackClick) },
        onConfirmLeave = {
            viewModel.dismissUnsavedDialog()
            onBackClick()
        },
        onDismissUnsavedDialog = { viewModel.dismissUnsavedDialog() },
        onPickAvatar = {
            avatarPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        },
        onRemoveAvatar = { viewModel.removeAvatar() },
        onPickBanner = {
            bannerPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        },
        onRemoveBanner = { viewModel.removeBanner() },
        onTitleChange = { viewModel.onTitleChange(it) },
        onDescriptionChange = { viewModel.onDescriptionChange(it) },
        onAccessTypeSelect = { viewModel.onAccessTypeSelect(it) },
        onWhoCanPublishSelect = { viewModel.onWhoCanPublishSelect(it) },
        onProposalOptionSelect = { viewModel.onProposalOptionSelect(it) },
        onAnonymousOptionSelect = { viewModel.onAnonymousOptionSelect(it) },
        onToggleCategory = { viewModel.toggleCategory(it) },
        onToggleAllCategories = { viewModel.toggleAllCategories() },
        onRulesChange = { viewModel.onRulesChange(it) },
        onSubmitClick = { viewModel.submitCreate() },
        onDismissBanner = { viewModel.dismissBanner() }
    )
}

@Composable
fun CreateCommunityContent(
    uiState: CreateCommunityUiState,
    onBackClick: () -> Unit,
    onConfirmLeave: () -> Unit,
    onDismissUnsavedDialog: () -> Unit,
    onPickAvatar: () -> Unit,
    onRemoveAvatar: () -> Unit,
    onPickBanner: () -> Unit,
    onRemoveBanner: () -> Unit,
    onTitleChange: (String) -> Unit,
    onDescriptionChange: (String) -> Unit,
    onAccessTypeSelect: (CommunityAccessType) -> Unit,
    onWhoCanPublishSelect: (WhoCanPublishOption) -> Unit,
    onProposalOptionSelect: (ProposalOption) -> Unit,
    onAnonymousOptionSelect: (AnonymousOption) -> Unit,
    onToggleCategory: (String) -> Unit,
    onToggleAllCategories: () -> Unit = {},
    onRulesChange: (String) -> Unit,
    onSubmitClick: () -> Unit,
    onDismissBanner: () -> Unit
) {
    if (uiState.isUnsavedDialogVisible) {
        UnsavedChangesDialog(
            onConfirmLeave = onConfirmLeave,
            onStay = onDismissUnsavedDialog
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFFFF9F5))
    ) {
        val scrollState = rememberScrollState()
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Back header (Figma 905:3155: h 40dp, gap 8dp, 16dp arrow + 14sp Regular #A54E32)
            Row(
                modifier = Modifier
                    .defaultMinSize(minHeight = 40.dp)
                    .clickable { onBackClick() }
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.back_arrow_to_certain_screen),
                    contentDescription = "Назад",
                    tint = Color.Unspecified,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "Сообщества",
                    fontSize = 14.sp,
                    color = Color(0xFFA54E32),
                    fontWeight = FontWeight.Normal
                )
            }

            Text(
                text = "Создать сообщество",
                fontSize = 24.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFF352A26)
            )

            // 1. Title
            CommunityLabeledTextField(
                label = "Название сообщества",
                isRequired = true,
                value = uiState.title,
                onValueChange = onTitleChange,
                placeholder = "Введите название (3–64 символов)",
                maxLength = 64,
                singleLine = true,
                minHeightDp = 52,
                errorMessage = uiState.titleError
            )

            // 2. Description
            CommunityLabeledTextField(
                label = "Описание сообщества",
                isRequired = false,
                value = uiState.description,
                onValueChange = onDescriptionChange,
                placeholder = "Добавьте описание (до 500 символов)",
                maxLength = 500,
                singleLine = false,
                minHeightDp = 180,
                errorMessage = uiState.descriptionError
            )

            // 3. Avatar
            CommunityImageEditSection(
                label = "Изображение сообщества",
                errorMessage = uiState.avatarError,
                hasCustomImage = uiState.avatarUri != null,
                onUploadClick = onPickAvatar,
                onRemoveClick = onRemoveAvatar
            ) {
                CommunityAvatarImage(
                    avatarUrl = uiState.avatarUri,
                    modifier = Modifier
                        .size(64.dp)
                        .then(
                            if (uiState.avatarError != null) {
                                Modifier.border(1.dp, Color(0xFFB44736), RoundedCornerShape(12.dp))
                            } else Modifier
                        ),
                    cornerRadius = 12.dp
                )
            }

            // 4. Banner
            CommunityImageEditSection(
                label = "Баннер сообщества",
                errorMessage = uiState.bannerError,
                hasCustomImage = uiState.bannerUri != null,
                onUploadClick = onPickBanner,
                onRemoveClick = onRemoveBanner
            ) {
                CommunityBannerImage(
                    bannerUrl = uiState.bannerUri,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(121.dp)
                        .then(
                            if (uiState.bannerError != null) {
                                Modifier.border(1.dp, Color(0xFFB44736), RoundedCornerShape(16.dp))
                            } else Modifier
                        ),
                    cornerRadius = 16.dp
                )
            }

            // 5. Access Type
            CommunityRadioGroupField(
                label = "Тип доступа",
                isRequired = true,
                options = CommunityAccessType.entries,
                selected = uiState.accessType,
                optionTitle = { it.title },
                onSelect = onAccessTypeSelect,
                errorMessage = uiState.accessTypeError,
                helperText = "В приватном сообществе публикации видят только участники, а вступление требует одобрения."
            )

            // 6. Who can publish
            CommunityRadioGroupField(
                label = "Кто может публиковать",
                isRequired = true,
                options = listOf(WhoCanPublishOption.ALL_MEMBERS, WhoCanPublishOption.OWNER_ONLY),
                selected = uiState.whoCanPublish,
                optionTitle = { it.title },
                onSelect = onWhoCanPublishSelect,
                errorMessage = uiState.whoCanPublishError,
                helperText = "Выберите «Только владелец», если хотите вести персональный канал."
            )

            // 7. Proposals switch
            CommunitySwitchCardField(
                label = "Предложение публикаций",
                isRequired = true,
                stateText = when (uiState.proposalOption) {
                    ProposalOption.ENABLED -> "Разрешено"
                    ProposalOption.DISABLED -> "Запрещено"
                    null -> "Не выбрано"
                },
                checked = uiState.proposalOption == ProposalOption.ENABLED,
                onCheckedChange = { enabled ->
                    onProposalOptionSelect(if (enabled) ProposalOption.ENABLED else ProposalOption.DISABLED)
                },
                errorMessage = uiState.proposalOptionError,
                helperText = "Участники смогут предлагать публикации, которые появятся в сообществе после проверки."
            )

            // 8. Anonymous switch
            CommunitySwitchCardField(
                label = "Анонимные публикации",
                isRequired = true,
                stateText = when (uiState.anonymousOption) {
                    AnonymousOption.ALLOWED -> "Разрешены"
                    AnonymousOption.DISALLOWED -> "Запрещены"
                    null -> "Не выбрано"
                },
                checked = uiState.anonymousOption == AnonymousOption.ALLOWED,
                onCheckedChange = { allowed ->
                    onAnonymousOptionSelect(if (allowed) AnonymousOption.ALLOWED else AnonymousOption.DISALLOWED)
                },
                errorMessage = uiState.anonymousOptionError,
                helperText = "Автор сможет скрыть своё имя в публикации."
            )

            // 9. Catalog Categories checklist
            CommunityCategoriesSelectorField(
                label = "Разделы каталога",
                isRequired = false,
                availableCategories = uiState.availableCategories,
                selectedCategories = uiState.selectedCategories,
                onToggleCategory = onToggleCategory,
                onToggleAllCategories = onToggleAllCategories,
                errorMessage = uiState.categoriesError,
                helperText = "Отметьте разделы, которым посвящено сообщество, или оставьте поле пустым."
            )

            // 10. Rules
            CommunityLabeledTextField(
                label = "Правила сообщества",
                isRequired = false,
                value = uiState.rulesText,
                onValueChange = onRulesChange,
                placeholder = "Добавьте правила сообщества (до 5000 символов)",
                maxLength = 5000,
                singleLine = false,
                minHeightDp = 180,
                errorMessage = uiState.rulesError
            )

            // 11. Limit error + Bottom buttons
            if (uiState.limitError != null) {
                Text(
                    text = uiState.limitError,
                    fontSize = 13.sp,
                    color = Color(0xFFB44736),
                    fontWeight = FontWeight.Medium
                )
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onSubmitClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDE6B3B)),
                    elevation = ButtonDefaults.buttonElevation(0.dp)
                ) {
                    Text(
                        text = "Создать",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                }

                Button(
                    onClick = onBackClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFE8DA)),
                    elevation = ButtonDefaults.buttonElevation(0.dp)
                ) {
                    Text(
                        text = "Отмена",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFFA54E32)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }

        FloatingNotificationBannerHost(
            modifier = Modifier.align(Alignment.TopCenter),
            message = uiState.bannerNotification,
            typeError = uiState.bannerType,
            bannerKey = uiState.bannerKey,
            onDismiss = onDismissBanner
        )
    }
}

@Composable
internal fun CommunityFieldLabel(
    label: String,
    isRequired: Boolean
) {
    Text(
        text = buildAnnotatedString {
            append(label)
            if (isRequired) {
                append(" ")
                withStyle(SpanStyle(color = Color(0xFFB44736))) {
                    append("*")
                }
            }
        },
        fontSize = 16.sp,
        fontWeight = FontWeight.SemiBold,
        color = Color(0xFF352A26)
    )
}

@Composable
internal fun CommunityImageEditSection(
    label: String,
    errorMessage: String?,
    hasCustomImage: Boolean,
    onUploadClick: () -> Unit,
    onRemoveClick: () -> Unit,
    previewContent: @Composable () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = label,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color(0xFF352A26)
        )

        previewContent()

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = onUploadClick,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDE6B3B)),
                elevation = ButtonDefaults.buttonElevation(0.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
            ) {
                Text(
                    text = "Загрузить",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White
                )
            }

            Button(
                onClick = onRemoveClick,
                enabled = hasCustomImage,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFFFE8DA),
                    disabledContainerColor = Color(0xFFFFE8DA).copy(alpha = 0.5f)
                ),
                elevation = ButtonDefaults.buttonElevation(0.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
            ) {
                Text(
                    text = "Удалить",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (hasCustomImage) Color(0xFFA54E32) else Color(0xFFA54E32).copy(alpha = 0.5f)
                )
            }
        }

        if (errorMessage != null) {
            Text(
                text = errorMessage,
                fontSize = 12.sp,
                color = Color(0xFFB44736)
            )
        }
    }
}

@Composable
internal fun CommunityLabeledTextField(
    label: String,
    isRequired: Boolean,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    maxLength: Int,
    singleLine: Boolean,
    minHeightDp: Int = 52,
    errorMessage: String? = null
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        CommunityFieldLabel(label = label, isRequired = isRequired)

        val borderColor = if (errorMessage != null) Color(0xFFB44736) else Color(0xFFEEDFD6)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = minHeightDp.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Color.White)
                .border(1.dp, borderColor, RoundedCornerShape(14.dp))
                .padding(14.dp),
            contentAlignment = if (singleLine) Alignment.CenterStart else Alignment.TopStart
        ) {
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = singleLine,
                textStyle = TextStyle(
                    fontSize = 15.sp,
                    color = Color(0xFF352A26),
                    lineHeight = 21.sp
                ),
                cursorBrush = SolidColor(Color(0xFFA54E32)),
                modifier = Modifier.fillMaxWidth(),
                decorationBox = { innerTextField ->
                    if (value.isEmpty()) {
                        Text(
                            text = placeholder,
                            fontSize = 15.sp,
                            color = Color(0xFF84736B)
                        )
                    }
                    innerTextField()
                }
            )
        }

        if (errorMessage != null) {
            Text(
                text = errorMessage,
                fontSize = 12.sp,
                color = Color(0xFFB44736)
            )
        }

        Text(
            text = "${value.length} / $maxLength",
            fontSize = 11.sp,
            color = if (value.length > maxLength) Color(0xFFB44736) else Color(0xFF84736B),
            textAlign = TextAlign.End,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
internal fun CommunityRadioIndicator(selected: Boolean) {
    Box(
        modifier = Modifier
            .size(18.dp)
            .clip(CircleShape)
            .border(
                width = if (selected) 5.dp else 1.5.dp,
                color = if (selected) Color(0xFFA54E32) else Color(0xFF84736B),
                shape = CircleShape
            )
            .background(Color.White, CircleShape)
    )
}

@Composable
internal fun CommunityCheckCircleIndicator(checked: Boolean) {
    Box(
        modifier = Modifier
            .size(18.dp)
            .clip(CircleShape)
            .background(if (checked) Color(0xFFA54E32) else Color.White, CircleShape)
            .border(
                width = 1.5.dp,
                color = if (checked) Color(0xFFA54E32) else Color(0xFF84736B),
                shape = CircleShape
            ),
        contentAlignment = Alignment.Center
    ) {
        if (checked) {
            Icon(
                painter = painterResource(id = R.drawable.check),
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(11.dp)
            )
        }
    }
}

@Composable
internal fun CommunityPillSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val trackColor by animateColorAsState(
        targetValue = if (checked) Color(0xFFA54E32) else Color(0xFF84736B),
        label = "switchTrack"
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 21.dp else 3.dp,
        label = "switchThumb"
    )

    Box(
        modifier = Modifier
            .size(width = 46.dp, height = 28.dp)
            .clip(RoundedCornerShape(100.dp))
            .background(trackColor)
            .clickable { onCheckedChange(!checked) },
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .offset { IntOffset(thumbOffset.roundToPx(), 0) }
                .size(22.dp)
                .clip(CircleShape)
                .background(Color.White)
        )
    }
}

@Composable
internal fun <T> CommunityRadioGroupField(
    label: String,
    isRequired: Boolean,
    options: List<T>,
    selected: T?,
    optionTitle: (T) -> String,
    onSelect: (T) -> Unit,
    errorMessage: String? = null,
    helperText: String? = null
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        CommunityFieldLabel(label = label, isRequired = isRequired)

        val borderColor = if (errorMessage != null) Color(0xFFB44736) else Color(0xFFEEDFD6)
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = Color.White,
            border = BorderStroke(1.dp, borderColor),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                options.forEachIndexed { index, option ->
                    val isSelected = option == selected
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 46.dp)
                            .clickable { onSelect(option) }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CommunityRadioIndicator(selected = isSelected)
                        Text(
                            text = optionTitle(option),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Normal,
                            color = Color(0xFF352A26)
                        )
                    }
                    if (index < options.lastIndex) {
                        HorizontalDivider(color = Color(0xFFEEDFD6), thickness = 1.dp)
                    }
                }
            }
        }

        if (errorMessage != null) {
            Text(
                text = errorMessage,
                fontSize = 12.sp,
                color = Color(0xFFB44736)
            )
        }

        if (helperText != null) {
            Text(
                text = helperText,
                fontSize = 12.sp,
                color = Color(0xFF84736B),
                lineHeight = 17.sp
            )
        }
    }
}

@Composable
internal fun CommunitySwitchCardField(
    label: String,
    isRequired: Boolean,
    stateText: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    errorMessage: String? = null,
    helperText: String? = null
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        CommunityFieldLabel(label = label, isRequired = isRequired)

        val borderColor = if (errorMessage != null) Color(0xFFB44736) else Color(0xFFEEDFD6)
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = Color.White,
            border = BorderStroke(1.dp, borderColor),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .clickable { onCheckedChange(!checked) }
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stateText,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Normal,
                    color = Color(0xFF352A26)
                )
                CommunityPillSwitch(
                    checked = checked,
                    onCheckedChange = onCheckedChange
                )
            }
        }

        if (errorMessage != null) {
            Text(
                text = errorMessage,
                fontSize = 12.sp,
                color = Color(0xFFB44736)
            )
        }

        if (helperText != null) {
            Text(
                text = helperText,
                fontSize = 12.sp,
                color = Color(0xFF84736B),
                lineHeight = 17.sp
            )
        }
    }
}

@Composable
internal fun CommunityCategoriesSelectorField(
    label: String,
    isRequired: Boolean,
    availableCategories: List<String>,
    selectedCategories: List<String>,
    onToggleCategory: (String) -> Unit,
    onToggleAllCategories: () -> Unit = {},
    errorMessage: String? = null,
    helperText: String? = null
) {
    val allSelected = availableCategories.isNotEmpty() && selectedCategories.size == availableCategories.size

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        CommunityFieldLabel(label = label, isRequired = isRequired)

        val borderColor = if (errorMessage != null) Color(0xFFB44736) else Color(0xFFEEDFD6)
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = Color.White,
            border = BorderStroke(1.dp, borderColor),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 46.dp)
                        .clickable { onToggleAllCategories() }
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CommunityCheckCircleIndicator(checked = allSelected)
                    Text(
                        text = "Все разделы",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Normal,
                        color = Color(0xFF352A26)
                    )
                }

                availableCategories.forEach { cat ->
                    HorizontalDivider(color = Color(0xFFEEDFD6), thickness = 1.dp)
                    val isSelected = cat in selectedCategories
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 46.dp)
                            .clickable { onToggleCategory(cat) }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CommunityCheckCircleIndicator(checked = isSelected)
                        Text(
                            text = cat,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Normal,
                            color = Color(0xFF352A26)
                        )
                    }
                }
            }
        }

        if (errorMessage != null) {
            Text(
                text = errorMessage,
                fontSize = 12.sp,
                color = Color(0xFFB44736)
            )
        }

        if (helperText != null) {
            Text(
                text = helperText,
                fontSize = 12.sp,
                color = Color(0xFF84736B),
                lineHeight = 17.sp
            )
        }
    }
}

@Composable
internal fun UnsavedChangesDialog(
    onConfirmLeave: () -> Unit,
    onStay: () -> Unit
) {
    Dialog(onDismissRequest = onStay) {
        UnsavedChangesDialogContent(
            onConfirmLeave = onConfirmLeave,
            onStay = onStay
        )
    }
}

@Composable
internal fun UnsavedChangesDialogContent(
    onConfirmLeave: () -> Unit,
    onStay: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF8F4)),
        border = BorderStroke(1.dp, Color(0xFFEEDFD6)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Text(
                text = "Есть несохранённые изменения. Покинуть страницу?",
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFF352A26),
                lineHeight = 26.sp
            )

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onConfirmLeave,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF7C5AC)),
                    elevation = ButtonDefaults.buttonElevation(0.dp)
                ) {
                    Text(
                        text = "Покинуть",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF352A26)
                    )
                }

                Button(
                    onClick = onStay,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFCE9DE)),
                    elevation = ButtonDefaults.buttonElevation(0.dp)
                ) {
                    Text(
                        text = "Остаться",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF352A26)
                    )
                }
            }
        }
    }
}

@Preview(name = "1. Создание сообщества — пустая форма", showBackground = true, heightDp = 2650)
@Composable
fun Preview_CreateCommunity_Default() {
    ShelfTheme {
        CreateCommunityContent(
            uiState = CreateCommunityUiState(),
            onBackClick = {},
            onConfirmLeave = {},
            onDismissUnsavedDialog = {},
            onPickAvatar = {},
            onRemoveAvatar = {},
            onPickBanner = {},
            onRemoveBanner = {},
            onTitleChange = {},
            onDescriptionChange = {},
            onAccessTypeSelect = {},
            onWhoCanPublishSelect = {},
            onProposalOptionSelect = {},
            onAnonymousOptionSelect = {},
            onToggleCategory = {},
            onToggleAllCategories = {},
            onRulesChange = {},
            onSubmitClick = {},
            onDismissBanner = {}
        )
    }
}

@Preview(name = "2. Создание сообщества — заполненная форма", showBackground = true, heightDp = 2650)
@Composable
fun Preview_CreateCommunity_Filled() {
    ShelfTheme {
        CreateCommunityContent(
            uiState = CreateCommunityUiState(
                title = "Книжный уголок",
                description = "Обсуждаем современные романы, классику и делимся рекомендациями.",
                accessType = CommunityAccessType.PRIVATE,
                whoCanPublish = WhoCanPublishOption.OWNER_ONLY,
                proposalOption = ProposalOption.ENABLED,
                anonymousOption = AnonymousOption.ALLOWED,
                selectedCategories = listOf("Книги", "Манга"),
                rulesText = "1. Уважение к участникам.\n2. Спойлеры под тегом."
            ),
            onBackClick = {},
            onConfirmLeave = {},
            onDismissUnsavedDialog = {},
            onPickAvatar = {},
            onRemoveAvatar = {},
            onPickBanner = {},
            onRemoveBanner = {},
            onTitleChange = {},
            onDescriptionChange = {},
            onAccessTypeSelect = {},
            onWhoCanPublishSelect = {},
            onProposalOptionSelect = {},
            onAnonymousOptionSelect = {},
            onToggleCategory = {},
            onToggleAllCategories = {},
            onRulesChange = {},
            onSubmitClick = {},
            onDismissBanner = {}
        )
    }
}

@Preview(name = "3. Создание сообщества — ошибки валидации", showBackground = true, heightDp = 3000)
@Composable
fun Preview_CreateCommunity_Errors() {
    ShelfTheme {
        CreateCommunityContent(
            uiState = CreateCommunityUiState(
                title = "А",
                description = "x".repeat(505),
                accessType = null,
                whoCanPublish = null,
                proposalOption = null,
                anonymousOption = null,
                selectedCategories = emptyList(),
                titleError = "Название должно содержать от 3 до 64 символов",
                descriptionError = "Описание не должно превышать 500 символов",
                avatarError = "Поддерживаются только изображения в форматах JPEG, PNG и WebP",
                bannerError = "Размер файла не должен превышать 5 МБ",
                accessTypeError = "Выберите значение из списка",
                whoCanPublishError = "Выберите значение из списка",
                proposalOptionError = "Выберите значение из списка",
                anonymousOptionError = "Выберите значение из списка",
                categoriesError = "Выберите значение из списка",
                rulesError = "Правила содержат недопустимые символы",
                limitError = "Нельзя создать больше 10 сообществ"
            ),
            onBackClick = {},
            onConfirmLeave = {},
            onDismissUnsavedDialog = {},
            onPickAvatar = {},
            onRemoveAvatar = {},
            onPickBanner = {},
            onRemoveBanner = {},
            onTitleChange = {},
            onDescriptionChange = {},
            onAccessTypeSelect = {},
            onWhoCanPublishSelect = {},
            onProposalOptionSelect = {},
            onAnonymousOptionSelect = {},
            onToggleCategory = {},
            onToggleAllCategories = {},
            onRulesChange = {},
            onSubmitClick = {},
            onDismissBanner = {}
        )
    }
}

@Preview(name = "4. Создание сообщества — баннер ошибки", showBackground = true, device = "id:pixel_5")
@Composable
fun Preview_CreateCommunity_ErrorBanner() {
    ShelfTheme {
        CreateCommunityContent(
            uiState = CreateCommunityUiState(
                bannerNotification = "Не удалось создать сообщество. Попробуйте позже",
                bannerType = BannerType.Failed
            ),
            onBackClick = {},
            onConfirmLeave = {},
            onDismissUnsavedDialog = {},
            onPickAvatar = {},
            onRemoveAvatar = {},
            onPickBanner = {},
            onRemoveBanner = {},
            onTitleChange = {},
            onDescriptionChange = {},
            onAccessTypeSelect = {},
            onWhoCanPublishSelect = {},
            onProposalOptionSelect = {},
            onAnonymousOptionSelect = {},
            onToggleCategory = {},
            onToggleAllCategories = {},
            onRulesChange = {},
            onSubmitClick = {},
            onDismissBanner = {}
        )
    }
}

@Preview(name = "5. Диалог — Несохранённые изменения", showBackground = true)
@Composable
fun Preview_Dialog_UnsavedChanges() {
    ShelfTheme {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0x5C211A17))
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            UnsavedChangesDialogContent(
                onConfirmLeave = {},
                onStay = {}
            )
        }
    }
}
