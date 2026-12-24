package ru.shelf.client.android.ui.screens.communities

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import ru.shelf.client.android.R
import ru.shelf.client.android.data.CURRENT_USER_ID
import ru.shelf.client.android.data.Community
import ru.shelf.client.android.data.User
import ru.shelf.client.android.ui.components.BannerType
import ru.shelf.client.android.ui.components.CommunityAvatarImage
import ru.shelf.client.android.ui.components.FloatingNotificationBannerHost
import ru.shelf.client.android.ui.viewModels.CommunitiesViewModel

enum class CommunitiesErrorType(val message: String) {
    LOAD_COMMUNITIES_FAILED("Не удалось загрузить список сообществ. Попробуйте позже")
}

@Composable
fun CommunitiesScreen(
    userId: String = CURRENT_USER_ID,
    user: User? = null,
    viewModel: CommunitiesViewModel = viewModel(),
    onBackClick: () -> Unit = {},
    onCommunityClick: (Community) -> Unit = {},
    onCreateCommunityClick: () -> Unit = {}
) {
    LaunchedEffect(userId, user) {
        if (user != null) {
            viewModel.setUser(user)
        } else {
            viewModel.loadUserById(userId)
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshCommunities()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val uiState by viewModel.uiState.collectAsState()

    CommunitiesScreen(
        user = uiState.user,
        currentUserId = uiState.currentUserId,
        errorState = uiState.errorState,
        bannerNotification = uiState.bannerNotification,
        isLoadingMore = uiState.isLoadingMore,
        onBackClick = onBackClick,
        onCommunityClick = onCommunityClick,
        onCreateCommunityClick = onCreateCommunityClick,
        onRetryErrorClick = { viewModel.retryError() },
        onDismissBanner = { viewModel.dismissBanner() },
        onLoadMore = viewModel::loadNextPage
    )
}

@Composable
fun CommunitiesScreen(
    user: User,
    currentUserId: String = CURRENT_USER_ID,
    errorState: CommunitiesErrorType? = null,
    bannerNotification: String? = null,
    isLoadingMore: Boolean = false,
    onBackClick: () -> Unit = {},
    onCommunityClick: (Community) -> Unit = {},
    onCreateCommunityClick: () -> Unit = {},
    onRetryErrorClick: () -> Unit = {},
    onDismissBanner: () -> Unit = {},
    onLoadMore: () -> Unit = {}
) {
    val isMe = user.id == currentUserId || user.isCurrentUser
    var activeBanner by remember(bannerNotification) { mutableStateOf(bannerNotification) }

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
            modifier = Modifier.fillMaxSize()
        ) {
            CommunitiesTopBar(
                title = "Сообщества",
                onBackClick = onBackClick
            )

            if (isMe) {
                Button(
                    onClick = onCreateCommunityClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 6.dp)
                        .defaultMinSize(minHeight = 50.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDE6B3B)),
                    elevation = ButtonDefaults.buttonElevation(0.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 13.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.plus),
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Создать сообщество",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(18.dp))
                    }
                }
            }

            if (errorState != null) {
                CommunitiesErrorCard(
                    errorMessage = errorState.message,
                    onRetryClick = onRetryErrorClick
                )
            }

            when {
                !isMe && user.isCommunitiesPrivate -> {
                    EmptyCommunitiesView(
                        title = "Пользователь ${user.name} скрыл сообщества, на которые подписан"
                    )
                }
                user.communitiesPreview.isEmpty() -> {
                    EmptyCommunitiesView(
                        title = if (isMe) "Вы не подписаны ни на одно сообщество" else "Пользователь не подписан ни на одно сообщество"
                    )
                }
                else -> {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp)
                    ) {
                        items(user.communitiesPreview, key = { it.id }) { community ->
                            CommunityRowItem(
                                community = community,
                                onClick = { onCommunityClick(community) }
                            )
                        }

                        if (isLoadingMore) {
                            item {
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
                    }
                }
            }
        }

        FloatingNotificationBannerHost(
            modifier = Modifier.align(Alignment.TopCenter),
            message = activeBanner,
            typeError = BannerType.Failed,
            onDismiss = {
                activeBanner = null
                onDismissBanner()
            }
        )
    }
}

@Composable
fun CommunitiesTopBar(
    title: String,
    onBackClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(Color(0xFFFFE8DA))
                .clickable { onBackClick() },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(id = R.drawable.back_arrow_to_certain_screen),
                contentDescription = "Назад",
                tint = Color.Unspecified
            )
        }
        Text(
            text = title,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF352A26)
        )
    }
}

@Composable
fun CommunitiesErrorCard(
    errorMessage: String,
    onRetryClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF0EB)),
        border = BorderStroke(1.dp, Color(0xFFEBC5B9)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 8.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = errorMessage,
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
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFE8DA)),
                    shape = RoundedCornerShape(12.dp),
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

@Composable
fun CommunityRowItem(
    community: Community,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(64.dp)
            .clickable { onClick() }
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f)
        ) {
            CommunityAvatarImage(
                avatarUrl = community.imageUrl,
                modifier = Modifier.size(44.dp),
                cornerRadius = 10.dp
            )
            Text(
                text = community.name,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = Color(0xFF352A26)
            )
        }

        Icon(
            painter = painterResource(id = R.drawable.right_arrow),
            contentDescription = null,
            tint = Color.Unspecified,
            modifier = Modifier.size(18.dp)
        )
    }
    HorizontalDivider(color = Color(0xFFEEDFD6), thickness = 1.dp)
}

@Composable
fun EmptyCommunitiesView(
    title: String
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 28.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = title,
            fontSize = 16.sp,
            color = Color(0xFF84736B),
            textAlign = TextAlign.Center,
            lineHeight = 24.sp
        )
    }
}
