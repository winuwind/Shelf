package ru.shelf.client.android.ui.screens.communities

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.viewmodel.compose.viewModel
import ru.shelf.client.android.R
import ru.shelf.client.android.data.AnonymousOption
import ru.shelf.client.android.data.CURRENT_USER_ID
import ru.shelf.client.android.data.CommunityAccessType
import ru.shelf.client.android.data.Friend
import ru.shelf.client.android.data.ProposalOption
import ru.shelf.client.android.data.PublicationItem
import ru.shelf.client.android.data.PublicationStatus
import ru.shelf.client.android.data.WhoCanPublishOption
import ru.shelf.client.android.data.formatMembersCount
import ru.shelf.client.android.ui.components.BannerType
import ru.shelf.client.android.ui.components.CommunityAvatarImage
import ru.shelf.client.android.ui.components.CommunityBannerImage
import ru.shelf.client.android.ui.components.FloatingNotificationBannerHost
import ru.shelf.client.android.ui.components.PublicationCard
import ru.shelf.client.android.ui.theme.ShelfTheme
import ru.shelf.client.android.ui.viewModels.CommunityManagementUiState
import ru.shelf.client.android.ui.viewModels.CommunityManagementViewModel
import ru.shelf.client.android.ui.viewModels.ManagementSection

