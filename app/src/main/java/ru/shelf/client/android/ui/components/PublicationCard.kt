package ru.shelf.client.android.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.SubcomposeAsyncImage
import ru.shelf.client.android.R
import ru.shelf.client.android.data.CURRENT_USER_ID
import ru.shelf.client.android.data.CatalogObject
import ru.shelf.client.android.data.Collection
import ru.shelf.client.android.data.CollectionVisibility
import ru.shelf.client.android.data.PublicationItem
import ru.shelf.client.android.data.PublicationReaction
import ru.shelf.client.android.data.PublicationStatus
import ru.shelf.client.android.data.PublicationsRepository
import ru.shelf.client.android.data.mockCategory
import ru.shelf.client.android.ui.theme.ShelfTheme
import ru.shelf.client.android.ui.viewModels.AttachedCatalogObjectUi
import ru.shelf.client.android.ui.viewModels.AttachedCollectionUi
import ru.shelf.client.android.ui.viewModels.PublicationCardUiState
import ru.shelf.client.android.ui.viewModels.PublicationViewModel
import ru.shelf.client.android.ui.viewModels.buildPublicationCardUiState
import java.util.Locale

private val urlRegex = Regex("""(https?://[^\s<>"]+|www\.[^\s<>"]+)""", RegexOption.IGNORE_CASE)

private fun buildLinkAnnotatedText(rawText: String): AnnotatedString = buildAnnotatedString {
    append(rawText)
    val linkStyle = TextLinkStyles(
        style = SpanStyle(
            color = Color(0xFFA54E32),
            textDecoration = TextDecoration.Underline
        )
    )
    urlRegex.findAll(rawText).forEach { match ->
        var end = match.range.last + 1
        while (end > match.range.first && rawText[end - 1] in charArrayOf('.', ',', ')', ';', '!', '?')) {
            end--
        }
        if (end > match.range.first) {
            val matchedUrl = rawText.substring(match.range.first, end)
            val normalizedUrl = if (matchedUrl.startsWith("www.", ignoreCase = true)) {
                "https://$matchedUrl"
            } else {
                matchedUrl
            }
            addLink(
                url = LinkAnnotation.Url(url = normalizedUrl, styles = linkStyle),
                start = match.range.first,
                end = end
            )
        }
    }
}

private fun extractInitials(name: String): String {
    val parts = name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
    return when {
        parts.isEmpty() -> "А"
        parts.size == 1 -> parts[0].take(1).uppercase()
        else -> (parts[0].take(1) + parts[1].take(1)).uppercase()
    }
}

