package ru.shelf.client.android.ui.screens.communities

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.viewmodel.compose.viewModel
import ru.shelf.client.android.R
import ru.shelf.client.android.data.CURRENT_USER_ID
import ru.shelf.client.android.data.Friend
import ru.shelf.client.android.data.PublicationItem
import ru.shelf.client.android.data.PublicationStatus
import ru.shelf.client.android.data.PublicationMode
import ru.shelf.client.android.data.PublicationRules
import ru.shelf.client.android.data.WhoCanPublishOption
import ru.shelf.client.android.data.formatMembersCount
import ru.shelf.client.android.ui.components.BannerType
import ru.shelf.client.android.ui.components.CommunityAvatarImage
import ru.shelf.client.android.ui.components.CommunityBannerImage
import ru.shelf.client.android.ui.components.FloatingNotificationBannerHost
import ru.shelf.client.android.ui.components.PublicationCard
import ru.shelf.client.android.ui.theme.ShelfTheme
import ru.shelf.client.android.data.CommunityDetailData
import ru.shelf.client.android.ui.viewModels.CommunityDetailViewModel

@Composable
fun CommunityDetailScreen(
    communityId: String = "1",
    previousScreenName: String = "Назад",
    currentUserId: String? = CURRENT_USER_ID,
    savedStateHandle: androidx.lifecycle.SavedStateHandle? = null,
    viewModel: CommunityDetailViewModel = viewModel(),
    onBackClick: () -> Unit = {},
    onOpenManagementClick: () -> Unit = {},
    onOpenCreatePublicationClick: () -> Unit = {},
    onOpenSuggestPublicationClick: () -> Unit = {},
    onOpenPublicationClick: (String) -> Unit = {},
    onCommunityClick: (String) -> Unit = {},
    onAuthorClick: (String) -> Unit = {},
    onObjectClick: (String) -> Unit = {},
    onCollectionClick: (String) -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsState()

    LaunchedEffect(communityId, currentUserId, savedStateHandle) {
        viewModel.loadCommunity(communityId, currentUserId)

        if (savedStateHandle != null) {
            val banner = savedStateHandle.get<String>("banner_message")
                ?: savedStateHandle.get<String>("publication_success_message")
            if (!banner.isNullOrBlank()) {
                viewModel.showBanner(banner)
                savedStateHandle.remove<String>("banner_message")
                savedStateHandle.remove<String>("publication_success_message")
            }

            val deleted = savedStateHandle.get<Boolean>("publication_deleted_success")
            if (deleted == true) {
                viewModel.showBanner("Публикация успешно удалена")
                savedStateHandle.remove<Boolean>("publication_deleted_success")
            }
        }
    }

    CommunityDetailContent(
        previousScreenName = previousScreenName,
        currentUserId = currentUserId,
        community = uiState.community,
        activeTab = uiState.activeTab,
        publicationSubTab = uiState.publicationSubTab,
        publicationSort = uiState.publicationSort,
        isSubscribedMenuExpanded = uiState.isSubscribedMenuExpanded,
        isRulesDialogVisible = uiState.isRulesDialogVisible,
        isUnsubscribeDialogVisible = uiState.isUnsubscribeDialogVisible,
        bannerNotification = uiState.bannerNotification,
        bannerType = uiState.bannerType,
        bannerKey = uiState.bannerKey,
        publications = uiState.publications,
        myProposals = uiState.myProposals,
        members = uiState.members,
        isNotFound = uiState.isNotFound,
        isLoadingError = uiState.isLoadingError,
        errorMessage = uiState.errorMessage,
        isLoadingMorePosts = uiState.isLoadingMorePosts,
        onBackClick = onBackClick,
        onSelectTab = { viewModel.selectTab(it) },
        onSelectSubTab = { viewModel.selectPublicationSubTab(it) },
        onSelectSort = { viewModel.selectPublicationSort(it) },
        onToggleSubscribedMenu = { viewModel.toggleSubscribedMenu() },
        onOpenRulesDialog = { viewModel.openRulesDialog() },
        onCloseRulesDialog = { viewModel.closeRulesDialog() },
        onConfirmJoin = { viewModel.confirmJoin() },
        onCancelJoinRequest = { viewModel.cancelJoinRequest() },
        onOpenUnsubscribeDialog = { viewModel.openUnsubscribeDialog() },
        onCloseUnsubscribeDialog = { viewModel.closeUnsubscribeDialog() },
        onConfirmUnsubscribe = { viewModel.confirmUnsubscribe() },
        onDismissBanner = { viewModel.dismissBanner() },
        onOpenManagementClick = onOpenManagementClick,
        onOpenCreatePublicationClick = onOpenCreatePublicationClick,
        onOpenSuggestPublicationClick = onOpenSuggestPublicationClick,
        onOpenPublicationClick = onOpenPublicationClick,
        onCommunityClick = onCommunityClick,
        onAuthorClick = onAuthorClick,
        onObjectClick = onObjectClick,
        onCollectionClick = onCollectionClick,
        onPublicationActionMessage = { msg, isError -> viewModel.showBanner(msg, isError) },
        onRetryClick = { viewModel.retryLoading() },
        onLoadMorePosts = viewModel::loadNextPostsPage
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CommunityDetailContent(
    previousScreenName: String = "Сообщества",
    currentUserId: String? = CURRENT_USER_ID,
    community: CommunityDetailData,
    activeTab: Int,
    publicationSubTab: Int,
    publicationSort: String,
    isSubscribedMenuExpanded: Boolean,
    isRulesDialogVisible: Boolean,
    isUnsubscribeDialogVisible: Boolean,
    bannerNotification: String?,
    bannerType: BannerType,
    bannerKey: Any? = bannerNotification,
    publications: List<PublicationItem>,
    myProposals: List<PublicationItem>,
    members: List<Friend>,
    isNotFound: Boolean = false,
    isLoadingError: Boolean = false,
    errorMessage: String? = null,
    isLoadingMorePosts: Boolean = false,
    onBackClick: () -> Unit,
    onSelectTab: (Int) -> Unit,
    onSelectSubTab: (Int) -> Unit,
    onSelectSort: (String) -> Unit,
    onToggleSubscribedMenu: () -> Unit,
    onOpenRulesDialog: () -> Unit,
    onCloseRulesDialog: () -> Unit,
    onConfirmJoin: () -> Unit,
    onCancelJoinRequest: () -> Unit,
    onOpenUnsubscribeDialog: () -> Unit,
    onCloseUnsubscribeDialog: () -> Unit,
    onConfirmUnsubscribe: () -> Unit,
    onDismissBanner: () -> Unit,
    onOpenManagementClick: () -> Unit,
    onOpenCreatePublicationClick: () -> Unit,
    onOpenSuggestPublicationClick: () -> Unit,
    onOpenPublicationClick: (String) -> Unit = {},
    onCommunityClick: (String) -> Unit = {},
    onAuthorClick: (String) -> Unit = {},
    onObjectClick: (String) -> Unit = {},
    onCollectionClick: (String) -> Unit = {},
    onPublicationActionMessage: (String, Boolean) -> Unit = { _, _ -> },
    onRetryClick: () -> Unit,
    onLoadMorePosts: () -> Unit = {}
) {
    if (isRulesDialogVisible) {
        CommunityRulesDialog(
            isPrivate = community.isPrivate,
            rulesText = community.rulesText,
            onDismiss = onCloseRulesDialog,
            onConfirm = onConfirmJoin
        )
    }

    if (isUnsubscribeDialogVisible) {
        UnsubscribeConfirmationDialog(
            communityTitle = community.title,
            onDismiss = onCloseUnsubscribeDialog,
            onConfirm = onConfirmUnsubscribe
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFFFF9F5))
    ) {
        when {
            isNotFound -> {
                Column(modifier = Modifier.fillMaxSize()) {
                    CommunityBackBar(previousScreenName = previousScreenName, onBackClick = onBackClick)
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(start = 20.dp, end = 20.dp, top = 110.dp),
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
                                painter = painterResource(id = R.drawable.community_not_found_and_standard_avatar),
                                contentDescription = null,
                                tint = Color.Unspecified,
                                modifier = Modifier.size(30.72.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "Сообщество не найдено",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF352A26),
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(20.dp))
                        Button(
                            onClick = onBackClick,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFE8DA)),
                            elevation = ButtonDefaults.buttonElevation(0.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Text(
                                text = "Вернуться назад",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFFA54E32)
                            )
                        }
                    }
                }
            }

            isLoadingError -> {
                Column(modifier = Modifier.fillMaxSize()) {
                    CommunityBackBar(previousScreenName = previousScreenName, onBackClick = onBackClick)
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(start = 20.dp, end = 20.dp, top = 110.dp),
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
                                painter = painterResource(id = R.drawable.community_data_unavailable),
                                contentDescription = null,
                                tint = Color.Unspecified,
                                modifier = Modifier.size(30.72.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "Данные недоступны",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF352A26),
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(20.dp))
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color(0xFFFFF0EB),
                            border = BorderStroke(1.dp, Color(0xFFEBC5B9)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 76.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = errorMessage ?: "Не удалось загрузить данные. Попробуйте позже",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Color(0xFFB44736),
                                    lineHeight = 20.sp
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    Button(
                                        onClick = onRetryClick,
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFE8DA)),
                                        elevation = ButtonDefaults.buttonElevation(0.dp),
                                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                                        modifier = Modifier.height(36.dp)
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
                        }
                    }
                }
            }

            else -> {
                val listState = rememberLazyListState()

                val shouldLoadMore = remember {
                    derivedStateOf {
                        val totalItems = listState.layoutInfo.totalItemsCount
                        val lastVisibleItem = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
                        totalItems > 0 && lastVisibleItem >= totalItems - 3
                    }
                }

                LaunchedEffect(shouldLoadMore.value, activeTab, publicationSubTab) {
                    if (shouldLoadMore.value && activeTab == 0 && publicationSubTab == 0) {
                        onLoadMorePosts()
                    }
                }

                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 28.dp)
                ) {
                    // Back bar
                    item {
                        CommunityBackBar(
                            previousScreenName = previousScreenName,
                            onBackClick = onBackClick
                        )
                    }

                    // Header: Banner, Avatar, Title, Type, Description, Members, Categories, Actions
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp)
                        ) {
                            CommunityBannerImage(
                                bannerUrl = community.bannerUrl,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(121.dp),
                                cornerRadius = 16.dp
                            )

                            Spacer(modifier = Modifier.height(14.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                CommunityAvatarImage(
                                    avatarUrl = community.avatarUrl,
                                    modifier = Modifier.size(60.dp),
                                    cornerRadius = 12.dp
                                )

                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = community.title,
                                        fontSize = 24.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color(0xFF352A26),
                                        lineHeight = 28.8.sp,
                                        letterSpacing = (-0.5).sp
                                    )
                                    Text(
                                        text = if (community.isPrivate) "Приватное сообщество" else "Открытое сообщество",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Normal,
                                        color = Color(0xFF84736B)
                                    )
                                }
                            }

                            if (community.description.isNotBlank()) {
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = community.description,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Normal,
                                    color = Color(0xFF84736B),
                                    lineHeight = 20.sp
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = formatMembersCount(community.membersCount),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Normal,
                                    color = Color(0xFFA54E32)
                                )
                                if (community.isOwner) {
                                    Text(
                                        text = "Вы — владелец",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Normal,
                                        color = Color(0xFF84736B)
                                    )
                                }
                            }

                            if (community.catalogCategories.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(10.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    community.catalogCategories.forEach { cat ->
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(Color(0xFFFFF0E5))
                                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                        ) {
                                            Text(
                                                text = cat,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Normal,
                                                color = Color(0xFF84736B)
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            // Action Buttons
                            when {
                                community.isOwner -> {
                                    Button(
                                        onClick = onOpenManagementClick,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFE8DA)),
                                        shape = RoundedCornerShape(14.dp),
                                        elevation = ButtonDefaults.buttonElevation(0.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                painter = painterResource(id = R.drawable.community_management),
                                                contentDescription = null,
                                                tint = Color(0xFFA54E32),
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                text = "Управление сообществом",
                                                color = Color(0xFFA54E32),
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                }

                                community.isMember -> {
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Button(
                                            onClick = onToggleSubscribedMenu,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(46.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFE8DA)),
                                            shape = RoundedCornerShape(14.dp),
                                            elevation = ButtonDefaults.buttonElevation(0.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Icon(
                                                    painter = painterResource(id = R.drawable.check),
                                                    contentDescription = null,
                                                    tint = Color(0xFFA54E32),
                                                    modifier = Modifier.size(17.dp)
                                                )
                                                Text(
                                                    text = "Вы подписаны",
                                                    color = Color(0xFFA54E32),
                                                    fontSize = 14.sp,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                                Icon(
                                                    painter = painterResource(
                                                        id = if (isSubscribedMenuExpanded) R.drawable.up_arrow else R.drawable.down_arrow
                                                    ),
                                                    contentDescription = null,
                                                    tint = Color(0xFFA54E32),
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }

                                        if (isSubscribedMenuExpanded) {
                                            Surface(
                                                shape = RoundedCornerShape(14.dp),
                                                color = Color.White,
                                                border = BorderStroke(1.dp, Color(0xFFEEDFD6)),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .clickable { onOpenUnsubscribeDialog() }
                                            ) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(14.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                                ) {
                                                    Icon(
                                                        painter = painterResource(id = R.drawable.settings_log_out_in_profile),
                                                        contentDescription = null,
                                                        tint = Color(0xFFA54E32),
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                    Text(
                                                        text = "Отписаться",
                                                        color = Color(0xFFA54E32),
                                                        fontSize = 14.sp,
                                                        fontWeight = FontWeight.Normal
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                community.isJoinPending -> {
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = "Заявка на рассмотрении",
                                            fontSize = 12.sp,
                                            color = Color(0xFF84736B),
                                            fontWeight = FontWeight.Normal
                                        )
                                        Button(
                                            onClick = onCancelJoinRequest,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(48.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFE8DA)),
                                            shape = RoundedCornerShape(14.dp),
                                            elevation = ButtonDefaults.buttonElevation(0.dp)
                                        ) {
                                            Text(
                                                text = "Отменить заявку",
                                                color = Color(0xFFA54E32),
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                }

                                else -> {
                                    Button(
                                        onClick = onOpenRulesDialog,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF7C5AC)),
                                        shape = RoundedCornerShape(14.dp),
                                        elevation = ButtonDefaults.buttonElevation(0.dp)
                                    ) {
                                        Text(
                                            text = if (community.isPrivate) "Подать заявку" else "Подписаться",
                                            color = Color(0xFF352A26),
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Spacer(modifier = Modifier.height(18.dp))
                        val tabs = listOf("Публикации", "Правила", "Участники")
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp),
                                horizontalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                tabs.forEachIndexed { index, title ->
                                    val isSelected = activeTab == index
                                    Column(
                                        modifier = Modifier
                                            .width(IntrinsicSize.Max)
                                            .clickable { onSelectTab(index) },
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = title,
                                            fontSize = 13.sp,
                                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                            color = if (isSelected) Color(0xFFA54E32) else Color(0xFF84736B),
                                            modifier = Modifier.padding(vertical = 12.dp)
                                        )
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(2.dp)
                                                .background(if (isSelected) Color(0xFFA54E32) else Color.Transparent)
                                        )
                                    }
                                }
                            }
                            HorizontalDivider(color = Color(0xFFEEDFD6), thickness = 1.dp)
                        }
                    }

                    when (activeTab) {
                        0 -> {
                            val isPrivateLocked = community.isPrivate && !community.isMember && !community.isOwner
                            if (isPrivateLocked) {
                                item {
                                    CommunityRestrictedStateCard(
                                        text = "Это приватное сообщество. Публикации доступны только участникам сообщества."
                                    )
                                }
                            } else {
                                item {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 20.dp, vertical = 14.dp),
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        if (community.isMember && !community.isOwner && community.allowProposals) {
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(24.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                listOf("Все", "Мои предложения").forEachIndexed { idx, label ->
                                                    val selected = publicationSubTab == idx
                                                    Text(
                                                        text = label,
                                                        fontSize = 13.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = if (selected) Color(0xFFA54E32) else Color(0xFF93847C),
                                                        modifier = Modifier
                                                            .clip(RoundedCornerShape(8.dp))
                                                            .clickable { onSelectSubTab(idx) }
                                                            .padding(horizontal = 10.dp, vertical = 6.dp)
                                                    )
                                                }
                                            }
                                        }

                                        val publicationMode = PublicationRules.modeFor(
                                            community.isOwner, community.isMember,
                                            community.whoCanPublish, community.allowProposals
                                        )

                                        if (publicationMode == PublicationMode.Direct) {
                                            Button(
                                                onClick = onOpenCreatePublicationClick,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(48.dp),
                                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF7C5AC)),
                                                shape = RoundedCornerShape(14.dp),
                                                elevation = ButtonDefaults.buttonElevation(0.dp)
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    Icon(
                                                        painter = painterResource(id = R.drawable.community_create_publication),
                                                        contentDescription = null,
                                                        tint = Color(0xFF352A26),
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                    Text(
                                                        text = "Создать публикацию",
                                                        color = Color(0xFF352A26),
                                                        fontSize = 14.sp,
                                                        fontWeight = FontWeight.SemiBold
                                                    )
                                                }
                                            }
                                        } else if (publicationMode == PublicationMode.Proposal) {
                                            Button(
                                                onClick = onOpenSuggestPublicationClick,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(48.dp),
                                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF7C5AC)),
                                                shape = RoundedCornerShape(14.dp),
                                                elevation = ButtonDefaults.buttonElevation(0.dp)
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    Text(
                                                        text = "Предложить публикацию",
                                                        color = Color(0xFF352A26),
                                                        fontSize = 14.sp,
                                                        fontWeight = FontWeight.SemiBold
                                                    )
                                                }
                                            }
                                        }

                                        if (publicationSubTab == 1) {
                                            Text(
                                                text = "Мои предложения",
                                                fontSize = 22.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = Color(0xFF352A26)
                                            )
                                            Text(
                                                text = "Сначала новые",
                                                fontSize = 12.sp,
                                                color = Color(0xFF84736B)
                                            )
                                        } else {
                                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Row(
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    CommunitySortPill(
                                                        label = "Новые",
                                                        isSelected = publicationSort == "NEW",
                                                        onClick = { onSelectSort("NEW") }
                                                    )
                                                    CommunitySortPill(
                                                        label = "Популярные",
                                                        isSelected = publicationSort == "POPULAR",
                                                        onClick = { onSelectSort("POPULAR") }
                                                    )
                                                }
                                                if (publicationSort == "POPULAR") {
                                                    Text(
                                                        text = "За последние 30 дней",
                                                        fontSize = 12.sp,
                                                        color = Color(0xFF84736B)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                val currentList = if (publicationSubTab == 1) myProposals else publications
                                if (currentList.isEmpty()) {
                                    item {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 8.dp, vertical = 36.dp),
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
                                                    painter = painterResource(id = R.drawable.community_no_publications),
                                                    contentDescription = null,
                                                    tint = Color.Unspecified,
                                                    modifier = Modifier.size(30.72.dp)
                                                )
                                            }
                                            Spacer(modifier = Modifier.height(14.dp))
                                            Text(
                                                text = if (publicationSubTab == 1) "У вас пока нет предложений" else "В сообществе пока нет публикаций",
                                                fontSize = 15.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = Color(0xFF352A26),
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                    }
                                } else {
                                    items(currentList, key = { it.id }) { pub ->
                                        Box(modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)) {
                                            PublicationCard(
                                                publicationId = pub.id,
                                                currentUserId = currentUserId,
                                                fallbackPublication = pub,
                                                showCommunityHeader = publicationSubTab == 0,
                                                onCommunityClick = onCommunityClick,
                                                onAuthorClick = onAuthorClick,
                                                onOpenPublicationClick = onOpenPublicationClick,
                                                onObjectClick = onObjectClick,
                                                onCollectionClick = onCollectionClick,
                                                onActionMessage = onPublicationActionMessage,
                                                showProposalActions = publicationSubTab == 1
                                            )
                                        }
                                    }

                                    if (publicationSubTab == 0 && isLoadingMorePosts) {
                                        item(key = "posts_loading_more") {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(vertical = 12.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                CircularProgressIndicator(
                                                    color = Color(0xFFDE6B3B),
                                                    modifier = Modifier.size(24.dp)
                                                )
                                            }
                                        }
                                    }
                                    if (publicationSubTab == 1 && currentList.any { it.status == PublicationStatus.REJECTED }) {
                                        item(key = "rejected_proposal_expiration") {
                                            Surface(
                                                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
                                                shape = RoundedCornerShape(12.dp),
                                                color = Color(0xFFFFF0E5)
                                            ) {
                                                Text(
                                                    text = "Отклонённое предложение автоматически удаляется через ${PublicationRules.REJECTED_PROPOSAL_LIFETIME_DAYS} дней после отклонения.",
                                                    modifier = Modifier.padding(12.dp),
                                                    fontSize = 12.sp,
                                                    color = Color(0xFF84736B)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        1 -> {
                            item {
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 20.dp, vertical = 14.dp),
                                    shape = RoundedCornerShape(20.dp),
                                    colors = CardDefaults.cardColors(containerColor = Color.White),
                                    border = BorderStroke(1.dp, Color(0xFFEEDFD6)),
                                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(18.dp),
                                        verticalArrangement = Arrangement.spacedBy(16.dp)
                                    ) {
                                        Text(
                                            text = "Правила сообщества",
                                            fontSize = 20.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color(0xFF352A26)
                                        )
                                        Text(
                                            text = community.rulesText.ifBlank { "Правила сообщества ещё не указаны." },
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Normal,
                                            color = Color(0xFF352A26),
                                            lineHeight = 21.75.sp
                                        )
                                    }
                                }
                            }
                        }

                        2 -> {
                            if (community.isPrivate && !community.isMember && !community.isOwner) {
                                item {
                                    CommunityRestrictedStateCard(
                                        text = "Список участников доступен только участникам сообщества."
                                    )
                                }
                            } else {
                                items(members, key = { it.id }) { member ->
                                    val isMemberOwner = (community.isOwner && member.name == "Вы") ||
                                        (members.firstOrNull()?.id == member.id && community.isOwner)
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .defaultMinSize(minHeight = 68.dp)
                                                .padding(horizontal = 20.dp, vertical = 12.dp),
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
                                                    text = member.initial,
                                                    fontSize = 14.sp,
                                                    fontWeight = FontWeight.Normal,
                                                    color = Color(0xFFA54E32)
                                                )
                                            }
                                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                Text(
                                                    text = member.name,
                                                    fontSize = 15.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = Color(0xFF352A26)
                                                )
                                                if (isMemberOwner) {
                                                    Text(
                                                        text = "Владелец",
                                                        fontSize = 12.sp,
                                                        fontWeight = FontWeight.Normal,
                                                        color = Color(0xFF84736B)
                                                    )
                                                }
                                            }
                                        }
                                        HorizontalDivider(
                                            color = Color(0xFFEEDFD6),
                                            thickness = 1.dp,
                                            modifier = Modifier.padding(horizontal = 20.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        FloatingNotificationBannerHost(
            modifier = Modifier.align(Alignment.TopCenter),
            message = bannerNotification,
            typeError = bannerType,
            bannerKey = bannerKey,
            onDismiss = onDismissBanner
        )
    }
}

@Composable
private fun CommunityBackBar(
    previousScreenName: String,
    onBackClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp)
            .defaultMinSize(minHeight = 28.dp)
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
            text = previousScreenName,
            fontSize = 14.sp,
            fontWeight = FontWeight.Normal,
            color = Color(0xFFA54E32)
        )
    }
}

@Composable
private fun CommunitySortPill(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(100.dp))
            .background(if (isSelected) Color(0xFFFFE8DA) else Color(0xFFFFF9F5))
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.Normal,
            color = if (isSelected) Color(0xFFA54E32) else Color(0xFF84736B)
        )
    }
}