@Composable
fun CommunityManagementScreen(
    communityId: String = "owner_1",
    currentUserId: String? = CURRENT_USER_ID,
    viewModel: CommunityManagementViewModel = viewModel(),
    onBackClick: () -> Unit = {},
    onCommunityDeleted: () -> Unit = onBackClick,
    onOpenPublicationClick: (String) -> Unit = {},
    onAuthorClick: (String) -> Unit = {},
    onObjectClick: (String) -> Unit = {},
    onCollectionClick: (String) -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current

    LaunchedEffect(communityId) {
        viewModel.loadCommunity(communityId)
    }

    LaunchedEffect(uiState.isDeleted) {
        if (uiState.isDeleted) {
            onCommunityDeleted()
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
        viewModel.requestBack(onBackClick)
    }

    CommunityManagementContent(
        uiState = uiState,
        currentUserId = currentUserId,
        onBackClick = { viewModel.requestBack(onBackClick) },
        onConfirmLeave = {
            viewModel.dismissUnsavedDialog()
            onBackClick()
        },
        onDismissUnsavedDialog = { viewModel.dismissUnsavedDialog() },
        onSelectSection = { viewModel.selectSection(it) },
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
        onAccessTypeClick = { viewModel.onAccessTypeClick(it) },
        onConfirmAccessTypeChange = { viewModel.confirmAccessTypeChange() },
        onDismissAccessTypeDialog = { viewModel.dismissAccessTypeDialog() },
        onWhoCanPublishSelect = { viewModel.onWhoCanPublishSelect(it) },
        onProposalOptionSelect = { viewModel.onProposalOptionSelect(it) },
        onAnonymousOptionSelect = { viewModel.onAnonymousOptionSelect(it) },
        onToggleCategory = { viewModel.toggleCategory(it) },
        onToggleAllCategories = { viewModel.toggleAllCategories() },
        onRulesChange = { viewModel.onRulesChange(it) },
        onSaveSettings = { viewModel.saveSettings() },
        onAcceptJoinRequest = { viewModel.acceptJoinRequest(it) },
        onDeclineJoinRequest = { viewModel.declineJoinRequest(it) },
        onApproveProposal = { viewModel.approveProposal(it) },
        onOpenRejectProposalDialog = { viewModel.openRejectProposalDialog(it) },
        onCloseRejectProposalDialog = { viewModel.closeRejectProposalDialog() },
        onRejectionReasonChange = { viewModel.onRejectionReasonChange(it) },
        onConfirmRejectProposal = { viewModel.confirmRejectProposal() },
        onDeleteConfirmInputChange = { viewModel.onDeleteConfirmInputChange(it) },
        onConfirmDelete = { viewModel.confirmDeleteCommunity() },
        onDismissBanner = { viewModel.dismissBanner() },
        onOpenPublicationClick = onOpenPublicationClick,
        onAuthorClick = onAuthorClick,
        onObjectClick = onObjectClick,
        onCollectionClick = onCollectionClick
    )
}

@Composable
fun CommunityManagementContent(
    uiState: CommunityManagementUiState,
    currentUserId: String? = CURRENT_USER_ID,
    onBackClick: () -> Unit,
    onConfirmLeave: () -> Unit,
    onDismissUnsavedDialog: () -> Unit,
    onSelectSection: (ManagementSection) -> Unit,
    onPickAvatar: () -> Unit,
    onRemoveAvatar: () -> Unit,
    onPickBanner: () -> Unit,
    onRemoveBanner: () -> Unit,
    onTitleChange: (String) -> Unit,
    onDescriptionChange: (String) -> Unit,
    onAccessTypeClick: (CommunityAccessType) -> Unit,
    onConfirmAccessTypeChange: () -> Unit,
    onDismissAccessTypeDialog: () -> Unit,
    onWhoCanPublishSelect: (WhoCanPublishOption) -> Unit,
    onProposalOptionSelect: (ProposalOption) -> Unit,
    onAnonymousOptionSelect: (AnonymousOption) -> Unit,
    onToggleCategory: (String) -> Unit,
    onToggleAllCategories: () -> Unit = {},
    onRulesChange: (String) -> Unit,
    onSaveSettings: () -> Unit,
    onAcceptJoinRequest: (Friend) -> Unit,
    onDeclineJoinRequest: (Friend) -> Unit,
    onApproveProposal: (String) -> Unit,
    onOpenRejectProposalDialog: (String) -> Unit,
    onCloseRejectProposalDialog: () -> Unit,
    onRejectionReasonChange: (String) -> Unit,
    onConfirmRejectProposal: () -> Unit,
    onDeleteConfirmInputChange: (String) -> Unit,
    onConfirmDelete: () -> Unit,
    onDismissBanner: () -> Unit,
    onOpenPublicationClick: (String) -> Unit = {},
    onAuthorClick: (String) -> Unit = {},
    onObjectClick: (String) -> Unit = {},
    onCollectionClick: (String) -> Unit = {}
) {
    if (uiState.isUnsavedDialogVisible) {
        UnsavedChangesDialog(
            onConfirmLeave = onConfirmLeave,
            onStay = onDismissUnsavedDialog
        )
    }

    uiState.pendingAccessTypeChange?.let { targetType ->
        PrivacyChangeConfirmationDialog(
            targetAccessType = targetType,
            pendingRequestsCount = uiState.joinRequests.size,
            onConfirm = onConfirmAccessTypeChange,
            onDismiss = onDismissAccessTypeDialog
        )
    }

    if (uiState.isRejectProposalDialogVisible) {
        RejectProposalReasonDialog(
            reasonInput = uiState.rejectionReasonInput,
            reasonError = uiState.rejectionReasonError,
            onReasonChange = onRejectionReasonChange,
            onDismiss = onCloseRejectProposalDialog,
            onConfirm = onConfirmRejectProposal
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFFFF9F5))
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 32.dp)
        ) {
            // Top Header (Figma 905:3083)
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .defaultMinSize(minHeight = 28.dp)
                            .clickable { onBackClick() }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.back_arrow_to_certain_screen),
                            contentDescription = "К сообществу",
                            tint = Color.Unspecified,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "К сообществу",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Normal,
                            color = Color(0xFFA54E32)
                        )
                    }

                    Text(
                        text = "Управление сообществом",
                        fontSize = 26.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF352A26),
                        lineHeight = 31.2.sp
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CommunityAvatarImage(
                            avatarUrl = uiState.savedAvatarUrl,
                            modifier = Modifier.size(48.dp),
                            cornerRadius = 12.dp
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = uiState.savedTitle,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF352A26)
                            )
                            val typeLabel = if (uiState.savedIsPrivate) "Приватное сообщество" else "Открытое сообщество"
                            Text(
                                text = "$typeLabel ${formatMembersCount(uiState.savedMembersCount)}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Normal,
                                color = Color(0xFF84736B)
                            )
                        }
                    }

                    Text(
                        text = "Ваша роль: Владелец",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Normal,
                        color = Color(0xFF84736B)
                    )
                }
                HorizontalDivider(color = Color(0xFFEEDFD6), thickness = 1.dp)
            }

            // Vertical Navigation Tabs (Заявки strictly shown ONLY when savedIsPrivate == true)
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    uiState.visibleSections.forEach { section ->
                        val isSelected = uiState.activeSection == section
                        val showBadge = section == ManagementSection.JOIN_REQUESTS ||
                            section == ManagementSection.PROPOSALS
                        val badgeCount = when (section) {
                            ManagementSection.JOIN_REQUESTS -> uiState.joinRequests.size
                            ManagementSection.PROPOSALS -> uiState.proposedPublications.size
                            else -> 0
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 24.dp)
                                .clickable { onSelectSection(section) }
                                .padding(horizontal = 20.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = section.title,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Normal,
                                color = if (isSelected) Color(0xFFA54E32) else Color(0xFF84736B)
                            )

                            if (showBadge) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(100.dp))
                                        .background(Color(0xFFFFE8DA))
                                        .padding(horizontal = 8.dp, vertical = 3.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = badgeCount.toString(),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Normal,
                                        color = Color(0xFFA54E32)
                                    )
                                }
                            }
                        }
                    }
                }
                HorizontalDivider(color = Color(0xFFEEDFD6), thickness = 1.dp)
            }

            // Active Section Content
            when (uiState.activeSection) {
                ManagementSection.SETTINGS -> {
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 20.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            // Exact field order matching Figma 905:3076 & CreateCommunityScreen
                            CommunityLabeledTextField(
                                label = "Название сообщества",
                                isRequired = true,
                                value = uiState.titleInput,
                                onValueChange = onTitleChange,
                                placeholder = "Введите название (3–64 символов)",
                                maxLength = 64,
                                singleLine = true,
                                minHeightDp = 52,
                                errorMessage = uiState.titleError
                            )

                            CommunityLabeledTextField(
                                label = "Описание сообщества",
                                isRequired = false,
                                value = uiState.descriptionInput,
                                onValueChange = onDescriptionChange,
                                placeholder = "Добавьте описание (до 500 символов)",
                                maxLength = 500,
                                singleLine = false,
                                minHeightDp = 180,
                                errorMessage = uiState.descriptionError
                            )

                            CommunityImageEditSection(
                                label = "Изображение сообщества",
                                errorMessage = uiState.avatarError,
                                hasCustomImage = uiState.avatarUrl != null,
                                onUploadClick = onPickAvatar,
                                onRemoveClick = onRemoveAvatar
                            ) {
                                CommunityAvatarImage(
                                    avatarUrl = uiState.avatarUrl,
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

                            CommunityImageEditSection(
                                label = "Баннер сообщества",
                                errorMessage = uiState.bannerError,
                                hasCustomImage = uiState.bannerUrl != null,
                                onUploadClick = onPickBanner,
                                onRemoveClick = onRemoveBanner
                            ) {
                                CommunityBannerImage(
                                    bannerUrl = uiState.bannerUrl,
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

                            CommunityRadioGroupField(
                                label = "Тип доступа",
                                isRequired = true,
                                options = CommunityAccessType.entries,
                                selected = uiState.accessType,
                                optionTitle = { it.title },
                                onSelect = onAccessTypeClick,
                                helperText = "В приватном сообществе публикации видят только участники, а вступление требует одобрения."
                            )

                            CommunityRadioGroupField(
                                label = "Кто может публиковать",
                                isRequired = true,
                                options = listOf(WhoCanPublishOption.ALL_MEMBERS, WhoCanPublishOption.OWNER_ONLY),
                                selected = uiState.whoCanPublish,
                                optionTitle = { it.title },
                                onSelect = onWhoCanPublishSelect,
                                helperText = "Выберите «Только владелец», если хотите вести персональный канал."
                            )

                            CommunitySwitchCardField(
                                label = "Предложение публикаций",
                                isRequired = true,
                                stateText = if (uiState.proposalOption == ProposalOption.ENABLED) "Разрешено" else "Запрещено",
                                checked = uiState.proposalOption == ProposalOption.ENABLED,
                                onCheckedChange = { enabled ->
                                    onProposalOptionSelect(if (enabled) ProposalOption.ENABLED else ProposalOption.DISABLED)
                                },
                                helperText = "Участники смогут предлагать публикации, которые появятся в сообществе после проверки."
                            )

                            CommunitySwitchCardField(
                                label = "Анонимные публикации",
                                isRequired = true,
                                stateText = if (uiState.anonymousOption == AnonymousOption.ALLOWED) "Разрешены" else "Запрещены",
                                checked = uiState.anonymousOption == AnonymousOption.ALLOWED,
                                onCheckedChange = { allowed ->
                                    onAnonymousOptionSelect(if (allowed) AnonymousOption.ALLOWED else AnonymousOption.DISALLOWED)
                                },
                                helperText = "Автор сможет скрыть своё имя в публикации."
                            )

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

                            CommunityLabeledTextField(
                                label = "Правила сообщества",
                                isRequired = false,
                                value = uiState.rulesInput,
                                onValueChange = onRulesChange,
                                placeholder = "Добавьте правила сообщества (до 5000 символов)",
                                maxLength = 5000,
                                singleLine = false,
                                minHeightDp = 180,
                                errorMessage = uiState.rulesError
                            )

                            Button(
                                onClick = onSaveSettings,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF7C5AC)),
                                elevation = ButtonDefaults.buttonElevation(0.dp)
                            ) {
                                Text(
                                    text = "Сохранить",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFF352A26)
                                )
                            }
                        }
                    }
                }

                ManagementSection.JOIN_REQUESTS -> {
                    if (uiState.joinRequests.isEmpty()) {
                        item {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 24.dp, vertical = 80.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color(0xFFFFE8DA)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        painter = painterResource(id = R.drawable.community_application_status),
                                        contentDescription = null,
                                        tint = Color.Unspecified,
                                        modifier = Modifier.size(30.72.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(14.dp))
                                Text(
                                    text = "Новых заявок нет",
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFF352A26),
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    } else {
                        item { Spacer(modifier = Modifier.height(14.dp)) }
                        items(uiState.joinRequests, key = { it.id }) { req ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 6.dp),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = Color.White),
                                border = BorderStroke(1.dp, Color(0xFFEEDFD6)),
                                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(44.dp)
                                                .clip(CircleShape)
                                                .background(Color(0xFFFFE8DA)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = req.initial,
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Normal,
                                                color = Color(0xFFA54E32)
                                            )
                                        }
                                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(
                                                text = req.name,
                                                fontSize = 15.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = Color(0xFF352A26)
                                            )
                                            Text(
                                                text = "Заявка подана недавно",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Normal,
                                                color = Color(0xFF84736B)
                                            )
                                        }
                                    }

                                    // LEFT = "Принять" (#F7C5AC), RIGHT = "Отклонить" (#FFF0E5) (Figma 525:81563)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Button(
                                            onClick = { onAcceptJoinRequest(req) },
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(38.dp),
                                            shape = RoundedCornerShape(10.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF7C5AC)),
                                            elevation = ButtonDefaults.buttonElevation(0.dp),
                                            contentPadding = PaddingValues(horizontal = 12.dp)
                                        ) {
                                            Text(
                                                text = "Принять",
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = Color(0xFF352A26)
                                            )
                                        }

                                        Button(
                                            onClick = { onDeclineJoinRequest(req) },
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(38.dp),
                                            shape = RoundedCornerShape(10.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFF0E5)),
                                            elevation = ButtonDefaults.buttonElevation(0.dp),
                                            contentPadding = PaddingValues(horizontal = 12.dp)
                                        ) {
                                            Text(
                                                text = "Отклонить",
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = Color(0xFFA54E32)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                ManagementSection.PROPOSALS -> {
                    if (uiState.proposedPublications.isEmpty()) {
                        item {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 24.dp, end = 24.dp, top = 120.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = "Предложенных публикаций нет",
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFF352A26),
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = "Новые предложения участников появятся здесь.",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Normal,
                                    color = Color(0xFF84736B),
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    } else {
                        item {
                            Text(
                                text = "Сначала отправленные раньше",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Normal,
                                color = Color(0xFF84736B),
                                modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 6.dp)
                            )
                        }
                        items(uiState.proposedPublications, key = { it.id }) { prop ->
                            Box(modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)) {
                                PublicationCard(
                                    publicationId = prop.id,
                                    currentUserId = currentUserId,
                                    fallbackPublication = prop,
                                    showCommunityHeader = false,
                                    onAuthorClick = onAuthorClick,
                                    onOpenPublicationClick = onOpenPublicationClick,
                                    onObjectClick = onObjectClick,
                                    onCollectionClick = onCollectionClick,
                                    onApproveClick = { onApproveProposal(prop.id) },
                                    onRejectClick = { onOpenRejectProposalDialog(prop.id) }
                                )
                            }
                        }
                    }
                }

                ManagementSection.DELETE -> {
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 20.dp, end = 20.dp, top = 64.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFFFE8DA)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    painter = painterResource(id = R.drawable.triangle_alert),
                                    contentDescription = null,
                                    tint = Color(0xFFA54E32),
                                    modifier = Modifier.size(24.dp)
                                )
                            }

                            Text(
                                text = "Сообщество, все его публикации и комментарии будут удалены без возможности восстановления",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Normal,
                                color = Color(0xFF352A26),
                                textAlign = TextAlign.Center,
                                lineHeight = 26.sp
                            )

                            Spacer(modifier = Modifier.height(4.dp))

                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                val borderColor = if (uiState.deleteConfirmError != null) Color(0xFFB44736) else Color(0xFFEEDFD6)
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 52.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(Color.White)
                                        .border(1.dp, borderColor, RoundedCornerShape(14.dp))
                                        .padding(horizontal = 14.dp, vertical = 14.dp),
                                    contentAlignment = Alignment.CenterStart
                                ) {
                                    BasicTextField(
                                        value = uiState.deleteConfirmInput,
                                        onValueChange = onDeleteConfirmInputChange,
                                        singleLine = true,
                                        textStyle = TextStyle(
                                            fontSize = 15.sp,
                                            color = Color(0xFF352A26)
                                        ),
                                        cursorBrush = SolidColor(Color(0xFFA54E32)),
                                        modifier = Modifier.fillMaxWidth(),
                                        decorationBox = { innerTextField ->
                                            if (uiState.deleteConfirmInput.isEmpty()) {
                                                Text(
                                                    text = "Введите название сообщества для подтверждения",
                                                    fontSize = 14.sp,
                                                    color = Color(0xFF84736B)
                                                )
                                            }
                                            innerTextField()
                                        }
                                    )
                                }

                                if (uiState.deleteConfirmError != null) {
                                    Text(
                                        text = uiState.deleteConfirmError,
                                        fontSize = 12.sp,
                                        color = Color(0xFFB44736)
                                    )
                                }
                            }

                            val isNameMatch = uiState.deleteConfirmInput.trim() == uiState.savedTitle.trim()
                            Button(
                                onClick = onConfirmDelete,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFFDE6B3B)
                                ),
                                elevation = ButtonDefaults.buttonElevation(0.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .alpha(if (isNameMatch) 1f else 0.5f)
                            ) {
                                Text(
                                    text = "Удалить сообщество",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }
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
fun PrivacyChangeConfirmationDialog(
    targetAccessType: CommunityAccessType,
    pendingRequestsCount: Int,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        PrivacyChangeConfirmationDialogContent(
            targetAccessType = targetAccessType,
            pendingRequestsCount = pendingRequestsCount,
            onConfirm = onConfirm,
            onDismiss = onDismiss
        )
    }
}