private fun formatCollectionObjectsCount(count: Int): String {
    val absCount = kotlin.math.abs(count)
    val mod100 = absCount % 100
    val mod10 = absCount % 10
    val word = when {
        mod100 in 11..14 -> "объектов"
        mod10 == 1 -> "объект"
        mod10 in 2..4 -> "объекта"
        else -> "объектов"
    }
    return "$count $word"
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
    onRejectClick: (() -> Unit)? = null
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

        LaunchedEffect(uiState.actionFeedbackMessage) {
            val msg = uiState.actionFeedbackMessage
            if (msg != null) {
                onActionMessage?.invoke(msg, uiState.isActionError)
                viewModel.clearActionFeedback()
            }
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
            onLikeClick = { viewModel.toggleLike() },
            onDislikeClick = { viewModel.toggleDislike() },
            onCommentClick = { onOpenPublicationClick(publicationId) },
            onWithdrawClick = { viewModel.withdrawPublication() },
            onDeleteClick = { viewModel.deletePublication() },
            onApproveClick = onApproveClick,
            onRejectClick = onRejectClick
        )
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
            onCommentClick = { onOpenPublicationClick(publicationId) },
            onApproveClick = onApproveClick,
            onRejectClick = onRejectClick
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
    onRejectClick: (() -> Unit)? = null
) {
    val publication = uiState.publication ?: return
    val isModerationMode = onApproveClick != null && onRejectClick != null

    var isExpanded by remember(publication.id, initialExpanded) { mutableStateOf(initialExpanded) }
    var isTextOverflowing by remember(publication.id) { mutableStateOf(false) }
    var isMenuExpanded by remember(publication.id, initialMenuExpanded) { mutableStateOf(initialMenuExpanded) }

    val canWithdraw = publication.status != PublicationStatus.PUBLISHED && uiState.isAuthor
    val canDelete = uiState.isCommunityOwner && publication.status == PublicationStatus.PUBLISHED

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
            // Popular badge (Figma 225:25385)
            if (publication.isPopular && !isModerationMode) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.feed_popular_posts),
                        contentDescription = null,
                        tint = Color(0xFFA6541F),
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "Популярное",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Normal,
                        color = Color(0xFFA6541F)
                    )
                }
            }

            // Community Header Row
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
                            modifier = Modifier.size(38.dp),
                            cornerRadius = 12.dp
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = uiState.communityTitle,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Normal,
                                color = Color(0xFF352A26),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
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
                        canWithdraw = canWithdraw,
                        canDelete = canDelete,
                        onOpenMenu = { isMenuExpanded = true },
                        onDismiss = { isMenuExpanded = false },
                        onOpenPublication = {
                            isMenuExpanded = false
                            onOpenPublicationClick(publication.id)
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

            // Author Row + Status Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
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
                                Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onAuthorClick(publication.authorId) }
                                    .padding(vertical = 2.dp)
                            } else {
                                Modifier
                            }
                        )
                ) {
                    AuthorAvatar(
                        isAnonymous = publication.isAnonymous,
                        authorName = uiState.authorName,
                        authorAvatarUrl = uiState.authorAvatarUrl
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = if (publication.isAnonymous) "Аноним" else uiState.authorName,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Normal,
                            color = Color(0xFF352A26),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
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
                            color = Color(0xFF84736B)
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (publication.status != PublicationStatus.PUBLISHED) {
                        PublicationStatusBadge(status = publication.status)
                    }
                    if (!showCommunityHeader || isModerationMode) {
                        PublicationMenuAnchor(
                            isExpanded = isMenuExpanded,
                            canWithdraw = canWithdraw,
                            canDelete = canDelete,
                            onOpenMenu = { isMenuExpanded = true },
                            onDismiss = { isMenuExpanded = false },
                            onOpenPublication = {
                                isMenuExpanded = false
                                onOpenPublicationClick(publication.id)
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

            // Text content (literal HTML tags preserved, URLs highlighted & clickable)
            if (publication.text.isNotEmpty()) {
                val annotatedText = remember(publication.text) {
                    buildLinkAnnotatedText(publication.text)
                }
                Text(
                    text = annotatedText,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Normal,
                    color = Color(0xFF352A26),
                    lineHeight = 21.75.sp,
                    maxLines = if (isExpanded) Int.MAX_VALUE else 5,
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
            val showExpandButton = !isExpanded &&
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

            // Images (max 10)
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
                            .then(
                                if (extraCount > 0) Modifier.clickable { isExpanded = true } else Modifier
                            )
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
                            )
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        images.chunked(2).forEach { rowImages ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                rowImages.forEach { url ->
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(120.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(Color(0xFFFFF0E5))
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

            // Attached Catalog Objects (max 5)
            if (uiState.attachedObjects.isNotEmpty()) {
                val objectsToShow = if (isExpanded) {
                    uiState.attachedObjects
                } else {
                    listOf(uiState.attachedObjects.first())
                }
                val remainingObjects = if (isExpanded) 0 else (uiState.attachedObjects.size - 1).coerceAtLeast(0)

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

            // Attached Collections (max 3)
            if (uiState.attachedCollections.isNotEmpty()) {
                val collectionsToShow = if (isExpanded) {
                    uiState.attachedCollections
                } else {
                    listOf(uiState.attachedCollections.first())
                }
                val remainingCollections = if (isExpanded) 0 else (uiState.attachedCollections.size - 1).coerceAtLeast(0)

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    collectionsToShow.forEachIndexed { index, attachedCol ->
                        val badgeCount = if (index == 0) remainingCollections else 0
                        AttachedCollectionCard(
                            item = attachedCol,
                            remainingCount = badgeCount,
                            onCollectionClick = onCollectionClick,
                            onExpandClick = { isExpanded = true }
                        )
                    }
                }
            }

            // Rejection reason card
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
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Причина отклонения",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFFB44736)
                            )
                            if (!publication.rejectionDate.isNullOrBlank()) {
                                Text(
                                    text = publication.rejectionDate,
                                    fontSize = 11.sp,
                                    color = Color(0xFF84736B)
                                )
                            }
                        }
                        Text(
                            text = publication.rejectionReason?.takeIf { it.isNotBlank() } ?: "Причина не указана",
                            fontSize = 13.sp,
                            color = Color(0xFF352A26),
                            lineHeight = 18.sp
                        )
                    }
                }
            }

            // Moderation actions or Reactions footer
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
    authorName: String,
    authorAvatarUrl: String?
) {
    if (isAnonymous) {
        Image(
            painter = painterResource(id = R.drawable.standard_avatar),
            contentDescription = "Аноним",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
        )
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
                .size(24.dp)
                .clip(CircleShape)
                .clickable { onOpenMenu() }
                .padding(2.dp)
        )

        DropdownMenu(
            expanded = isExpanded,
            onDismissRequest = onDismiss,
            shape = RoundedCornerShape(16.dp),
            containerColor = Color.White,
            border = BorderStroke(1.dp, Color(0xFFEEDFD6)),
            shadowElevation = 6.dp
        ) {
            DropdownMenuItem(
                text = {
                    Text(
                        text = "Открыть публикацию",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Normal,
                        color = Color(0xFF352A26)
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                        contentDescription = null,
                        tint = Color(0xFF352A26),
                        modifier = Modifier.size(18.dp)
                    )
                },
                onClick = onOpenPublication
            )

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
                            imageVector = Icons.AutoMirrored.Outlined.Undo,
                            contentDescription = null,
                            tint = Color(0xFF352A26),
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

@Composable
private fun PublicationImageItem(
    imageUrl: String,
    modifier: Modifier = Modifier
) {
    SubcomposeAsyncImage(
        model = imageUrl,
        contentDescription = "Изображение публикации",
        contentScale = ContentScale.Crop,
        modifier = modifier,
        loading = {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFFFFF0E5)),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.standard_object_cover),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        },
        error = {
            Image(
                painter = painterResource(id = R.drawable.standard_object_cover),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    )
}

@Composable
private fun RemainingCountBadge(
    count: Int,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xB8352A26))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "+$count",
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color.White
        )
    }
}

