
package ru.shelf.client.android.ui.screens.users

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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import ru.shelf.client.android.R
import ru.shelf.client.android.data.UserListItem
import ru.shelf.client.android.data.mockBlockedUsers
import ru.shelf.client.android.ui.theme.ShelfTheme
import ru.shelf.client.android.ui.viewModels.BlockedUsersViewModel

@Composable
fun BlockedUsersScreen(
    onBackClick: () -> Unit = {},
    onUserClick: (UserListItem) -> Unit = {},
    viewModel: BlockedUsersViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    BlockedUsersContent(
        users = uiState.users,
        isLoadFailed = uiState.isLoadFailed,
        unblockFailedUser = uiState.unblockFailedUser,
        onBackClick = onBackClick,
        onUserClick = onUserClick,
        onUnblockClick = viewModel::unblock,
        onRetryUnblockClick = viewModel::retryUnblock,
        onRetryLoadClick = viewModel::retryLoad,
        onLoadMore = viewModel::loadMoreBlockedUsers
    )
}

@Composable
fun BlockedUsersContent(
    users: List<UserListItem>,
    isLoadFailed: Boolean = false,
    unblockFailedUser: UserListItem? = null,
    onBackClick: () -> Unit = {},
    onUserClick: (UserListItem) -> Unit = {},
    onUnblockClick: (UserListItem) -> Unit = {},
    onRetryUnblockClick: () -> Unit = {},
    onRetryLoadClick: () -> Unit = {},
    onLoadMore: () -> Unit = {}
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFFFF9F5))
    ) {
        FriendsTopBar(
            title = "Заблокированные пользователи",
            onBackClick = onBackClick
        )

        when {
            isLoadFailed -> BlockedUsersLoadError(
                onRetryClick = onRetryLoadClick
            )

            users.isEmpty() -> BlockedUsersEmpty()

            else -> BlockedUsersList(
                users = users,
                unblockFailedUser = unblockFailedUser,
                onUserClick = onUserClick,
                onUnblockClick = onUnblockClick,
                onRetryUnblockClick = onRetryUnblockClick,
                onLoadMore = onLoadMore
            )
        }
    }
}

@Composable
private fun BlockedUsersList(
    users: List<UserListItem>,
    unblockFailedUser: UserListItem?,
    onUserClick: (UserListItem) -> Unit,
    onUnblockClick: (UserListItem) -> Unit,
    onRetryUnblockClick: () -> Unit,
    onLoadMore: () -> Unit = {}
) {
    val listState = rememberLazyListState()
    val shouldLoadMore = remember {
        derivedStateOf {
            val totalItems = listState.layoutInfo.totalItemsCount
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            totalItems > 0 && lastVisible >= totalItems - 3
        }
    }

    LaunchedEffect(shouldLoadMore.value) {
        if (shouldLoadMore.value) onLoadMore()
    }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            horizontal = 20.dp,
            vertical = 8.dp
        )
    ) {
        item {
            BlockedUsersHeader(count = users.size)
        }

        items(users) { user ->
            BlockedUserRow(
                user = user,
                onUserClick = { onUserClick(user) },
                onUnblockClick = { onUnblockClick(user) }
            )
        }

        if (unblockFailedUser != null) {
            item {
                Spacer(modifier = Modifier.height(16.dp))
                UnblockErrorCard(
                    userName = unblockFailedUser.name,
                    onRetryClick = onRetryUnblockClick
                )
            }
        }

        item {
            Spacer(modifier = Modifier.height(16.dp))
            BlockingInfoCard()
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun BlockedUsersHeader(count: Int? = null) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.padding(bottom = 12.dp)
    ) {
        Text(
            text = "В списке блокировки",
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color(0xFF352A26)
        )

        if (count != null) {
            Text(
                text = count.toString(),
                fontSize = 13.sp,
                color = Color(0xFF84736B)
            )
        }
    }
}

@Composable
private fun BlockedUserRow(
    user: UserListItem,
    onUserClick: () -> Unit,
    onUnblockClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .clickable { onUserClick() },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(Color(user.color)),
                contentAlignment = Alignment.Center
            ) {
                if (user.avatarUrl != null) {
                    AsyncImage(
                        model = user.avatarUrl,
                        contentDescription = "Аватар пользователя",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Text(
                        text = user.initial,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFF352A26)
                    )
                }
            }

            Text(
                text = user.name,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = Color(0xFF352A26),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )
        }

        Spacer(modifier = Modifier.width(8.dp))

        OutlinedButton(
            onClick = onUnblockClick,
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = Color(0xFFFFF9F5)
            ),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, Color(0xFFEEDFD6)),
            contentPadding = PaddingValues(horizontal = 14.dp),
            modifier = Modifier.height(36.dp)
        ) {
            Text(
                text = "Разблокировать",
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = Color(0xFFA54E32),
                maxLines = 1
            )
        }
    }

    HorizontalDivider(
        color = Color(0xFFEEDFD6),
        thickness = 1.dp
    )
}