@Composable
fun PrivacyChangeConfirmationDialogContent(
    targetAccessType: CommunityAccessType,
    pendingRequestsCount: Int,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val isBecomingPrivate = targetAccessType == CommunityAccessType.PRIVATE
    val title = if (isBecomingPrivate) {
        "Сделать сообщество приватным?"
    } else {
        "Сделать сообщество открытым?"
    }
    val description = if (isBecomingPrivate) {
        "Новые пользователи смогут вступить только после одобрения заявки."
    } else if (pendingRequestsCount > 0) {
        "Ожидающие заявки на вступление ($pendingRequestsCount) будут приняты автоматически."
    } else {
        "Любой пользователь сможет просматривать публикации и вступать без одобрения заявки."
    }
    val confirmLabel = if (isBecomingPrivate) "Сделать приватным" else "Сделать открытым"

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF8F4)),
        border = BorderStroke(1.dp, Color(0xFFEEDFD6)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = title,
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFF352A26)
            )

            Text(
                text = description,
                fontSize = 14.sp,
                color = Color(0xFF84736B),
                lineHeight = 20.sp
            )

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onConfirm,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF7C5AC)),
                    shape = RoundedCornerShape(14.dp),
                    elevation = ButtonDefaults.buttonElevation(0.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text(
                        text = confirmLabel,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF352A26)
                    )
                }

                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFCE9DE)),
                    shape = RoundedCornerShape(14.dp),
                    elevation = ButtonDefaults.buttonElevation(0.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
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
}