@Composable
private fun AttachedCatalogObjectCard(
    item: AttachedCatalogObjectUi,
    remainingCount: Int,
    onObjectClick: (String) -> Unit,
    onExpandClick: () -> Unit
) {
    when (item) {
        is AttachedCatalogObjectUi.Available -> {
            val obj = item.catalogObject
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color(0xFFFFF9F5),
                border = BorderStroke(1.dp, Color(0xFFEEDFD6)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable {
                        if (remainingCount > 0) onExpandClick() else onObjectClick(obj.id)
                    }
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .width(60.dp)
                            .height(74.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFFFFE8DA)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (!obj.imageUrl.isNullOrBlank()) {
                            SubcomposeAsyncImage(
                                model = obj.imageUrl,
                                contentDescription = obj.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                                error = {
                                    Image(
                                        painter = painterResource(id = R.drawable.standard_object_cover),
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            )
                        } else {
                            Image(
                                painter = painterResource(id = R.drawable.standard_object_cover),
                                contentDescription = obj.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.feed_catalog_object),
                                contentDescription = null,
                                tint = Color(0xFFA6541F),
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = "Объект каталога · ${obj.category.name}",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Normal,
                                color = Color(0xFFA54E32),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Text(
                            text = obj.title,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF352A26),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )

                        val subtitle = obj.rating?.let {
                            "★ ${String.format(Locale.US, "%.1f", it)}"
                        } ?: obj.category.name
                        Text(
                            text = subtitle,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Normal,
                            color = Color(0xFF84736B)
                        )
                    }

                    if (remainingCount > 0) {
                        RemainingCountBadge(count = remainingCount)
                    } else {
                        Icon(
                            painter = painterResource(id = R.drawable.right_arrow),
                            contentDescription = null,
                            tint = Color(0xFFA54E32),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        is AttachedCatalogObjectUi.Unavailable -> {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color(0xFFFFF9F5),
                border = BorderStroke(1.dp, Color(0xFFEEDFD6)),
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (remainingCount > 0) {
                            Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onExpandClick() }
                        } else Modifier
                    )
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.object_unavailable),
                        contentDescription = null,
                        modifier = Modifier.size(40.dp)
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Объект недоступен",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF352A26)
                        )
                        Text(
                            text = "Возможно, он был удалён из каталога",
                            fontSize = 11.sp,
                            color = Color(0xFF84736B)
                        )
                    }
                    if (remainingCount > 0) {
                        RemainingCountBadge(count = remainingCount)
                    }
                }
            }
        }
    }
}

