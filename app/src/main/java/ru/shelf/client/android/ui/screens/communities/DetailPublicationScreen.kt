package ru.shelf.client.android.ui.screens.communities

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.launch
import ru.shelf.client.android.R
import ru.shelf.client.android.data.PublicationStatus
import ru.shelf.client.android.ui.components.AnonymousPublicationCommentConfirmationDialog
import ru.shelf.client.android.ui.components.BannerType
import ru.shelf.client.android.ui.components.FloatingNotificationBannerHost
import ru.shelf.client.android.ui.components.PublicationCard
import ru.shelf.client.android.ui.theme.ShelfTheme
import ru.shelf.client.android.ui.viewModels.DetailPublicationState
import ru.shelf.client.android.ui.viewModels.DetailPublicationViewModel
import ru.shelf.client.android.ui.viewModels.PublicationCommentsViewModel

private enum class CommentSendTarget {
    Comment,
    Reply
}

@Composable
fun DetailPublicationScreen(
    publicationId: String = "",
    onBackClick: () -> Unit = {},
    onCommunityClick: (String) -> Unit = {},
    onAuthorClick: (String) -> Unit = {},
    onObjectClick: (String) -> Unit = {},
    onCollectionClick: (String) -> Unit = {},
    onDeleted: () -> Unit = {},
    currentUserId: String? = null,
    onSignIn: () -> Unit = {}
) {
    val isPreview = LocalInspectionMode.current
    val detailViewModel = if (isPreview) null else viewModel<DetailPublicationViewModel>(
        key = "publication_detail_$publicationId"
    )
    val state = if (detailViewModel != null) {
        val result by detailViewModel.state.collectAsState()
        LaunchedEffect(publicationId, currentUserId) {
            detailViewModel.load(publicationId, currentUserId)
        }
        result
    } else {
        remember(publicationId, currentUserId) {
            DetailPublicationState.Available(
                ru.shelf.client.android.data.PublicationItem(
                    id = publicationId.ifBlank { "pub_1" },
                    communityId = "1",
                    authorId = "user_1",
                    date = "2025-01-01T12:00:00Z",
                    text = "Текст публикации"
                )
            )
        }
    }

    val onDeletedCallback by rememberUpdatedState(onDeleted)
    LaunchedEffect(state) {
        if (state == DetailPublicationState.Deleted) onDeletedCallback()
    }

    val commentsViewModel = if (isPreview) {
        remember { PublicationCommentsViewModel() }
    } else {
        viewModel<PublicationCommentsViewModel>(key = "comments_$publicationId")
    }
    LaunchedEffect(publicationId) {
        if (!isPreview) {
            commentsViewModel.loadComments(publicationId)
        }
    }
    val commentState by commentsViewModel.uiState.collectAsState()
    var showComments by rememberSaveable(publicationId) { mutableStateOf(currentUserId == null) }
    var scrollToComments by remember(publicationId) { mutableStateOf(false) }
    var pendingCommentSend by rememberSaveable(publicationId, currentUserId) {
        mutableStateOf<CommentSendTarget?>(null)
    }
    val commentsRequester = remember { BringIntoViewRequester() }
    val coroutineScope = rememberCoroutineScope()

    Box(Modifier.fillMaxSize().background(Color(0xFFFFF9F5))) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
        Row(
            modifier = Modifier.fillMaxWidth().clickable(onClick = onBackClick),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                painter = painterResource(id = R.drawable.back_arrow_to_certain_screen),
                contentDescription = "Назад",
                tint = Color.Unspecified,
                modifier = Modifier.size(16.dp)
            )
            Text("К сообществу", color = Color(0xFFA54E32), fontSize = 14.sp)
        }

        if (state is DetailPublicationState.Available) {
            val publication = state.publication
            val canShowComments = publication.status == PublicationStatus.PUBLISHED
            val commentsToDisplay = if (commentState.comments.isNotEmpty()) commentState.comments else publication.comments

            PublicationCard(
                publicationId = publicationId,
                currentUserId = currentUserId,
                fallbackPublication = publication,
                onCommunityClick = onCommunityClick,
                onAuthorClick = onAuthorClick,
                onObjectClick = onObjectClick,
                onCollectionClick = onCollectionClick,
                isDetail = true,
                onSignIn = onSignIn,
                expandDetailGallery = showComments,
                onCommentClick = {
                    if (canShowComments) {
                        if (showComments) {
                            coroutineScope.launch { commentsRequester.bringIntoView() }
                        } else {
                            scrollToComments = true
                            showComments = true
                        }
                    }
                }
            )
            if (showComments && canShowComments) {
                val needsConfirmation = publication.isAnonymous && currentUserId == publication.authorId

                fun sendComment(target: CommentSendTarget) {
                    val userId = currentUserId ?: return
                    when (target) {
                        CommentSendTarget.Comment -> commentsViewModel.submit(publicationId, userId)
                        CommentSendTarget.Reply -> commentsViewModel.submitReply(publicationId, userId)
                    }
                }

                fun requestSend(target: CommentSendTarget) {
                    if (needsConfirmation) pendingCommentSend = target else sendComment(target)
                }

                pendingCommentSend?.takeIf { needsConfirmation }?.let { target ->
                    AnonymousPublicationCommentConfirmationDialog(
                        onDismiss = { pendingCommentSend = null },
                        onConfirm = {
                            pendingCommentSend = null
                            sendComment(target)
                        }
                    )
                }

                LaunchedEffect(scrollToComments) {
                    if (scrollToComments) {
                        withFrameNanos { }
                        commentsRequester.bringIntoView()
                        scrollToComments = false
                    }
                }
                PublicationComments(
                    comments = commentsToDisplay,
                    publicationAuthorId = publication.authorId.takeUnless { publication.isAnonymous },
                    currentUserId = currentUserId,
                    state = commentState,
                    onSignIn = onSignIn,
                    onDraftChange = commentsViewModel::changeDraft,
                    onSubmit = { requestSend(CommentSendTarget.Comment) },
                    onReply = commentsViewModel::replyTo,
                    onReplyDraftChange = commentsViewModel::changeReplyDraft,
                    onSubmitReply = { requestSend(CommentSendTarget.Reply) },
                    onEdit = commentsViewModel::editComment,
                    onEditDraftChange = commentsViewModel::changeEditDraft,
                    onSaveEdit = {
                        currentUserId?.let { commentsViewModel.saveEdit(publicationId, it) }
                    },
                    onSortChange = commentsViewModel::selectSort,
                    onLoadMore = commentsViewModel::loadMore,
                    onLoadMoreReplies = commentsViewModel::loadMoreReplies,
                    onReact = { commentId, reaction ->
                        if (currentUserId == null) onSignIn()
                        else commentsViewModel.react(publicationId, commentId, currentUserId, reaction)
                    },
                    onDelete = { commentId ->
                        currentUserId?.let { commentsViewModel.delete(publicationId, commentId, it) }
                    },
                    modifier = Modifier.bringIntoViewRequester(commentsRequester)
                )
            }
        } else {
            PublicationUnavailableContent(
                state = state,
                onCommunityClick = onCommunityClick,
                onRetry = { detailViewModel?.load(publicationId, currentUserId) }
            )
        }
        }
        FloatingNotificationBannerHost(
            modifier = Modifier.align(Alignment.TopCenter),
            message = commentState.bannerMessage,
            typeError = BannerType.Success,
            bannerKey = commentState.bannerKey,
            onDismiss = commentsViewModel::clearBanner
        )
    }
}