@Composable
fun RejectProposalReasonDialog(
    reasonInput: String,
    reasonError: String?,
    onReasonChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        RejectProposalReasonDialogContent(
            reasonInput = reasonInput,
            reasonError = reasonError,
            onReasonChange = onReasonChange,
            onDismiss = onDismiss,
            onConfirm = onConfirm
        )
    }
}

@Composable
fun RejectProposalReasonDialogContent(
    reasonInput: String,
    reasonError: String?,
    onReasonChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val isOverLimit = reasonInput.length > 500
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF8F4)),
        border = BorderStroke(1.dp, Color(0xFFEEDFD6)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Отклонить публикацию",
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFF352A26)
            )

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Причина отклонения",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF352A26)
                )
                Text(
                    text = "Необязательно · до 500 символов",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Normal,
                    color = Color(0xFF84736B)
                )

                val borderColor = if (isOverLimit || reasonError != null) Color(0xFFB44736) else Color(0xFFEEDFD6)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 128.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.White)
                        .border(1.dp, borderColor, RoundedCornerShape(10.dp))
                        .padding(12.dp)
                ) {
                    BasicTextField(
                        value = reasonInput,
                        onValueChange = onReasonChange,
                        textStyle = TextStyle(
                            fontSize = 14.sp,
                            color = Color(0xFF352A26),
                            lineHeight = 20.sp
                        ),
                        cursorBrush = SolidColor(Color(0xFFA54E32)),
                        modifier = Modifier.fillMaxWidth(),
                        decorationBox = { innerTextField ->
                            if (reasonInput.isEmpty()) {
                                Text(
                                    text = "Укажите причину, если хотите пояснить решение автору",
                                    fontSize = 14.sp,
                                    color = Color(0xFF84736B),
                                    lineHeight = 20.sp
                                )
                            }
                            innerTextField()
                        }
                    )
                }

                // Left-aligned counter BELOW textarea (Figma 832:3468)
                Text(
                    text = "${reasonInput.length}/500",
                    fontSize = 11.sp,
                    color = if (isOverLimit) Color(0xFFB44736) else Color(0xFF84736B),
                    textAlign = TextAlign.Start,
                    modifier = Modifier.fillMaxWidth()
                )

                if (reasonError != null) {
                    Text(
                        text = reasonError,
                        fontSize = 12.sp,
                        color = Color(0xFFB44736)
                    )
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onConfirm,
                    enabled = !isOverLimit,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFB44736),
                        disabledContainerColor = Color(0xFFB44736).copy(alpha = 0.4f)
                    ),
                    shape = RoundedCornerShape(14.dp),
                    elevation = ButtonDefaults.buttonElevation(0.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text(
                        text = "Отклонить",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                }

                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFCE9DE)),
                    shape = RoundedCornerShape(14.dp),
                    elevation = ButtonDefaults.buttonElevation(0.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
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
}