@Composable
private fun AttachedCollectionCard(
    item: AttachedCollectionUi,
    remainingCount: Int,
    onCollectionClick: (String) -> Unit,
    onExpandClick: () -> Unit
) {
    when (item) {
        is AttachedCollectionUi.Available -> {
            val collection = item.collection
            val coverUrl = collection.coverUrl ?: collection.objects.firstOrNull()?.imageUrl
            val count = if (collection.countObject > 0) collection.countObject else collection.objects.size

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color(0xFFFFF9F5),
                border = BorderStroke(1.dp, Color(0xFFEEDFD6)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable {
                        if (remainingCount > 0) onExpandClick() else onCollectionClick(collection.id)
                    }
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .width(60.dp)
                            .height(74.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFFFFE8DA)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (!coverUrl.isNullOrBlank()) {
                            SubcomposeAsyncImage(
                                model = coverUrl,
                                contentDescription = collection.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                                error = {
                                    Icon(
                                        painter = painterResource(id = R.drawable.feed_collection),
                                        contentDescription = null,
                                        tint = Color(0xFFA6541F),
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            )
                        } else {
                            Icon(
                                painter = painterResource(id = R.drawable.feed_collection),
                                contentDescription = null,
                                tint = Color(0xFFA6541F),
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.feed_collection),
                                contentDescription = null,
                                tint = Color(0xFFA6541F),
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = "Коллекция",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Normal,
                                color = Color(0xFFA54E32)
                            )
                        }

                        Text(
                            text = collection.name,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF352A26),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )

                        val ownerSuffix = item.ownerName?.let { " · $it" } ?: ""
                        Text(
                            text = "${formatCollectionObjectsCount(count)}$ownerSuffix",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Normal,
                            color = Color(0xFF84736B),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (remainingCount > 0) {
                        RemainingCountBadge(count = remainingCount)
                    } else {
                        Icon(
                            painter = painterResource(id = R.drawable.right_arrow),
                            contentDescription = null,
                            tint = Color(0xFFA54E32),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        is AttachedCollectionUi.Unavailable -> {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color(0xFFFFF9F5),
                border = BorderStroke(1.dp, Color(0xFFEEDFD6)),
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (remainingCount > 0) {
                            Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onExpandClick() }
                        } else Modifier
                    )
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.object_collection_unavailable),
                        contentDescription = null,
                        modifier = Modifier.size(40.dp)
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Коллекция недоступна",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF352A26)
                        )
                        Text(
                            text = "Доступ к коллекции ограничен или она была удалена",
                            fontSize = 11.sp,
                            color = Color(0xFF84736B)
                        )
                    }
                    if (remainingCount > 0) {
                        RemainingCountBadge(count = remainingCount)
                    }
                }
            }
        }
    }
}

private val previewSampleObject1 = CatalogObject(
    id = "1",
    category = mockCategory[0],
    title = "1984",
    rating = 8.9f
)

private val previewSampleObject2 = CatalogObject(
    id = "10",
    category = mockCategory[0],
    title = "Дюна",
    rating = 8.9f
)

private val previewSampleCollection1 = Collection(
    id = "col_4",
    name = "Антиутопии и классика",
    visibility = CollectionVisibility.PUBLIC,
    countObject = 12
)

private val previewSampleCollection2 = Collection(
    id = "col_5",
    name = "Лучшая фантастика",
    visibility = CollectionVisibility.PUBLIC,
    countObject = 8
)