@Composable
private fun CommunityRestrictedStateCard(
    text: String
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 36.dp),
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
                painter = painterResource(id = R.drawable.community_private),
                contentDescription = null,
                tint = Color.Unspecified,
                modifier = Modifier.size(30.72.dp)
            )
        }
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = text,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color(0xFF352A26),
            textAlign = TextAlign.Center,
            lineHeight = 21.sp,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
    }
}

@Composable
fun CommunityRulesDialog(
    isPrivate: Boolean,
    rulesText: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        CommunityRulesDialogContent(
            isPrivate = isPrivate,
            rulesText = rulesText,
            onDismiss = onDismiss,
            onConfirm = onConfirm
        )
    }
}

@Composable
fun CommunityRulesDialogContent(
    isPrivate: Boolean,
    rulesText: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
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
                text = "Правила сообщества",
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFF352A26)
            )

            val scroll = rememberScrollState()
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 260.dp)
                    .verticalScroll(scroll)
            ) {
                Text(
                    text = rulesText.ifBlank { "1. Будьте вежливы с участниками сообщества." },
                    fontSize = 14.sp,
                    color = Color(0xFF5A4A42),
                    lineHeight = 20.sp
                )
            }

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
                        text = if (isPrivate) "Подать заявку" else "Вступить",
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
fun UnsubscribeConfirmationDialog(
    communityTitle: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        UnsubscribeConfirmationDialogContent(
            communityTitle = communityTitle,
            onDismiss = onDismiss,
            onConfirm = onConfirm
        )
    }
}