@Composable
private fun UnblockErrorCard(
    userName: String,
    onRetryClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFFFFE8DA))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                painter = painterResource(id = R.drawable.system_action_failed),
                contentDescription = null,
                tint = Color.Unspecified,
                modifier = Modifier
                    .padding(top = 1.dp)
                    .size(18.dp)
            )

            Text(
                text = "Не удалось разблокировать пользователя. Попробуйте позже",
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = Color(0xFFB44736),
                lineHeight = 20.sp
            )
        }

        Text(
            text = "$userName остаётся в списке блокировки.",
            fontSize = 12.sp,
            color = Color(0xFF84736B),
            modifier = Modifier.padding(start = 26.dp)
        )

        Text(
            text = "Повторить",
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color(0xFFA54E32),
            modifier = Modifier
                .padding(start = 26.dp)
                .clickable { onRetryClick() }
                .padding(vertical = 2.dp)
        )
    }
}

@Composable
private fun BlockingInfoCard() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFFFFE8DA))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                painter = painterResource(
                    id = R.drawable.settings_info_message_blocking
                ),
                contentDescription = null,
                tint = Color.Unspecified,
                modifier = Modifier.size(16.dp)
            )

            Text(
                text = "Что меняет блокировка",
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFF352A26)
            )
        }

        Text(
            text = "Новые заявки в друзья недоступны в обе стороны.\n" +
                    "Дружба сохраняется, но контент с уровнем видимости «Только друзья» временно недоступен.\n" +
                    "Публичный профиль и публичные материалы остаются доступными.",
            fontSize = 12.sp,
            color = Color(0xFF84736B),
            lineHeight = 18.sp
        )
    }
}

@Composable
private fun BlockedUsersEmpty() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 28.dp, vertical = 64.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            painter = painterResource(
                id = R.drawable.settings_no_blocked_users
            ),
            contentDescription = null,
            tint = Color.Unspecified,
            modifier = Modifier.size(64.dp)
        )

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "У вас нет заблокированных пользователей",
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF352A26),
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "Заблокировать пользователя можно в его профиле. Список появится здесь.",
            fontSize = 13.sp,
            color = Color(0xFF84736B),
            textAlign = TextAlign.Center,
            lineHeight = 20.sp
        )
    }
}

@Composable
private fun BlockedUsersLoadError(onRetryClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 8.dp)
    ) {
        BlockedUsersHeader()

        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(
                containerColor = Color(0xFFFFF9F5)
            ),
            border = BorderStroke(1.dp, Color(0xFFEEDFD6)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    painter = painterResource(
                        id = R.drawable.failed_load_blocked_users
                    ),
                    contentDescription = null,
                    tint = Color.Unspecified,
                    modifier = Modifier.size(56.dp)
                )

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "Не удалось загрузить список заблокированных пользователей",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color(0xFF352A26),
                    textAlign = TextAlign.Center,
                    lineHeight = 24.sp
                )

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "Попробуйте загрузить список ещё раз.",
                    fontSize = 13.sp,
                    color = Color(0xFF84736B),
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(20.dp))

                Button(
                    onClick = onRetryClick,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFF7C5AC)
                    ),
                    shape = RoundedCornerShape(12.dp),
                    elevation = ButtonDefaults.buttonElevation(0.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.repeat),
                        contentDescription = null,
                        tint = Color(0xFF352A26),
                        modifier = Modifier.size(18.dp)
                    )

                    Spacer(modifier = Modifier.width(8.dp))

                    Text(
                        text = "Повторить",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF352A26)
                    )
                }
            }
        }
    }
}

@Preview(
    name = "1. Список заблокированных",
    showBackground = true,
    device = "id:pixel_5"
)
@Composable
fun Preview_BlockedUsers_List() {
    ShelfTheme {
        BlockedUsersContent(users = mockBlockedUsers)
    }
}

@Preview(
    name = "2. Список пуст",
    showBackground = true,
    device = "id:pixel_5"
)
@Composable
fun Preview_BlockedUsers_Empty() {
    ShelfTheme {
        BlockedUsersContent(users = emptyList())
    }
}

@Preview(
    name = "3. Ошибка разблокировки",
    showBackground = true,
    device = "id:pixel_5"
)
@Composable
fun Preview_BlockedUsers_UnblockError() {
    ShelfTheme {
        BlockedUsersContent(
            users = mockBlockedUsers,
            unblockFailedUser = mockBlockedUsers.first()
        )
    }
}

@Preview(
    name = "4. Ошибка загрузки",
    showBackground = true,
    device = "id:pixel_5"
)
@Composable
fun Preview_BlockedUsers_LoadError() {
    ShelfTheme {
        BlockedUsersContent(
            users = emptyList(),
            isLoadFailed = true
        )
    }
}