@Preview(name = "1. Управление — Настройки (Открытое, без Заявок)", showBackground = true, heightDp = 2950)
@Composable
fun Preview_Management_Settings_Open() {
    ShelfTheme {
        CommunityManagementContent(
            uiState = CommunityManagementUiState(
                savedTitle = "Моё личное сообщество",
                savedIsPrivate = false,
                savedMembersCount = 48,
                titleInput = "Моё личное сообщество",
                descriptionInput = "Уютное пространство для обсуждения книг и фильмов.",
                selectedCategories = listOf("Книги", "Фильмы"),
                proposedPublications = listOf(
                    PublicationItem(
                        id = "prop_o1",
                        communityId = "owner_1",
                        authorId = "user_ivan_sokolov",
                        date = "Сегодня в 11:30",
                        text = "Предлагаю обсудить новинки.",
                        status = PublicationStatus.PENDING
                    )
                )
            ),
            onBackClick = {}, onConfirmLeave = {}, onDismissUnsavedDialog = {}, onSelectSection = {},
            onPickAvatar = {}, onRemoveAvatar = {}, onPickBanner = {}, onRemoveBanner = {},
            onTitleChange = {}, onDescriptionChange = {}, onAccessTypeClick = {},
            onConfirmAccessTypeChange = {}, onDismissAccessTypeDialog = {},
            onWhoCanPublishSelect = {}, onProposalOptionSelect = {}, onAnonymousOptionSelect = {},
            onToggleCategory = {}, onToggleAllCategories = {}, onRulesChange = {}, onSaveSettings = {},
            onAcceptJoinRequest = {}, onDeclineJoinRequest = {}, onApproveProposal = {},
            onOpenRejectProposalDialog = {}, onCloseRejectProposalDialog = {}, onRejectionReasonChange = {},
            onConfirmRejectProposal = {}, onDeleteConfirmInputChange = {}, onConfirmDelete = {}, onDismissBanner = {}
        )
    }
}