@Preview(name = "1. Обычная + Популярная + Ссылка", showBackground = true)
@Composable
private fun Preview_PublicationCard_PopularWithLink() {
    ShelfTheme {
        Box(modifier = Modifier.background(Color(0xFFFFF9F5)).padding(16.dp)) {
            PublicationCardContent(
                uiState = PublicationCardUiState(
                    publication = PublicationItem(
                        id = "pub_1",
                        communityId = "1",
                        authorId = "user_anna_smirnova",
                        date = "Сегодня в 14:20",
                        text = "Всем привет! Завершила чтение романа «Пиранези». Подробный разбор: https://shelf.ru/reviews/piranesi и немного тегов <b>для проверки</b>.",
                        likesCount = 24,
                        dislikesCount = 1,
                        commentsCount = 5,
                        status = PublicationStatus.PUBLISHED,
                        isPopular = true
                    ),
                    communityTitle = "Мир книгоманов",
                    communityIsPrivate = false,
                    authorName = "Анна Смирнова",
                    userReaction = PublicationReaction.LIKE,
                    attachedObjects = listOf(AttachedCatalogObjectUi.Available(previewSampleObject1))
                )
            )
        }
    }
}

@Preview(name = "2. Свёрнутая (+N и Показать полностью)", showBackground = true, heightDp = 820)
@Composable
private fun Preview_PublicationCard_CollapsedMulti() {
    ShelfTheme {
        Box(modifier = Modifier.background(Color(0xFFFFF9F5)).padding(16.dp)) {
            PublicationCardContent(
                uiState = PublicationCardUiState(
                    publication = PublicationItem(
                        id = "pub_2",
                        communityId = "1",
                        authorId = "user_dmitry_kovalev",
                        date = "Вчера в 18:05",
                        text = "Большой обзор классических антиутопий этого месяца.\nСтрока 2: подробности о стиле и структуре повествования.\nСтрока 3: сравнение нескольких переводов.\nСтрока 4: заметки о редких изданиях.\nСтрока 5: рекомендации для первого чтения.\nСтрока 6: скрытая часть текста.",
                        likesCount = 18,
                        dislikesCount = 2,
                        commentsCount = 4,
                        status = PublicationStatus.PUBLISHED,
                        imageUrls = listOf("img1", "img2", "img3", "img4")
                    ),
                    communityTitle = "Мир книгоманов",
                    authorName = "Дмитрий Ковалёв",
                    attachedObjects = listOf(
                        AttachedCatalogObjectUi.Available(previewSampleObject1),
                        AttachedCatalogObjectUi.Available(previewSampleObject2)
                    ),
                    attachedCollections = listOf(
                        AttachedCollectionUi.Available(previewSampleCollection1, "Анна Смирнова"),
                        AttachedCollectionUi.Available(previewSampleCollection2, "Дмитрий Ковалёв")
                    )
                ),
                initialExpanded = false
            )
        }
    }
}

@Preview(name = "3. Развёрнутая (сетка фото + все вложения)", showBackground = true, heightDp = 1150)
@Composable
private fun Preview_PublicationCard_ExpandedMulti() {
    ShelfTheme {
        Box(modifier = Modifier.background(Color(0xFFFFF9F5)).padding(16.dp)) {
            PublicationCardContent(
                uiState = PublicationCardUiState(
                    publication = PublicationItem(
                        id = "pub_2",
                        communityId = "1",
                        authorId = "user_dmitry_kovalev",
                        date = "Вчера в 18:05",
                        text = "Большой обзор классических антиутопий этого месяца.\nСтрока 2: подробности о стиле и структуре повествования.\nСтрока 3: сравнение нескольких переводов.\nСтрока 4: заметки о редких изданиях.\nСтрока 5: рекомендации для первого чтения.\nСтрока 6: теперь видна полностью!",
                        likesCount = 18,
                        dislikesCount = 2,
                        commentsCount = 4,
                        status = PublicationStatus.PUBLISHED,
                        imageUrls = listOf("img1", "img2", "img3")
                    ),
                    communityTitle = "Мир книгоманов",
                    authorName = "Дмитрий Ковалёв",
                    attachedObjects = listOf(
                        AttachedCatalogObjectUi.Available(previewSampleObject1),
                        AttachedCatalogObjectUi.Available(previewSampleObject2)
                    ),
                    attachedCollections = listOf(
                        AttachedCollectionUi.Available(previewSampleCollection1, "Анна Смирнова"),
                        AttachedCollectionUi.Available(previewSampleCollection2, "Дмитрий Ковалёв")
                    )
                ),
                initialExpanded = true
            )
        }
    }
}

