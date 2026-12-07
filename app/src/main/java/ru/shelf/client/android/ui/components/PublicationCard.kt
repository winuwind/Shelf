package ru.shelf.client.android.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.SubcomposeAsyncImage
import ru.shelf.client.android.R
import ru.shelf.client.android.data.CURRENT_USER_ID
import ru.shelf.client.android.data.PublicationItem
import ru.shelf.client.android.data.PublicationReaction
import ru.shelf.client.android.data.PublicationStatus
import ru.shelf.client.android.data.PublicationsRepository
import ru.shelf.client.android.ui.viewModels.PublicationCardUiState
import ru.shelf.client.android.ui.viewModels.PublicationViewModel
import ru.shelf.client.android.ui.viewModels.buildPublicationCardUiState

private fun extractInitials(name: String): String {
    val parts = name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
    return when {
        parts.isEmpty() -> "А"
        parts.size == 1 -> parts[0].take(1).uppercase()
        else -> (parts[0].take(1) + parts[1].take(1)).uppercase()
    }
}

@Composable
fun PublicationCard(
    publicationId: String,
    modifier: Modifier = Modifier,
    currentUserId: String? = CURRENT_USER_ID,
    fallbackPublication: PublicationItem? = null,
    showCommunityHeader: Boolean = true,
    onCommunityClick: (String) -> Unit = {},
    onAuthorClick: (String) -> Unit = {},
    onOpenPublicationClick: (String) -> Unit = {},
    onObjectClick: (String) -> Unit = {},
    onCollectionClick: (String) -> Unit = {},
    onActionMessage: ((String, Boolean) -> Unit)? = null,
    onApproveClick: (() -> Unit)? = null,
    onRejectClick: (() -> Unit)? = null,
    onDeleted: () -> Unit = {},
    showProposalActions: Boolean = false,
    isDetail: Boolean = false,
    expandDetailGallery: Boolean = false,
    onSignIn: (() -> Unit)? = null,
    onCommentClick: () -> Unit = { onOpenPublicationClick(publicationId) }
) {
    val viewModelStoreOwner = LocalViewModelStoreOwner.current
    val isInspection = LocalInspectionMode.current

    if (viewModelStoreOwner != null && !isInspection) {
        val viewModel: PublicationViewModel = viewModel(
            key = "pub_${publicationId}_${currentUserId ?: "guest"}"
        )
        LaunchedEffect(publicationId, currentUserId, fallbackPublication) {
            viewModel.load(
                publicationId = publicationId,
                currentUserId = currentUserId,
                fallbackPublication = fallbackPublication
            )
        }
        val uiState by viewModel.uiState.collectAsState()

        fun deliverActionFeedback() {
            val feedback = viewModel.uiState.value
            val message = feedback.actionFeedbackMessage ?: return
            val listener = onActionMessage ?: return
            listener(message, feedback.isActionError)
            viewModel.clearActionFeedback()
        }

        LaunchedEffect(uiState.actionFeedbackMessage) {
            deliverActionFeedback()
        }

        var showWithdrawDialog by rememberSaveable(publicationId) { mutableStateOf(false) }

        fun react(save: () -> Unit) {
            if (currentUserId == null && onSignIn != null) onSignIn() else save()
        }

        Box(modifier = modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                PublicationCardContent(
                    uiState = uiState,
                    showCommunityHeader = showCommunityHeader,
                    onCommunityClick = onCommunityClick,
                    onAuthorClick = onAuthorClick,
                    onOpenPublicationClick = onOpenPublicationClick,
                    onObjectClick = onObjectClick,
                    onCollectionClick = onCollectionClick,
                    onLikeClick = { react(viewModel::toggleLike) },
                    onDislikeClick = { react(viewModel::toggleDislike) },
                    onCommentClick = onCommentClick,
                    onWithdrawClick = { showWithdrawDialog = true },
                    onDeleteClick = { viewModel.showDeleteDialog(true) },
                    onApproveClick = onApproveClick,
                    onRejectClick = onRejectClick,
                    onDeleted = onDeleted,
                    showProposalActions = showProposalActions,
                    isDetail = isDetail,
                    initialExpanded = expandDetailGallery
                )
                if (uiState.reactionSaveFailed) ReactionSaveError()
            }

            FloatingNotificationBannerHost(
                message = uiState.actionFeedbackMessage,
                typeError = if (uiState.isActionError) BannerType.Failed else BannerType.Success,
                onDismiss = { viewModel.clearActionFeedback() }
            )

            if (showWithdrawDialog && uiState.publication?.status == PublicationStatus.PENDING) {
                PublicationConfirmationDialog(
                    title = "Отозвать предложенную публикацию?",
                    confirmLabel = "Отозвать",
                    onDismiss = { showWithdrawDialog = false },
                    onConfirm = {
                        showWithdrawDialog = false
                        viewModel.withdrawPublication()
                        deliverActionFeedback()
                    }
                )
            }

            if (uiState.isDeleteDialogVisible) {
                DeletePublicationConfirmationDialog(
                    isRejected = uiState.publication?.status == PublicationStatus.REJECTED,
                    onDismiss = { viewModel.showDeleteDialog(false) },
                    onConfirm = {
                        viewModel.confirmDelete()
                        deliverActionFeedback()
                    }
                )
            }
        }
    } else {
        val publication = remember(publicationId, fallbackPublication) {
            PublicationsRepository.getById(publicationId) ?: fallbackPublication
        }
        val uiState = remember(publication, currentUserId) {
            buildPublicationCardUiState(publication, currentUserId)
        }
        PublicationCardContent(
            uiState = uiState,
            modifier = modifier,
            showCommunityHeader = showCommunityHeader,
            onCommunityClick = onCommunityClick,
            onAuthorClick = onAuthorClick,
            onOpenPublicationClick = onOpenPublicationClick,
            onObjectClick = onObjectClick,
            onCollectionClick = onCollectionClick,
            onCommentClick = onCommentClick,
            onApproveClick = onApproveClick,
            onRejectClick = onRejectClick,
            onDeleted = onDeleted,
            showProposalActions = showProposalActions,
            isDetail = isDetail,
            initialExpanded = expandDetailGallery
        )
    }
}