@Preview(name = "2. Управление — Настройки (Приватное, с Заявками)", showBackground = true, device = "id:pixel_5")
@Composable
fun Preview_Management_Settings_Private() {
    ShelfTheme {
        CommunityManagementContent(
            uiState = CommunityManagementUiState(
                savedTitle = "Закрытый киноклуб",
                savedIsPrivate = true,
                savedMembersCount = 15,
                titleInput = "Закрытый киноклуб",
                accessType = CommunityAccessType.PRIVATE,
                joinRequests = listOf(Friend("1", "Екатерина Морозова", "Е", 0xFFDAE2D6)),
                proposedPublications = emptyList()
            ),
            onBackClick = {}, onConfirmLeave = {}, onDismissUnsavedDialog = {}, onSelectSection = {},
            onPickAvatar = {}, onRemoveAvatar = {}, onPickBanner = {}, onRemoveBanner = {},
            onTitleChange = {}, onDescriptionChange = {}, onAccessTypeClick = {},
            onConfirmAccessTypeChange = {}, onDismissAccessTypeDialog = {},
            onWhoCanPublishSelect = {}, onProposalOptionSelect = {}, onAnonymousOptionSelect = {},
            onToggleCategory = {}, onToggleAllCategories = {}, onRulesChange = {}, onSaveSettings = {},
            onAcceptJoinRequest = {}, onDeclineJoinRequest = {}, onApproveProposal = {},
            onOpenRejectProposalDialog = {}, onCloseRejectProposalDialog = {}, onRejectionReasonChange = {},
            onConfirmRejectProposal = {}, onDeleteConfirmInputChange = {}, onConfirmDelete = {}, onDismissBanner = {}
        )
    }
}

@Preview(name = "3. Управление — Настройки (Ошибки и баннер)", showBackground = true, device = "id:pixel_5")
@Composable
fun Preview_Management_Settings_Errors() {
    ShelfTheme {
        CommunityManagementContent(
            uiState = CommunityManagementUiState(
                savedTitle = "Моё личное сообщество",
                savedIsPrivate = false,
                savedMembersCount = 48,
                titleInput = "",
                titleError = "Введите название сообщества",
                bannerNotification = "Не удалось сохранить изменения. Попробуйте позже",
                bannerType = BannerType.Failed
            ),
            onBackClick = {}, onConfirmLeave = {}, onDismissUnsavedDialog = {}, onSelectSection = {},
            onPickAvatar = {}, onRemoveAvatar = {}, onPickBanner = {}, onRemoveBanner = {},
            onTitleChange = {}, onDescriptionChange = {}, onAccessTypeClick = {},
            onConfirmAccessTypeChange = {}, onDismissAccessTypeDialog = {},
            onWhoCanPublishSelect = {}, onProposalOptionSelect = {}, onAnonymousOptionSelect = {},
            onToggleCategory = {}, onToggleAllCategories = {}, onRulesChange = {}, onSaveSettings = {},
            onAcceptJoinRequest = {}, onDeclineJoinRequest = {}, onApproveProposal = {},
            onOpenRejectProposalDialog = {}, onCloseRejectProposalDialog = {}, onRejectionReasonChange = {},
            onConfirmRejectProposal = {}, onDeleteConfirmInputChange = {}, onConfirmDelete = {}, onDismissBanner = {}
        )
    }
}

@Preview(name = "4. Управление — Настройки (Баннер успеха)", showBackground = true, device = "id:pixel_5")
@Composable
fun Preview_Management_Settings_SuccessBanner() {
    ShelfTheme {
        CommunityManagementContent(
            uiState = CommunityManagementUiState(
                savedTitle = "Моё личное сообщество",
                savedIsPrivate = false,
                savedMembersCount = 48,
                titleInput = "Моё личное сообщество",
                bannerNotification = "Изменения успешно сохранены",
                bannerType = BannerType.Success
            ),
            onBackClick = {}, onConfirmLeave = {}, onDismissUnsavedDialog = {}, onSelectSection = {},
            onPickAvatar = {}, onRemoveAvatar = {}, onPickBanner = {}, onRemoveBanner = {},
            onTitleChange = {}, onDescriptionChange = {}, onAccessTypeClick = {},
            onConfirmAccessTypeChange = {}, onDismissAccessTypeDialog = {},
            onWhoCanPublishSelect = {}, onProposalOptionSelect = {}, onAnonymousOptionSelect = {},
            onToggleCategory = {}, onToggleAllCategories = {}, onRulesChange = {}, onSaveSettings = {},
            onAcceptJoinRequest = {}, onDeclineJoinRequest = {}, onApproveProposal = {},
            onOpenRejectProposalDialog = {}, onCloseRejectProposalDialog = {}, onRejectionReasonChange = {},
            onConfirmRejectProposal = {}, onDeleteConfirmInputChange = {}, onConfirmDelete = {}, onDismissBanner = {}
        )
    }
}

@Preview(name = "5. Управление — Заявки на вступление (Список)", showBackground = true, device = "id:pixel_5")
@Composable
fun Preview_Management_JoinRequests_List() {
    ShelfTheme {
        CommunityManagementContent(
            uiState = CommunityManagementUiState(
                savedTitle = "Закрытый киноклуб",
                savedIsPrivate = true,
                savedMembersCount = 15,
                activeSection = ManagementSection.JOIN_REQUESTS,
                joinRequests = listOf(
                    Friend("1", "Екатерина Морозова", "Е", 0xFFDAE2D6),
                    Friend("2", "Артём Васильев", "А", 0xFFE8D6C8)
                )
            ),
            onBackClick = {}, onConfirmLeave = {}, onDismissUnsavedDialog = {}, onSelectSection = {},
            onPickAvatar = {}, onRemoveAvatar = {}, onPickBanner = {}, onRemoveBanner = {},
            onTitleChange = {}, onDescriptionChange = {}, onAccessTypeClick = {},
            onConfirmAccessTypeChange = {}, onDismissAccessTypeDialog = {},
            onWhoCanPublishSelect = {}, onProposalOptionSelect = {}, onAnonymousOptionSelect = {},
            onToggleCategory = {}, onToggleAllCategories = {}, onRulesChange = {}, onSaveSettings = {},
            onAcceptJoinRequest = {}, onDeclineJoinRequest = {}, onApproveProposal = {},
            onOpenRejectProposalDialog = {}, onCloseRejectProposalDialog = {}, onRejectionReasonChange = {},
            onConfirmRejectProposal = {}, onDeleteConfirmInputChange = {}, onConfirmDelete = {}, onDismissBanner = {}
        )
    }
}

