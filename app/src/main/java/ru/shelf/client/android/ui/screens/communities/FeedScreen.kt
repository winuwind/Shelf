package ru.shelf.client.android.ui.screens.communities

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import ru.shelf.client.android.R
import ru.shelf.client.android.ui.components.PublicationCard
import ru.shelf.client.android.ui.viewModels.FeedMode
import ru.shelf.client.android.ui.viewModels.FeedViewModel

private val FeedBackground = Color(0xFFFFF9F5)
private val FeedText = Color(0xFF352A26)
private val FeedSecondary = Color(0xFF9C8173)
private val FeedAccent = Color(0xFFA6541F)
private val FeedBeige = Color(0xFFFFE8DA)

@Composable
fun FeedScreen(
    currentUserId: String?,
    onCatalogClick: () -> Unit,
    onSignInClick: () -> Unit,
    onSignUpClick: () -> Unit,
    onCommunityClick: (String) -> Unit,
    onAuthorClick: (String) -> Unit,
    onPublicationClick: (String) -> Unit,
    onObjectClick: (String) -> Unit,
    onCollectionClick: (String) -> Unit
) {
    val viewModel: FeedViewModel = viewModel()
    val uiState by viewModel.uiState.collectAsState()

    LaunchedEffect(currentUserId) {
        viewModel.loadFeed(currentUserId)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(FeedBackground)
    ) {
        FeedHeader(onCatalogClick = onCatalogClick)

        if (currentUserId == null) {
            GuestAuthorizationMessage(
                onSignInClick = onSignInClick,
                onSignUpClick = onSignUpClick
            )

            Text(
                text = "Публикации открытых сообществ",
                color = FeedSecondary,
                fontSize = 12.sp,
                modifier = Modifier.padding(
                    start = 16.dp,
                    top = 14.dp,
                    bottom = 2.dp
                )
            )
        } else {
            FeedModeSelector(
                selectedMode = uiState.selectedMode,
                onModeSelected = viewModel::selectMode
            )
        }

        when {
            uiState.isLoading -> {
                FeedLoading(
                    mode = uiState.selectedMode
                )
            }

            uiState.errorMessage != null -> {
                FeedError(
                    message = uiState.errorMessage.orEmpty(),
                    onRetryClick = viewModel::retry
                )
            }

            uiState.items.isEmpty() -> {
                FeedEmpty(
                    mode = uiState.selectedMode,
                    isGuest = currentUserId == null
                )
            }

            else -> {
                val listState = rememberLazyListState()
                val shouldLoadMore = remember {
                    derivedStateOf {
                        val totalItems = listState.layoutInfo.totalItemsCount
                        val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
                        totalItems > 0 && lastVisible >= totalItems - 3
                    }
                }

                LaunchedEffect(shouldLoadMore.value) {
                    if (shouldLoadMore.value) {
                        viewModel.loadMoreFeed()
                    }
                }

                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 12.dp,
                        bottom = 20.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items(
                        items = uiState.items,
                        key = { it.publication.id }
                    ) { feedItem ->
                        PublicationCard(
                            publicationId = feedItem.publication.id,
                            fallbackPublication = feedItem.publication,
                            currentUserId = currentUserId,
                            showCommunityHeader = true,
                            onCommunityClick = onCommunityClick,
                            onAuthorClick = onAuthorClick,
                            onOpenPublicationClick = onPublicationClick,
                            onObjectClick = onObjectClick,
                            onCollectionClick = onCollectionClick,
                            onSignIn = onSignInClick
                        )
                    }

                    if (uiState.isLoadingMore) {
                        item {
                            Box(
                                modifier = Modifier.fillMaxWidth().padding(16.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(
                                    color = FeedAccent,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FeedHeader(
    onCatalogClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.White)
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                painter = painterResource(R.drawable.feed_shelf),
                contentDescription = null,
                tint = Color.Unspecified,
                modifier = Modifier.size(30.dp)
            )

            Text(
                text = "Лента",
                fontSize = 24.sp,
                fontWeight = FontWeight.Medium,
                color = FeedText
            )
        }

        Icon(
            painter = painterResource(R.drawable.feed_catalog_menu),
            contentDescription = "Перейти в каталог",
            tint = Color.Unspecified,
            modifier = Modifier
                .clickable(onClick = onCatalogClick)
                .padding(4.dp)
        )
    }
}

@Composable
private fun GuestAuthorizationMessage(
    onSignInClick: () -> Unit,
    onSignUpClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.White)
            .padding(horizontal = 20.dp, vertical = 12.dp)
    ) {
        Text(
            text = "Войдите, чтобы видеть публикации своих сообществ",
            color = FeedText,
            fontSize = 16.sp,
            lineHeight = 22.sp
        )

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(22.dp)
        ) {
            Text(
                text = "Войти",
                color = FeedAccent,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.clickable(onClick = onSignInClick)
            )

            Text(
                text = "Зарегистрироваться",
                color = FeedAccent,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.clickable(onClick = onSignUpClick)
            )
        }
    }
}

@Composable
private fun FeedModeSelector(
    selectedMode: FeedMode,
    onModeSelected: (FeedMode) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.White)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        FeedMode.entries.forEach { mode ->
            val selected = selectedMode == mode

            Text(
                text = mode.title,
                color = if (selected) FeedAccent else FeedSecondary,
                fontSize = 12.sp,
                fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
                modifier = Modifier
                    .clip(RoundedCornerShape(24.dp))
                    .background(if (selected) FeedBeige else Color.Transparent)
                    .clickable { onModeSelected(mode) }
                    .padding(horizontal = 13.dp, vertical = 10.dp)
            )
        }
    }
}

@Composable
private fun FeedLoading(
    mode: FeedMode
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        CircularProgressIndicator(
            color = FeedAccent,
            strokeWidth = 2.dp
        )

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = when (mode) {
                FeedMode.NEW -> "Загружаем публикации..."
                FeedMode.POPULAR -> "Подбираем популярные публикации..."
                FeedMode.RECOMMENDED -> "Подбираем публикации для вас..."
            },
            color = FeedSecondary,
            fontSize = 12.sp
        )
    }
}

@Composable
private fun FeedEmpty(
    mode: FeedMode,
    isGuest: Boolean
) {
    val message = when {
        isGuest -> "Пока нет публикаций открытых сообществ"
        mode == FeedMode.NEW -> "В ваших сообществах пока нет публикаций"
        mode == FeedMode.POPULAR -> "Пока нет популярных публикаций"
        else -> "Пока нет подходящих рекомендаций"
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = message,
            color = FeedSecondary,
            fontSize = 14.sp
        )
    }
}

@Composable
private fun FeedError(
    message: String,
    onRetryClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = message.ifBlank { "Не удалось загрузить ленту" },
            color = FeedText,
            fontSize = 14.sp
        )

        TextButton(onClick = onRetryClick) {
            Text(
                text = "Повторить",
                color = FeedAccent
            )
        }
    }
}