@Composable
fun PublicationCardContent(
    uiState: PublicationCardUiState,
    modifier: Modifier = Modifier,
    showCommunityHeader: Boolean = true,
    initialExpanded: Boolean = false,
    initialMenuExpanded: Boolean = false,
    onCommunityClick: (String) -> Unit = {},
    onAuthorClick: (String) -> Unit = {},
    onOpenPublicationClick: (String) -> Unit = {},
    onObjectClick: (String) -> Unit = {},
    onCollectionClick: (String) -> Unit = {},
    onLikeClick: () -> Unit = {},
    onDislikeClick: () -> Unit = {},
    onCommentClick: () -> Unit = {},
    onWithdrawClick: () -> Unit = {},
    onDeleteClick: () -> Unit = {},
    onApproveClick: (() -> Unit)? = null,
    onRejectClick: (() -> Unit)? = null,
    onDeleted: () -> Unit = {},
    showProposalActions: Boolean = false,
    isDetail: Boolean = false
) {
    val publication = uiState.publication ?: return
    val isModerationMode = onApproveClick != null && onRejectClick != null
    val primaryActionLabel = when {
        !isDetail -> "Открыть публикацию"
        publication.status == PublicationStatus.PUBLISHED -> "Комментарии"
        else -> null
    }

    LaunchedEffect(publication.status) {
        if (publication.status == PublicationStatus.DELETED) {
            onDeleted()
        }
    }

    val expandInitially = initialExpanded || showProposalActions
    var isExpanded by rememberSaveable(publication.id, expandInitially) { mutableStateOf(expandInitially) }
    var isTextOverflowing by remember(publication.id) { mutableStateOf(false) }
    var isMenuExpanded by remember(publication.id, initialMenuExpanded) { mutableStateOf(initialMenuExpanded) }
    var fullscreenImageIndex by rememberSaveable(publication.id) { mutableStateOf<Int?>(null) }

    val canWithdraw = uiState.isAuthor && publication.status == PublicationStatus.PENDING
    val canDeleteRejected = uiState.isAuthor && publication.status == PublicationStatus.REJECTED
    val canDelete = canDeleteRejected ||
        (uiState.isCommunityOwner && publication.status == PublicationStatus.PUBLISHED)

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, Color(0xFFEEDFD6)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(

            ) {
                if (publication.isPopular && !isModerationMode) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.feed_popular_posts),
                            contentDescription = null,
                            tint = Color.Unspecified
                        )
                        Text(
                            text = "Популярное",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Normal,
                            color = Color(0xFFA6541F)
                        )
                    }
                }

                if (publication.status != PublicationStatus.PUBLISHED) {
                    PublicationStatusBadge(status = publication.status)
                }
            }

            if (showCommunityHeader && !isModerationMode) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onCommunityClick(publication.communityId) }
                            .padding(vertical = 2.dp)
                    ) {
                        CommunityAvatarImage(
                            avatarUrl = uiState.communityAvatarUrl,
                            modifier = Modifier.size(39.dp),
                            cornerRadius = 12.dp
                        )
                        Column(
                            modifier = Modifier.height(39.dp)
                        ) {
                            Text(
                                text = uiState.communityTitle,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Normal,
                                color = Color(0xFF352A26),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.height(20.dp)
                            )
                            Text(
                                text = if (uiState.communityIsPrivate) "Приватное сообщество" else "Открытое сообщество",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Normal,
                                color = Color(0xFF84736B)
                            )
                        }
                    }

                    PublicationMenuAnchor(
                        isExpanded = isMenuExpanded,
                        primaryActionLabel = primaryActionLabel,
                        canWithdraw = canWithdraw,
                        canDelete = canDelete,
                        onOpenMenu = { isMenuExpanded = true },
                        onDismiss = { isMenuExpanded = false },
                        onOpenPublication = {
                            isMenuExpanded = false
                            if (isDetail) onCommentClick() else onOpenPublicationClick(publication.id)
                        },
                        onWithdraw = {
                            isMenuExpanded = false
                            onWithdrawClick()
                        },
                        onDelete = {
                            isMenuExpanded = false
                            onDeleteClick()
                        }
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(34.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val authorClickable = !publication.isAnonymous && publication.authorId.isNotBlank()
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .then(
                            if (authorClickable) {
                                Modifier.clickable { onAuthorClick(publication.authorId) }
                            } else {
                                Modifier
                            }
                        )
                ) {
                    AuthorAvatar(
                        isAnonymous = publication.isAnonymous,
                        isAuthor = uiState.isAuthor,
                        authorName = uiState.authorName,
                        authorAvatarUrl = uiState.authorAvatarUrl
                    )

                    Column(

                    ) {
                        Text(
                            text = if (publication.isAnonymous) "Аноним" else uiState.authorName,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Normal,
                            color = Color(0xFF352A26),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.height(18.dp)
                        )
                        val displayDate = if (isModerationMode && !publication.date.startsWith("Отправлено")) {
                            "Отправлено ${publication.date}"
                        } else {
                            publication.date
                        }
                        Text(
                            text = displayDate,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Normal,
                            color = Color(0xFF84736B),
                            modifier = Modifier.height(16.dp)
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (!showCommunityHeader || isModerationMode) {
                        PublicationMenuAnchor(
                            isExpanded = isMenuExpanded,
                            primaryActionLabel = primaryActionLabel,
                            canWithdraw = canWithdraw,
                            canDelete = canDelete,
                            onOpenMenu = { isMenuExpanded = true },
                            onDismiss = { isMenuExpanded = false },
                            onOpenPublication = {
                                isMenuExpanded = false
                                if (isDetail) onCommentClick() else onOpenPublicationClick(publication.id)
                            },
                            onWithdraw = {
                                isMenuExpanded = false
                                onWithdrawClick()
                            },
                            onDelete = {
                                isMenuExpanded = false
                                onDeleteClick()
                            }
                        )
                    }
                }
            }

            if (publication.text.isNotEmpty()) {
                val annotatedText = remember(publication.text) {
                    buildFormattedPublicationText(publication.text)
                }
                Text(
                    text = annotatedText,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Normal,
                    color = Color(0xFF352A26),
                    lineHeight = 21.75.sp,
                    maxLines = if (isExpanded || isDetail) Int.MAX_VALUE else 5,
                    overflow = TextOverflow.Ellipsis,
                    onTextLayout = { layoutResult ->
                        if (!isExpanded) {
                            isTextOverflowing = layoutResult.hasVisualOverflow
                        }
                    }
                )
            }

            val hasHiddenImages = publication.imageUrls.size > 1
            val hasHiddenObjects = uiState.attachedObjects.size > 1
            val hasHiddenCollections = uiState.attachedCollections.size > 1
            val showExpandButton = !isDetail && !isExpanded &&
                (isTextOverflowing || hasHiddenImages || hasHiddenObjects || hasHiddenCollections)

            if (showExpandButton) {
                Text(
                    text = "Показать полностью",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color(0xFFA54E32),
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable { isExpanded = true }
                        .padding(vertical = 2.dp)
                )
            }

            val images = publication.imageUrls.take(PublicationItem.MAX_IMAGES)
            if (images.isNotEmpty()) {
                if (!isExpanded) {
                    val extraCount = images.size - 1
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(188.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFFFFF0E5))
                            .clickable { fullscreenImageIndex = 0 }
                    ) {
                        PublicationImageItem(
                            imageUrl = images.first(),
                            modifier = Modifier.fillMaxSize()
                        )
                        if (extraCount > 0) {
                            RemainingCountBadge(
                                count = extraCount,
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(8.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { isExpanded = true }
                            )
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        images.chunked(2).forEachIndexed { rowIndex, rowImages ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                rowImages.forEachIndexed { colIndex, url ->
                                    val imageIndex = rowIndex * 2 + colIndex
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(120.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(Color(0xFFFFF0E5))
                                            .clickable { fullscreenImageIndex = imageIndex }
                                    ) {
                                        PublicationImageItem(
                                            imageUrl = url,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                }
                                if (rowImages.size == 1) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }

            fullscreenImageIndex?.let { selectedIndex ->
                if (images.isNotEmpty()) {
                    FullscreenPublicationImageDialog(
                        images = images,
                        initialIndex = selectedIndex.coerceIn(0, images.lastIndex),
                        communityTitle = uiState.communityTitle,
                        authorAndDate = listOf(
                            if (publication.isAnonymous) "Аноним" else uiState.authorName,
                            publication.date
                        ).filter { it.isNotBlank() }.joinToString(" · "),
                        onDismiss = { fullscreenImageIndex = null }
                    )
                }
            }

            if (uiState.attachedObjects.isNotEmpty()) {
                val objectsToShow = if (isExpanded || isDetail) {
                    uiState.attachedObjects
                } else {
                    listOf(uiState.attachedObjects.first())
                }
                val remainingObjects = if (isExpanded || isDetail) 0 else (uiState.attachedObjects.size - 1).coerceAtLeast(0)

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    objectsToShow.forEachIndexed { index, attachedObj ->
                        val badgeCount = if (index == 0) remainingObjects else 0
                        AttachedCatalogObjectCard(
                            item = attachedObj,
                            remainingCount = badgeCount,
                            onObjectClick = onObjectClick,
                            onExpandClick = { isExpanded = true }
                        )
                    }
                }
            }

            if (uiState.attachedCollections.isNotEmpty()) {
                val collectionsToShow = if (isExpanded || isDetail) {
                    uiState.attachedCollections
                } else {
                    listOf(uiState.attachedCollections.first())
                }
                val remainingCollections = if (isExpanded || isDetail) 0 else (uiState.attachedCollections.size - 1).coerceAtLeast(0)

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    collectionsToShow.forEachIndexed { index, attachedCol ->
                        val badgeCount = if (index == 0) remainingCollections else 0
                        AttachedCollectionCard(
                            item = attachedCol,
                            remainingCount = badgeCount,
                            showVisibilityInsteadOfOwner = publication.isAnonymous,
                            onCollectionClick = onCollectionClick,
                            onExpandClick = { isExpanded = true }
                        )
                    }
                }
            }

            if (publication.status == PublicationStatus.REJECTED) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFFFFF0EB),
                    border = BorderStroke(1.dp, Color(0xFFEBC5B9)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Причина отклонения",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF352A26)
                        )
                        Text(
                            text = publication.rejectionReason?.takeIf { it.isNotBlank() } ?: "Причина не указана",
                            fontSize = 13.sp,
                            color = Color(0xFF352A26),
                            lineHeight = 18.sp
                        )
                        publication.rejectionDate?.takeIf { it.isNotBlank() }?.let { date ->
                            Text(
                                text = "Отклонено: $date",
                                fontSize = 11.sp,
                                color = Color(0xFF84736B)
                            )
                        }
                    }
                }
            }

            if (isModerationMode) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onApproveClick,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF7C5AC)),
                        elevation = ButtonDefaults.buttonElevation(0.dp)
                    ) {
                        Text(
                            text = "Одобрить",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF352A26)
                        )
                    }

                    OutlinedButton(
                        onClick = onRejectClick,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.outlinedButtonColors(containerColor = Color(0xFFFFF0EB)),
                        border = BorderStroke(1.dp, Color(0xFFEBC5B9)),
                        elevation = ButtonDefaults.buttonElevation(0.dp)
                    ) {
                        Text(
                            text = "Отклонить",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFFB44736)
                        )
                    }
                }
            } else if (showProposalActions && (canWithdraw || canDeleteRejected)) {
                Button(
                    onClick = if (canWithdraw) onWithdrawClick else onDeleteClick,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFFFE8DA),
                        contentColor = Color(0xFF352A26)
                    )
                ) {
                    Text(
                        text = if (canWithdraw) "Отозвать публикацию" else "Удалить",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            } else {
                val isLiked = uiState.userReaction == PublicationReaction.LIKE
                val isDisliked = uiState.userReaction == PublicationReaction.DISLIKE

                Column(modifier = Modifier.fillMaxWidth()) {
                    HorizontalDivider(color = Color(0xFFEEDFD6), thickness = 1.dp)
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(100.dp))
                                    .background(if (isLiked) Color(0xFFFFE8DA) else Color(0xFFFFF0E5))
                                    .clickable { onLikeClick() }
                                    .padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    painter = painterResource(id = R.drawable.feed_like),
                                    contentDescription = "Нравится",
                                    tint = if (isLiked) Color(0xFFDE6B3B) else Color(0xFFA54E32),
                                    modifier = Modifier.size(17.dp)
                                )
                                Text(
                                    text = publication.likesCount.toString(),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Normal,
                                    color = if (isLiked) Color(0xFFDE6B3B) else Color(0xFFA54E32)
                                )
                            }

                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(100.dp))
                                    .background(if (isDisliked) Color(0xFFFFF0EB) else Color.Transparent)
                                    .clickable { onDislikeClick() }
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    painter = painterResource(id = R.drawable.feed_dislike),
                                    contentDescription = "Не нравится",
                                    tint = if (isDisliked) Color(0xFFB44736) else Color(0xFF84736B),
                                    modifier = Modifier.size(17.dp)
                                )
                                Text(
                                    text = publication.dislikesCount.toString(),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Normal,
                                    color = if (isDisliked) Color(0xFFB44736) else Color(0xFF84736B)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onCommentClick() }
                                .padding(horizontal = 4.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.feed_comment),
                                contentDescription = "Комментарии",
                                tint = Color(0xFF84736B),
                                modifier = Modifier.size(17.dp)
                            )
                            Text(
                                text = publication.commentsCount.toString(),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Normal,
                                color = Color(0xFF84736B)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AuthorAvatar(
    isAnonymous: Boolean,
    isAuthor: Boolean,
    authorName: String,
    authorAvatarUrl: String?
) {
    if (isAnonymous) {
        Box(modifier = Modifier.size(28.dp)) {
            Image(
                painter = painterResource(id = R.drawable.standard_avatar),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().clip(CircleShape)
            )
            if (isAuthor) {
                Surface(
                    modifier = Modifier.align(Alignment.BottomEnd).offset(x = 4.dp, y = 3.dp),
                    color = Color(0xFFFFE8DA),
                    shape = CircleShape,
                    border = BorderStroke(1.dp, Color.White)
                ) {
                    Text(
                        text = "Вы",
                        modifier = Modifier.padding(horizontal = 3.dp),
                        color = Color(0xFFA54E32),
                        fontSize = 8.sp,
                        lineHeight = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    } else if (!authorAvatarUrl.isNullOrBlank()) {
        SubcomposeAsyncImage(
            model = authorAvatarUrl,
            contentDescription = authorName,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape),
            loading = { InitialsAvatarCircle(authorName) },
            error = { InitialsAvatarCircle(authorName) }
        )
    } else {
        InitialsAvatarCircle(authorName)
    }
}

@Composable
private fun InitialsAvatarCircle(name: String) {
    Box(
        modifier = Modifier
            .size(28.dp)
            .clip(CircleShape)
            .background(Color(0xFFFFE8DA)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = extractInitials(name),
            fontSize = 11.sp,
            fontWeight = FontWeight.Normal,
            color = Color(0xFFA54E32)
        )
    }
}

@Composable
private fun PublicationStatusBadge(status: PublicationStatus) {
    val (bgColor, textColor) = when (status) {
        PublicationStatus.PENDING -> Color(0xFFFFF0E5) to Color(0xFFA54E32)
        PublicationStatus.REJECTED,
        PublicationStatus.DELETED -> Color(0xFFFFF0EB) to Color(0xFFB44736)
        PublicationStatus.PUBLISHED -> return
    }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(bgColor)
            .padding(horizontal = 10.dp, vertical = 5.dp)
    ) {
        Text(
            text = status.label,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = textColor
        )
    }
}

@Composable
private fun PublicationMenuAnchor(
    isExpanded: Boolean,
    primaryActionLabel: String?,
    canWithdraw: Boolean,
    canDelete: Boolean,
    onOpenMenu: () -> Unit,
    onDismiss: () -> Unit,
    onOpenPublication: () -> Unit,
    onWithdraw: () -> Unit,
    onDelete: () -> Unit
) {
    Box {
        Icon(
            painter = painterResource(id = R.drawable.feed_post_menu),
            contentDescription = "Меню публикации",
            tint = Color.Unspecified,
            modifier = Modifier
                .clickable { onOpenMenu() }
        )

        DropdownMenu(
            expanded = isExpanded,
            onDismissRequest = onDismiss,
            shape = RoundedCornerShape(16.dp),
            containerColor = Color.White,
            border = BorderStroke(1.dp, Color(0xFFEEDFD6)),
            shadowElevation = 6.dp
        ) {
            if (primaryActionLabel != null) {
                DropdownMenuItem(
                    text = {
                        Text(
                            text = primaryActionLabel,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Normal,
                            color = Color(0xFF352A26)
                        )
                    },
                    onClick = onOpenPublication
                )
            }

            if (canWithdraw) {
                HorizontalDivider(color = Color(0xFFF3E7E0), thickness = 1.dp)
                DropdownMenuItem(
                    text = {
                        Text(
                            text = "Отозвать публикацию",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Normal,
                            color = Color(0xFF352A26)
                        )
                    },
                    leadingIcon = {
                        Icon(
                            painter = painterResource(id = R.drawable.collection_delete),
                            contentDescription = null,
                            tint = Color(0xFFB44736),
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    onClick = onWithdraw
                )
            }

            if (canDelete) {
                HorizontalDivider(color = Color(0xFFF3E7E0), thickness = 1.dp)
                DropdownMenuItem(
                    text = {
                        Text(
                            text = "Удалить",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Normal,
                            color = Color(0xFFB44736)
                        )
                    },
                    leadingIcon = {
                        Icon(
                            painter = painterResource(id = R.drawable.collection_delete),
                            contentDescription = null,
                            tint = Color(0xFFB44736),
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    onClick = onDelete
                )
            }
        }
    }
}