@Preview(name = "6. Управление — Заявки на вступление (Пусто)", showBackground = true, device = "id:pixel_5")
@Composable
fun Preview_Management_JoinRequests_Empty() {
    ShelfTheme {
        CommunityManagementContent(
            uiState = CommunityManagementUiState(
                savedTitle = "Закрытый киноклуб",
                savedIsPrivate = true,
                savedMembersCount = 15,
                activeSection = ManagementSection.JOIN_REQUESTS,
                joinRequests = emptyList()
            ),
            onBackClick = {}, onConfirmLeave = {}, onDismissUnsavedDialog = {}, onSelectSection = {},
            onPickAvatar = {}, onRemoveAvatar = {}, onPickBanner = {}, onRemoveBanner = {},
            onTitleChange = {}, onDescriptionChange = {}, onAccessTypeClick = {},
            onConfirmAccessTypeChange = {}, onDismissAccessTypeDialog = {},
            onWhoCanPublishSelect = {}, onProposalOptionSelect = {}, onAnonymousOptionSelect = {},
            onToggleCategory = {}, onToggleAllCategories = {}, onRulesChange = {}, onSaveSettings = {},
            onAcceptJoinRequest = {}, onDeclineJoinRequest = {}, onApproveProposal = {},
            onOpenRejectProposalDialog = {}, onCloseRejectProposalDialog = {}, onRejectionReasonChange = {},
            onConfirmRejectProposal = {}, onDeleteConfirmInputChange = {}, onConfirmDelete = {}, onDismissBanner = {}
        )
    }
}

@Preview(name = "7. Управление — Предложенные публикации (Список)", showBackground = true, device = "id:pixel_5")
@Composable
fun Preview_Management_Proposals_List() {
    ShelfTheme {
        CommunityManagementContent(
            uiState = CommunityManagementUiState(
                savedTitle = "Моё личное сообщество",
                savedIsPrivate = false,
                savedMembersCount = 48,
                activeSection = ManagementSection.PROPOSALS,
                proposedPublications = listOf(
                    PublicationItem(
                        id = "prop_o1",
                        communityId = "owner_1",
                        authorId = "user_ivan_sokolov",
                        date = "Сегодня в 11:30",
                        text = "Предлагаю обсудить экранизации классических романов последних пяти лет — какая показалась вам самой удачной?",
                        status = PublicationStatus.PENDING
                    ),
                    PublicationItem(
                        id = "prop_o2",
                        communityId = "owner_1",
                        authorId = "user_maria_orlova",
                        date = "Вчера в 19:45",
                        text = "Небольшой отзыв на книгу, которую прочитала за выходные.",
                        status = PublicationStatus.PENDING
                    )
                )
            ),
            onBackClick = {}, onConfirmLeave = {}, onDismissUnsavedDialog = {}, onSelectSection = {},
            onPickAvatar = {}, onRemoveAvatar = {}, onPickBanner = {}, onRemoveBanner = {},
            onTitleChange = {}, onDescriptionChange = {}, onAccessTypeClick = {},
            onConfirmAccessTypeChange = {}, onDismissAccessTypeDialog = {},
            onWhoCanPublishSelect = {}, onProposalOptionSelect = {}, onAnonymousOptionSelect = {},
            onToggleCategory = {}, onToggleAllCategories = {}, onRulesChange = {}, onSaveSettings = {},
            onAcceptJoinRequest = {}, onDeclineJoinRequest = {}, onApproveProposal = {},
            onOpenRejectProposalDialog = {}, onCloseRejectProposalDialog = {}, onRejectionReasonChange = {},
            onConfirmRejectProposal = {}, onDeleteConfirmInputChange = {}, onConfirmDelete = {}, onDismissBanner = {}
        )
    }
}

@Preview(name = "8. Управление — Предложенные публикации (Пусто)", showBackground = true, device = "id:pixel_5")
@Composable
fun Preview_Management_Proposals_Empty() {
    ShelfTheme {
        CommunityManagementContent(
            uiState = CommunityManagementUiState(
                savedTitle = "Моё личное сообщество",
                savedIsPrivate = false,
                savedMembersCount = 48,
                activeSection = ManagementSection.PROPOSALS,
                proposedPublications = emptyList()
            ),
            onBackClick = {}, onConfirmLeave = {}, onDismissUnsavedDialog = {}, onSelectSection = {},
            onPickAvatar = {}, onRemoveAvatar = {}, onPickBanner = {}, onRemoveBanner = {},
            onTitleChange = {}, onDescriptionChange = {}, onAccessTypeClick = {},
            onConfirmAccessTypeChange = {}, onDismissAccessTypeDialog = {},
            onWhoCanPublishSelect = {}, onProposalOptionSelect = {}, onAnonymousOptionSelect = {},
            onToggleCategory = {}, onToggleAllCategories = {}, onRulesChange = {}, onSaveSettings = {},
            onAcceptJoinRequest = {}, onDeclineJoinRequest = {}, onApproveProposal = {},
            onOpenRejectProposalDialog = {}, onCloseRejectProposalDialog = {}, onRejectionReasonChange = {},
            onConfirmRejectProposal = {}, onDeleteConfirmInputChange = {}, onConfirmDelete = {}, onDismissBanner = {}
        )
    }
}