@Composable
private fun PublicationUnavailableContent(
    state: DetailPublicationState,
    onCommunityClick: (String) -> Unit,
    onRetry: () -> Unit
) {
    when (state) {
        DetailPublicationState.NotFound,
        DetailPublicationState.Deleted -> Text(
            text = "Публикация не найдена",
            modifier = Modifier.fillMaxWidth().padding(top = 48.dp),
            color = Color(0xFF352A26),
            fontSize = 24.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center
        )

        is DetailPublicationState.Restricted -> PublicationStatusNotice(
            message = "Публикация доступна только участникам сообщества",
            actionLabel = "Перейти в сообщество",
            buttonColor = Color(0xFFF7C5AC),
            onAction = { onCommunityClick(state.communityId) }
        )

        DetailPublicationState.LoadError -> PublicationStatusNotice(
            message = "Не удалось загрузить публикацию. Попробуйте позже",
            actionLabel = "Попробовать снова",
            buttonColor = Color(0xFFFFE8DA),
            onAction = onRetry
        )

        DetailPublicationState.Loading -> Box(
            modifier = Modifier.fillMaxWidth().padding(top = 32.dp),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = Color(0xFFA54E32))
        }

        is DetailPublicationState.Available -> Unit
    }
}

@Composable
private fun PublicationStatusNotice(
    message: String,
    actionLabel: String,
    buttonColor: Color,
    onAction: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = Color(0xFFFFF0EB),
            border = BorderStroke(1.dp, Color(0xFFEBC5B9))
        ) {
            Text(
                text = message,
                modifier = Modifier.padding(14.dp),
                color = Color(0xFFB44736),
                fontSize = 14.sp,
                lineHeight = 20.sp
            )
        }
        Button(
            onClick = onAction,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = buttonColor,
                contentColor = Color(0xFF352A26)
            )
        ) {
            Text(actionLabel, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Preview(name = "Закрытый доступ к публикации", showBackground = true)
@Composable
private fun Preview_PublicationRestricted() {
    ShelfTheme { DetailPublicationScreen(publicationId = "pub_4_1", currentUserId = null) }
}

@Preview(name = "Ошибка загрузки публикации", showBackground = true)
@Composable
private fun Preview_PublicationLoadError() {
    ShelfTheme {
        PublicationUnavailableContent(DetailPublicationState.LoadError, {}, {})
    }
}

@Preview(name = "Детали публикации", showBackground = true)
@Composable
private fun Preview_DetailPublicationScreen() {
    ShelfTheme { DetailPublicationScreen(publicationId = "pub_2") }
}