@Composable
fun UnsubscribeConfirmationDialogContent(
    communityTitle: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF8F4)),
        border = BorderStroke(1.dp, Color(0xFFEEDFD6)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Text(
                text = "Отписаться от сообщества?",
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFF352A26)
            )

            Text(
                text = "Вы перестанете видеть публикации сообщества «$communityTitle» в вашей ленте.",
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
                        text = "Отписаться",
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

private val previewSamplePublications = listOf(
    PublicationItem(
        id = "pub_1",
        communityId = "1",
        authorId = "user_anna_smirnova",
        date = "Сегодня в 14:20",
        text = "Всем привет! Завершила чтение нового романа «Пиранези». Потрясающая атмосфера бесконечных залов и загадочного сюжета!",
        likesCount = 24,
        commentsCount = 5,
        status = PublicationStatus.PUBLISHED
    )
)

private val previewSampleMembers = listOf(
    Friend("m1", "Вы", "В", 0xFFE5D5D0),
    Friend("m2", "Анна Смирнова", "А", 0xFFE5D5D0),
    Friend("m3", "Илья Громов", "И", 0xFFD8E5DC),
    Friend("m4", "София Ким", "С", 0xFFE8DAD0)
)

@Preview(name = "1. Открытое сообщество — не участник", showBackground = true, device = "id:pixel_5")
@Composable
fun Preview_CommunityDetail_OpenNonMember() {
    ShelfTheme {
        CommunityDetailContent(
            community = CommunityDetailData(
                title = "Мир книгоманов",
                description = "Клуб любителей художественной литературы и редких изданий.",
                catalogCategories = listOf("Книги", "Манга")
            ),
            activeTab = 0,
            publicationSubTab = 0,
            publicationSort = "NEW",
            isSubscribedMenuExpanded = false,
            isRulesDialogVisible = false,
            isUnsubscribeDialogVisible = false,
            bannerNotification = null,
            bannerType = BannerType.Success,
            publications = previewSamplePublications,
            myProposals = emptyList(),
            members = previewSampleMembers,
            onBackClick = {}, onSelectTab = {}, onSelectSubTab = {}, onSelectSort = {},
            onToggleSubscribedMenu = {}, onOpenRulesDialog = {}, onCloseRulesDialog = {},
            onConfirmJoin = {}, onCancelJoinRequest = {}, onOpenUnsubscribeDialog = {},
            onCloseUnsubscribeDialog = {}, onConfirmUnsubscribe = {},
            onDismissBanner = {}, onOpenManagementClick = {}, onOpenCreatePublicationClick = {},
            onOpenSuggestPublicationClick = {}, onRetryClick = {}
        )
    }
}

@Preview(name = "2. Открытое сообщество — участник", showBackground = true, device = "id:pixel_5")
@Composable
fun Preview_CommunityDetail_OpenMember() {
    ShelfTheme {
        CommunityDetailContent(
            community = CommunityDetailData(
                title = "Клуб любителей манги",
                description = "Обсуждаем свежие главы и коллекционные издания.",
                isMember = true,
                whoCanPublish = WhoCanPublishOption.OWNER_ONLY,
                allowProposals = true,
                catalogCategories = listOf("Манга", "Аниме")
            ),
            activeTab = 0,
            publicationSubTab = 0,
            publicationSort = "POPULAR",
            isSubscribedMenuExpanded = false,
            isRulesDialogVisible = false,
            isUnsubscribeDialogVisible = false,
            bannerNotification = null,
            bannerType = BannerType.Success,
            publications = previewSamplePublications,
            myProposals = emptyList(),
            members = previewSampleMembers,
            onBackClick = {}, onSelectTab = {}, onSelectSubTab = {}, onSelectSort = {},
            onToggleSubscribedMenu = {}, onOpenRulesDialog = {}, onCloseRulesDialog = {},
            onConfirmJoin = {}, onCancelJoinRequest = {}, onOpenUnsubscribeDialog = {},
            onCloseUnsubscribeDialog = {}, onConfirmUnsubscribe = {},
            onDismissBanner = {}, onOpenManagementClick = {}, onOpenCreatePublicationClick = {},
            onOpenSuggestPublicationClick = {}, onRetryClick = {}
        )
    }
}

@Preview(name = "3. Открытое сообщество — участник (меню Отписаться + Мои предложения)", showBackground = true, device = "id:pixel_5")
@Composable
fun Preview_CommunityDetail_MemberExpandedProposals() {
    ShelfTheme {
        CommunityDetailContent(
            community = CommunityDetailData(
                title = "Клуб любителей манги",
                description = "Обсуждаем свежие главы и коллекционные издания.",
                isMember = true,
                whoCanPublish = WhoCanPublishOption.OWNER_ONLY,
                allowProposals = true,
                catalogCategories = listOf("Манга", "Аниме")
            ),
            activeTab = 0,
            publicationSubTab = 1,
            publicationSort = "NEW",
            isSubscribedMenuExpanded = true,
            isRulesDialogVisible = false,
            isUnsubscribeDialogVisible = false,
            bannerNotification = null,
            bannerType = BannerType.Success,
            publications = emptyList(),
            myProposals = listOf(
                PublicationItem(
                    id = "mp_1",
                    communityId = "3",
                    authorId = CURRENT_USER_ID,
                    date = "Сегодня в 10:15",
                    text = "Подборка новинок месяца.",
                    status = PublicationStatus.PENDING
                )
            ),
            members = previewSampleMembers,
            onBackClick = {}, onSelectTab = {}, onSelectSubTab = {}, onSelectSort = {},
            onToggleSubscribedMenu = {}, onOpenRulesDialog = {}, onCloseRulesDialog = {},
            onConfirmJoin = {}, onCancelJoinRequest = {}, onOpenUnsubscribeDialog = {},
            onCloseUnsubscribeDialog = {}, onConfirmUnsubscribe = {},
            onDismissBanner = {}, onOpenManagementClick = {}, onOpenCreatePublicationClick = {},
            onOpenSuggestPublicationClick = {}, onRetryClick = {}
        )
    }
}

@Preview(name = "4. Приватное сообщество — не участник", showBackground = true, device = "id:pixel_5")
@Composable
fun Preview_CommunityDetail_PrivateLocked() {
    ShelfTheme {
        CommunityDetailContent(
            community = CommunityDetailData(
                title = "Фильмы Нолана",
                description = "Закрытое сообщество ценителей кинематографа Кристофера Нолана.",
                isPrivate = true,
                membersCount = 860,
                catalogCategories = listOf("Фильмы")
            ),
            activeTab = 0,
            publicationSubTab = 0,
            publicationSort = "NEW",
            isSubscribedMenuExpanded = false,
            isRulesDialogVisible = false,
            isUnsubscribeDialogVisible = false,
            bannerNotification = null,
            bannerType = BannerType.Success,
            publications = emptyList(),
            myProposals = emptyList(),
            members = emptyList(),
            onBackClick = {}, onSelectTab = {}, onSelectSubTab = {}, onSelectSort = {},
            onToggleSubscribedMenu = {}, onOpenRulesDialog = {}, onCloseRulesDialog = {},
            onConfirmJoin = {}, onCancelJoinRequest = {}, onOpenUnsubscribeDialog = {},
            onCloseUnsubscribeDialog = {}, onConfirmUnsubscribe = {},
            onDismissBanner = {}, onOpenManagementClick = {}, onOpenCreatePublicationClick = {},
            onOpenSuggestPublicationClick = {}, onRetryClick = {}
        )
    }
}

@Preview(name = "5. Приватное сообщество — заявка отправлена", showBackground = true, device = "id:pixel_5")
@Composable
fun Preview_CommunityDetail_PrivatePending() {
    ShelfTheme {
        CommunityDetailContent(
            community = CommunityDetailData(
                title = "Фильмы Нолана",
                description = "Закрытое сообщество ценителей кинематографа.",
                isPrivate = true,
                isJoinPending = true,
                membersCount = 860,
                catalogCategories = listOf("Фильмы")
            ),
            activeTab = 0,
            publicationSubTab = 0,
            publicationSort = "NEW",
            isSubscribedMenuExpanded = false,
            isRulesDialogVisible = false,
            isUnsubscribeDialogVisible = false,
            bannerNotification = null,
            bannerType = BannerType.Success,
            publications = emptyList(),
            myProposals = emptyList(),
            members = emptyList(),
            onBackClick = {}, onSelectTab = {}, onSelectSubTab = {}, onSelectSort = {},
            onToggleSubscribedMenu = {}, onOpenRulesDialog = {}, onCloseRulesDialog = {},
            onConfirmJoin = {}, onCancelJoinRequest = {}, onOpenUnsubscribeDialog = {},
            onCloseUnsubscribeDialog = {}, onConfirmUnsubscribe = {},
            onDismissBanner = {}, onOpenManagementClick = {}, onOpenCreatePublicationClick = {},
            onOpenSuggestPublicationClick = {}, onRetryClick = {}
        )
    }
}

@Preview(name = "6. Приватное сообщество — участник", showBackground = true, device = "id:pixel_5")
@Composable
fun Preview_CommunityDetail_PrivateMember() {
    ShelfTheme {
        CommunityDetailContent(
            community = CommunityDetailData(
                title = "Вселенная Ведьмака",
                description = "Книги Сапковского, игры CDPR и сериал.",
                isPrivate = true,
                isMember = true,
                membersCount = 319,
                catalogCategories = listOf("Книги", "Видеоигры")
            ),
            activeTab = 0,
            publicationSubTab = 0,
            publicationSort = "NEW",
            isSubscribedMenuExpanded = false,
            isRulesDialogVisible = false,
            isUnsubscribeDialogVisible = false,
            bannerNotification = null,
            bannerType = BannerType.Success,
            publications = previewSamplePublications,
            myProposals = emptyList(),
            members = previewSampleMembers,
            onBackClick = {}, onSelectTab = {}, onSelectSubTab = {}, onSelectSort = {},
            onToggleSubscribedMenu = {}, onOpenRulesDialog = {}, onCloseRulesDialog = {},
            onConfirmJoin = {}, onCancelJoinRequest = {}, onOpenUnsubscribeDialog = {},
            onCloseUnsubscribeDialog = {}, onConfirmUnsubscribe = {},
            onDismissBanner = {}, onOpenManagementClick = {}, onOpenCreatePublicationClick = {},
            onOpenSuggestPublicationClick = {}, onRetryClick = {}
        )
    }
}

@Preview(name = "7. Владелец сообщества", showBackground = true, device = "id:pixel_5")
@Composable
fun Preview_CommunityDetail_Owner() {
    ShelfTheme {
        CommunityDetailContent(
            community = CommunityDetailData(
                title = "Моё личное сообщество",
                description = "Уютное пространство для обсуждения книг и фильмов.",
                isOwner = true,
                isMember = true,
                membersCount = 48,
                catalogCategories = listOf("Книги", "Фильмы")
            ),
            activeTab = 0,
            publicationSubTab = 0,
            publicationSort = "NEW",
            isSubscribedMenuExpanded = false,
            isRulesDialogVisible = false,
            isUnsubscribeDialogVisible = false,
            bannerNotification = null,
            bannerType = BannerType.Success,
            publications = previewSamplePublications,
            myProposals = emptyList(),
            members = previewSampleMembers,
            onBackClick = {}, onSelectTab = {}, onSelectSubTab = {}, onSelectSort = {},
            onToggleSubscribedMenu = {}, onOpenRulesDialog = {}, onCloseRulesDialog = {},
            onConfirmJoin = {}, onCancelJoinRequest = {}, onOpenUnsubscribeDialog = {},
            onCloseUnsubscribeDialog = {}, onConfirmUnsubscribe = {},
            onDismissBanner = {}, onOpenManagementClick = {}, onOpenCreatePublicationClick = {},
            onOpenSuggestPublicationClick = {}, onRetryClick = {}
        )
    }
}

@Preview(name = "8. Пустой список публикаций", showBackground = true, device = "id:pixel_5")
@Composable
fun Preview_CommunityDetail_EmptyPublications() {
    ShelfTheme {
        CommunityDetailContent(
            community = CommunityDetailData(
                title = "Моё личное сообщество",
                description = "Новое сообщество без публикаций.",
                isOwner = true,
                isMember = true,
                membersCount = 1
            ),
            activeTab = 0,
            publicationSubTab = 0,
            publicationSort = "NEW",
            isSubscribedMenuExpanded = false,
            isRulesDialogVisible = false,
            isUnsubscribeDialogVisible = false,
            bannerNotification = null,
            bannerType = BannerType.Success,
            publications = emptyList(),
            myProposals = emptyList(),
            members = previewSampleMembers,
            onBackClick = {}, onSelectTab = {}, onSelectSubTab = {}, onSelectSort = {},
            onToggleSubscribedMenu = {}, onOpenRulesDialog = {}, onCloseRulesDialog = {},
            onConfirmJoin = {}, onCancelJoinRequest = {}, onOpenUnsubscribeDialog = {},
            onCloseUnsubscribeDialog = {}, onConfirmUnsubscribe = {},
            onDismissBanner = {}, onOpenManagementClick = {}, onOpenCreatePublicationClick = {},
            onOpenSuggestPublicationClick = {}, onRetryClick = {}
        )
    }
}

@Preview(name = "9. Вкладка «Правила»", showBackground = true, device = "id:pixel_5")
@Composable
fun Preview_CommunityDetail_RulesTab() {
    ShelfTheme {
        CommunityDetailContent(
            community = CommunityDetailData(
                title = "Мир книгоманов",
                description = "Клуб любителей художественной литературы.",
                rulesText = "1. Будьте вежливы с участниками сообщества.\n2. Публикуйте только тематический контент.\n3. Спам и реклама запрещены."
            ),
            activeTab = 1,
            publicationSubTab = 0,
            publicationSort = "NEW",
            isSubscribedMenuExpanded = false,
            isRulesDialogVisible = false,
            isUnsubscribeDialogVisible = false,
            bannerNotification = null,
            bannerType = BannerType.Success,
            publications = emptyList(),
            myProposals = emptyList(),
            members = previewSampleMembers,
            onBackClick = {}, onSelectTab = {}, onSelectSubTab = {}, onSelectSort = {},
            onToggleSubscribedMenu = {}, onOpenRulesDialog = {}, onCloseRulesDialog = {},
            onConfirmJoin = {}, onCancelJoinRequest = {}, onOpenUnsubscribeDialog = {},
            onCloseUnsubscribeDialog = {}, onConfirmUnsubscribe = {},
            onDismissBanner = {}, onOpenManagementClick = {}, onOpenCreatePublicationClick = {},
            onOpenSuggestPublicationClick = {}, onRetryClick = {}
        )
    }
}

@Preview(name = "10.1. Вкладка «Участники»", showBackground = true, device = "id:pixel_5")
@Composable
fun Preview_CommunityDetail_MembersTab_NotOwner() {
    ShelfTheme {
        CommunityDetailContent(
            community = CommunityDetailData(
                title = "Моё личное сообщество",
                description = "Клуб любителей книг.",
                isOwner = false,
                isMember = true,
                membersCount = 4
            ),
            activeTab = 2,
            publicationSubTab = 0,
            publicationSort = "NEW",
            isSubscribedMenuExpanded = false,
            isRulesDialogVisible = false,
            isUnsubscribeDialogVisible = false,
            bannerNotification = null,
            bannerType = BannerType.Success,
            publications = emptyList(),
            myProposals = emptyList(),
            members = previewSampleMembers,
            onBackClick = {}, onSelectTab = {}, onSelectSubTab = {}, onSelectSort = {},
            onToggleSubscribedMenu = {}, onOpenRulesDialog = {}, onCloseRulesDialog = {},
            onConfirmJoin = {}, onCancelJoinRequest = {}, onOpenUnsubscribeDialog = {},
            onCloseUnsubscribeDialog = {}, onConfirmUnsubscribe = {},
            onDismissBanner = {}, onOpenManagementClick = {}, onOpenCreatePublicationClick = {},
            onOpenSuggestPublicationClick = {}, onRetryClick = {}
        )
    }
}

@Preview(name = "10.2 Вкладка «Участники»", showBackground = true, device = "id:pixel_5")
@Composable
fun Preview_CommunityDetail_MembersTab() {
    ShelfTheme {
        CommunityDetailContent(
            community = CommunityDetailData(
                title = "Моё личное сообщество",
                description = "Клуб любителей книг.",
                isOwner = true,
                isMember = true,
                membersCount = 4
            ),
            activeTab = 2,
            publicationSubTab = 0,
            publicationSort = "NEW",
            isSubscribedMenuExpanded = false,
            isRulesDialogVisible = false,
            isUnsubscribeDialogVisible = false,
            bannerNotification = null,
            bannerType = BannerType.Success,
            publications = emptyList(),
            myProposals = emptyList(),
            members = previewSampleMembers,
            onBackClick = {}, onSelectTab = {}, onSelectSubTab = {}, onSelectSort = {},
            onToggleSubscribedMenu = {}, onOpenRulesDialog = {}, onCloseRulesDialog = {},
            onConfirmJoin = {}, onCancelJoinRequest = {}, onOpenUnsubscribeDialog = {},
            onCloseUnsubscribeDialog = {}, onConfirmUnsubscribe = {},
            onDismissBanner = {}, onOpenManagementClick = {}, onOpenCreatePublicationClick = {},
            onOpenSuggestPublicationClick = {}, onRetryClick = {}
        )
    }
}

@Preview(name = "11. Вкладка «Участники» (приватное, скрыто)", showBackground = true, device = "id:pixel_5")
@Composable
fun Preview_CommunityDetail_MembersLocked() {
    ShelfTheme {
        CommunityDetailContent(
            community = CommunityDetailData(
                title = "Фильмы Нолана",
                description = "Закрытый клуб.",
                isPrivate = true,
                isMember = true,
                membersCount = 860
            ),
            activeTab = 2,
            publicationSubTab = 0,
            publicationSort = "NEW",
            isSubscribedMenuExpanded = false,
            isRulesDialogVisible = false,
            isUnsubscribeDialogVisible = false,
            bannerNotification = null,
            bannerType = BannerType.Success,
            publications = emptyList(),
            myProposals = emptyList(),
            members = previewSampleMembers,
            onBackClick = {}, onSelectTab = {}, onSelectSubTab = {}, onSelectSort = {},
            onToggleSubscribedMenu = {}, onOpenRulesDialog = {}, onCloseRulesDialog = {},
            onConfirmJoin = {}, onCancelJoinRequest = {}, onOpenUnsubscribeDialog = {},
            onCloseUnsubscribeDialog = {}, onConfirmUnsubscribe = {},
            onDismissBanner = {}, onOpenManagementClick = {}, onOpenCreatePublicationClick = {},
            onOpenSuggestPublicationClick = {}, onRetryClick = {}
        )
    }
}

@Preview(name = "12. Сообщество не найдено", showBackground = true, device = "id:pixel_5")
@Composable
fun Preview_CommunityDetail_NotFound() {
    ShelfTheme {
        CommunityDetailContent(
            community = CommunityDetailData(),
            activeTab = 0,
            publicationSubTab = 0,
            publicationSort = "NEW",
            isSubscribedMenuExpanded = false,
            isRulesDialogVisible = false,
            isUnsubscribeDialogVisible = false,
            bannerNotification = null,
            bannerType = BannerType.Failed,
            publications = emptyList(),
            myProposals = emptyList(),
            members = emptyList(),
            isNotFound = true,
            onBackClick = {}, onSelectTab = {}, onSelectSubTab = {}, onSelectSort = {},
            onToggleSubscribedMenu = {}, onOpenRulesDialog = {}, onCloseRulesDialog = {},
            onConfirmJoin = {}, onCancelJoinRequest = {}, onOpenUnsubscribeDialog = {},
            onCloseUnsubscribeDialog = {}, onConfirmUnsubscribe = {},
            onDismissBanner = {}, onOpenManagementClick = {}, onOpenCreatePublicationClick = {},
            onOpenSuggestPublicationClick = {}, onRetryClick = {}
        )
    }
}

@Preview(name = "13. Ошибка загрузки данных сообщества", showBackground = true, device = "id:pixel_5")
@Composable
fun Preview_CommunityDetail_LoadError() {
    ShelfTheme {
        CommunityDetailContent(
            community = CommunityDetailData(),
            activeTab = 0,
            publicationSubTab = 0,
            publicationSort = "NEW",
            isSubscribedMenuExpanded = false,
            isRulesDialogVisible = false,
            isUnsubscribeDialogVisible = false,
            bannerNotification = null,
            bannerType = BannerType.Failed,
            publications = emptyList(),
            myProposals = emptyList(),
            members = emptyList(),
            isLoadingError = true,
            errorMessage = "Не удалось загрузить данные. Попробуйте позже",
            onBackClick = {}, onSelectTab = {}, onSelectSubTab = {}, onSelectSort = {},
            onToggleSubscribedMenu = {}, onOpenRulesDialog = {}, onCloseRulesDialog = {},
            onConfirmJoin = {}, onCancelJoinRequest = {}, onOpenUnsubscribeDialog = {},
            onCloseUnsubscribeDialog = {}, onConfirmUnsubscribe = {},
            onDismissBanner = {}, onOpenManagementClick = {}, onOpenCreatePublicationClick = {},
            onOpenSuggestPublicationClick = {}, onRetryClick = {}
        )
    }
}

@Preview(name = "14. Диалог — Правила (Открытое / Вступить)", showBackground = true)
@Composable
fun Preview_Dialog_CommunityRules_Open() {
    ShelfTheme {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0x5C211A17))
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            CommunityRulesDialogContent(
                isPrivate = false,
                rulesText = "1. Будьте вежливы с участниками сообщества.\n2. Публикуйте только тематический контент.\n3. Спам и реклама запрещены.",
                onDismiss = {},
                onConfirm = {}
            )
        }
    }
}

@Preview(name = "15. Диалог — Правила (Приватное / Подать заявку)", showBackground = true)
@Composable
fun Preview_Dialog_CommunityRules_Private() {
    ShelfTheme {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0x5C211A17))
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            CommunityRulesDialogContent(
                isPrivate = true,
                rulesText = "1. Уважайте мнение собеседников.\n2. Без спойлеров.",
                onDismiss = {},
                onConfirm = {}
            )
        }
    }
}

@Preview(name = "16. Диалог — Отписаться от сообщества", showBackground = true)
@Composable
fun Preview_Dialog_Unsubscribe() {
    ShelfTheme {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0x5C211A17))
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            UnsubscribeConfirmationDialogContent(
                communityTitle = "Клуб любителей манги",
                onDismiss = {},
                onConfirm = {}
            )
        }
    }
}