@Preview(name = "9. Управление — Удаление сообщества", showBackground = true, device = "id:pixel_5")
@Composable
fun Preview_Management_Delete() {
    ShelfTheme {
        CommunityManagementContent(
            uiState = CommunityManagementUiState(
                savedTitle = "Моё личное сообщество",
                savedIsPrivate = false,
                savedMembersCount = 48,
                activeSection = ManagementSection.DELETE
            ),
            onBackClick = {}, onConfirmLeave = {}, onDismissUnsavedDialog = {}, onSelectSection = {},
            onPickAvatar = {}, onRemoveAvatar = {}, onPickBanner = {}, onRemoveBanner = {},
            onTitleChange = {}, onDescriptionChange = {}, onAccessTypeClick = {},
            onConfirmAccessTypeChange = {}, onDismissAccessTypeDialog = {},
            onWhoCanPublishSelect = {}, onProposalOptionSelect = {}, onAnonymousOptionSelect = {},
            onToggleCategory = {}, onToggleAllCategories = {}, onRulesChange = {}, onSaveSettings = {},
            onAcceptJoinRequest = {}, onDeclineJoinRequest = {}, onApproveProposal = {},
            onOpenRejectProposalDialog = {}, onCloseRejectProposalDialog = {}, onRejectionReasonChange = {},
            onConfirmRejectProposal = {}, onDeleteConfirmInputChange = {}, onConfirmDelete = {}, onDismissBanner = {}
        )
    }
}

@Preview(name = "10. Управление — Удаление (ошибка названия)", showBackground = true, device = "id:pixel_5")
@Composable
fun Preview_Management_Delete_Error() {
    ShelfTheme {
        CommunityManagementContent(
            uiState = CommunityManagementUiState(
                savedTitle = "Моё личное сообщество",
                savedIsPrivate = false,
                savedMembersCount = 48,
                activeSection = ManagementSection.DELETE,
                deleteConfirmInput = "Другое название",
                deleteConfirmError = "Введите точное название сообщества"
            ),
            onBackClick = {}, onConfirmLeave = {}, onDismissUnsavedDialog = {}, onSelectSection = {},
            onPickAvatar = {}, onRemoveAvatar = {}, onPickBanner = {}, onRemoveBanner = {},
            onTitleChange = {}, onDescriptionChange = {}, onAccessTypeClick = {},
            onConfirmAccessTypeChange = {}, onDismissAccessTypeDialog = {},
            onWhoCanPublishSelect = {}, onProposalOptionSelect = {}, onAnonymousOptionSelect = {},
            onToggleCategory = {}, onToggleAllCategories = {}, onRulesChange = {}, onSaveSettings = {},
            onAcceptJoinRequest = {}, onDeclineJoinRequest = {}, onApproveProposal = {},
            onOpenRejectProposalDialog = {}, onCloseRejectProposalDialog = {}, onRejectionReasonChange = {},
            onConfirmRejectProposal = {}, onDeleteConfirmInputChange = {}, onConfirmDelete = {}, onDismissBanner = {}
        )
    }
}

@Preview(name = "11. Диалог — Смена типа доступа (на приватное)", showBackground = true)
@Composable
fun Preview_Dialog_PrivacyChange_ToPrivate() {
    ShelfTheme {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0x5C211A17))
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            PrivacyChangeConfirmationDialogContent(
                targetAccessType = CommunityAccessType.PRIVATE,
                pendingRequestsCount = 0,
                onConfirm = {},
                onDismiss = {}
            )
        }
    }
}

@Preview(name = "12. Диалог — Смена типа доступа (на открытое с заявками)", showBackground = true)
@Composable
fun Preview_Dialog_PrivacyChange_ToOpen() {
    ShelfTheme {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0x5C211A17))
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            PrivacyChangeConfirmationDialogContent(
                targetAccessType = CommunityAccessType.OPEN,
                pendingRequestsCount = 3,
                onConfirm = {},
                onDismiss = {}
            )
        }
    }
}

@Preview(name = "13. Диалог — Отклонить публикацию", showBackground = true)
@Composable
fun Preview_Dialog_RejectProposal_Default() {
    ShelfTheme {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0x5C211A17))
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            RejectProposalReasonDialogContent(
                reasonInput = "",
                reasonError = null,
                onReasonChange = {},
                onDismiss = {},
                onConfirm = {}
            )
        }
    }
}

@Preview(name = "14. Диалог — Отклонить публикацию (ошибка лимита)", showBackground = true)
@Composable
fun Preview_Dialog_RejectProposal_Error() {
    ShelfTheme {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0x5C211A17))
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            RejectProposalReasonDialogContent(
                reasonInput = "a".repeat(510),
                reasonError = "Причина отклонения не должна превышать 500 символов",
                onReasonChange = {},
                onDismiss = {},
                onConfirm = {}
            )
        }
    }
}