@Preview(name = "4. Аноним + недоступные вложения", showBackground = true)
@Composable
private fun Preview_PublicationCard_AnonymousAndUnavailable() {
    ShelfTheme {
        Box(modifier = Modifier.background(Color(0xFFFFF9F5)).padding(16.dp)) {
            PublicationCardContent(
                uiState = PublicationCardUiState(
                    publication = PublicationItem(
                        id = "pub_anon",
                        communityId = "3",
                        authorId = "user_dmitry_kovalev",
                        date = "3 дня назад",
                        text = "Анонимная запись с недоступным объектом и скрытой коллекцией.",
                        likesCount = 14,
                        commentsCount = 3,
                        isAnonymous = true
                    ),
                    communityTitle = "Клуб любителей манги",
                    communityIsPrivate = true,
                    authorName = "Дмитрий Ковалёв",
                    attachedObjects = listOf(AttachedCatalogObjectUi.Unavailable("missing")),
                    attachedCollections = listOf(AttachedCollectionUi.Unavailable("col_private"))
                )
            )
        }
    }
}

@Preview(name = "5. На проверке / Отклонена / Удалена", showBackground = true, heightDp = 960)
@Composable
private fun Preview_PublicationCard_Statuses() {
    ShelfTheme {
        Column(
            modifier = Modifier
                .background(Color(0xFFFFF9F5))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            PublicationCardContent(
                uiState = PublicationCardUiState(
                    publication = PublicationItem(
                        id = "mp_1",
                        communityId = "1",
                        authorId = CURRENT_USER_ID,
                        date = "Сегодня в 10:15",
                        text = "Подборка малоизвестных детективов с неожиданной развязкой.",
                        status = PublicationStatus.PENDING
                    ),
                    communityTitle = "Мир книгоманов",
                    authorName = "Вы",
                    isAuthor = true
                )
            )

            PublicationCardContent(
                uiState = PublicationCardUiState(
                    publication = PublicationItem(
                        id = "mp_2",
                        communityId = "1",
                        authorId = CURRENT_USER_ID,
                        date = "Вчера в 15:10",
                        text = "Сравнение двух переводов романа.",
                        status = PublicationStatus.REJECTED,
                        rejectionReason = "Публикация не соответствует тематике сообщества.",
                        rejectionDate = "Вчера в 18:40"
                    ),
                    communityTitle = "Мир книгоманов",
                    authorName = "Вы",
                    isAuthor = true
                )
            )

            PublicationCardContent(
                uiState = PublicationCardUiState(
                    publication = PublicationItem(
                        id = "mp_3",
                        communityId = "1",
                        authorId = CURRENT_USER_ID,
                        date = "2 дня назад",
                        text = "Запись удалена владельцем сообщества.",
                        status = PublicationStatus.DELETED
                    ),
                    communityTitle = "Мир книгоманов",
                    authorName = "Вы"
                )
            )
        }
    }
}

@Preview(name = "6. Модерация (Одобрить / Отклонить)", showBackground = true)
@Composable
private fun Preview_PublicationCard_Moderation() {
    ShelfTheme {
        Box(modifier = Modifier.background(Color(0xFFFFF9F5)).padding(16.dp)) {
            PublicationCardContent(
                uiState = PublicationCardUiState(
                    publication = PublicationItem(
                        id = "prop_1",
                        communityId = "owner_1",
                        authorId = "user_ivan_sokolov",
                        date = "Сегодня в 11:30",
                        text = "Предлагаю обсудить экранизации классических романов последних пяти лет.",
                        status = PublicationStatus.PENDING
                    ),
                    communityTitle = "Моё личное сообщество",
                    authorName = "Иван Соколов",
                    attachedObjects = listOf(AttachedCatalogObjectUi.Available(previewSampleObject1))
                ),
                showCommunityHeader = false,
                onApproveClick = {},
                onRejectClick = {}
            )
        }
    }
}
