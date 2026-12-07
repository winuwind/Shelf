package ru.shelf.client.android.ui.screens.communities

import android.content.ClipData
import android.content.ClipboardManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import ru.shelf.client.android.R
import ru.shelf.client.android.data.PublicationComment
import ru.shelf.client.android.data.PublicationReaction
import ru.shelf.client.android.data.UsersRepository
import ru.shelf.client.android.ui.components.PublicationConfirmationDialog
import ru.shelf.client.android.ui.components.ReactionSaveError
import ru.shelf.client.android.ui.viewModels.PublicationCommentSort
import ru.shelf.client.android.ui.viewModels.PublicationCommentsUiState
import ru.shelf.client.android.ui.viewModels.PublicationCommentsViewModel
import ru.shelf.client.android.ui.viewModels.buildPublicationCommentThreads

internal val commentTextColor = Color(0xFF352A26)
internal val commentAccent = Color(0xFFA54E32)
internal val commentSurface = Color(0xFFFFE8DA)

@Composable
internal fun PublicationComments(
    comments: List<PublicationComment>,
    publicationAuthorId: String?,
    currentUserId: String?,
    state: PublicationCommentsUiState,
    onSignIn: () -> Unit,
    onDraftChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onReply: (PublicationComment?) -> Unit,
    onReplyDraftChange: (String) -> Unit,
    onSubmitReply: () -> Unit,
    onEdit: (PublicationComment?) -> Unit,
    onEditDraftChange: (String) -> Unit,
    onSaveEdit: () -> Unit,
    onSortChange: (PublicationCommentSort) -> Unit,
    onLoadMore: () -> Unit,
    onLoadMoreReplies: (String) -> Unit,
    onReact: (String, PublicationReaction) -> Unit,
    onDelete: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val threads = remember(comments, state.sort) { buildPublicationCommentThreads(comments, state.sort) }
    val revealedCommentIds = setOfNotNull(state.lastSubmittedCommentId, state.replyTo?.id, state.edit?.original?.id)
    val visibleThreads = remember(threads, state.visibleCount, revealedCommentIds) {
        threads.filterIndexed { index, thread ->
            index < state.visibleCount || thread.root.id in revealedCommentIds ||
                thread.replies.any { it.comment.id in revealedCommentIds }
        }
    }

    val editContent: @Composable () -> Unit = {
        state.edit?.let { edit ->
            InlineCommentComposer(
                draft = edit.draft,
                feedback = edit.feedback,
                mode = CommentComposerMode.Edit,
                onDraftChange = onEditDraftChange,
                onSubmit = onSaveEdit,
                onCancel = { onEdit(null) },
                canSubmitDraft = edit.draft.trim() != edit.original.text
            )
        }
    }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Комментарии ${comments.size}", fontSize = 20.sp, fontWeight = FontWeight.SemiBold, color = commentTextColor)

        if (currentUserId != null) {
            CommentComposer(
                draft = state.draft,
                feedback = state.submissionFeedback,
                onDraftChange = onDraftChange,
                onSubmit = onSubmit
            )
        } else {
            GuestCommentPrompt(onSignIn = onSignIn)
        }

        if (threads.isEmpty()) {
            Text("Комментариев пока нет", fontSize = 14.sp, color = commentTextColor)
            return@Column
        }

        CommentSortMenu(selected = state.sort, onSelect = onSortChange)
        visibleThreads.forEach { thread ->
            key(thread.root.id) {
                val replyLimit = state.visibleReplyCounts.getOrDefault(
                    thread.root.id, PublicationCommentsViewModel.REPLY_PAGE_SIZE
                )
                val visibleReplies = thread.visibleReplies(replyLimit, revealedCommentIds)
                val hiddenReplyCount = thread.replies.size - visibleReplies.size
                Surface(color = Color.White, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ThreadComment(
                            comment = thread.root,
                            publicationAuthorId = publicationAuthorId,
                            currentUserId = currentUserId,
                            state = state,
                            onReply = onReply,
                            onSignIn = onSignIn,
                            onReplyDraftChange = onReplyDraftChange,
                            onSubmitReply = onSubmitReply,
                            onEdit = onEdit,
                            editContent = editContent,
                            onReact = onReact,
                            onDelete = onDelete
                        )
                        visibleReplies.forEach { reply ->
                            key(reply.comment.id) {
                                Column(
                                    modifier = Modifier
                                        .padding(start = (8 * reply.depth.coerceAtMost(2)).dp)
                                        .drawBehind {
                                            val x = if (layoutDirection == LayoutDirection.Ltr) 0f else size.width
                                            drawLine(Color(0xFFEEDFD6), Offset(x, 0f), Offset(x, size.height), 1.dp.toPx())
                                        }
                                        .padding(start = 8.dp)
                                ) {
                                    ThreadComment(
                                        comment = reply.comment,
                                        publicationAuthorId = publicationAuthorId,
                                        currentUserId = currentUserId,
                                        state = state,
                                        onReply = onReply,
                                        onSignIn = onSignIn,
                                        onReplyDraftChange = onReplyDraftChange,
                                        onSubmitReply = onSubmitReply,
                                        onEdit = onEdit,
                                        editContent = editContent,
                                        onReact = onReact,
                                        onDelete = onDelete
                                    )
                                }
                            }
                        }
                        if (hiddenReplyCount > 0) {
                            TextButton(onClick = { onLoadMoreReplies(thread.root.id) }) {
                                Text("Показать ещё ответы ($hiddenReplyCount)", color = commentAccent)
                            }
                        }
                    }
                }
            }
        }
        if (threads.size > visibleThreads.size) {
            Button(
                onClick = onLoadMore,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = commentSurface, contentColor = commentTextColor)
            ) {
                Text("Показать ещё комментарии", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun GuestCommentPrompt(onSignIn: () -> Unit) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = Color(0xFFFFF0E5),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text(
                "Войдите, чтобы оставить комментарий",
                modifier = Modifier.padding(12.dp),
                color = Color(0xFF84736B),
                fontSize = 13.sp
            )
        }
        Button(
            onClick = onSignIn,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF7C5AC), contentColor = commentTextColor)
        ) {
            Text("Войти", fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun CommentSortMenu(selected: PublicationCommentSort, onSelect: (PublicationCommentSort) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val menuWidth = maxWidth
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable { expanded = true },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(selected.label, color = commentAccent, fontSize = 14.sp)
            Icon(Icons.Default.KeyboardArrowDown, contentDescription = "Сортировка комментариев", tint = commentAccent)
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.width(menuWidth),
            shape = RoundedCornerShape(14.dp),
            containerColor = Color.White,
            border = BorderStroke(1.dp, Color(0xFFEEDFD6))
        ) {
            PublicationCommentSort.entries.forEach { option ->
                DropdownMenuItem(
                    text = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (option == selected) {
                                Icon(Icons.Default.Check, contentDescription = "Выбрано", modifier = Modifier.size(16.dp))
                            }
                            Text(option.label, color = commentTextColor, fontSize = 14.sp)
                        }
                    },
                    onClick = {
                        expanded = false
                        onSelect(option)
                    }
                )
            }
        }
    }
}

@Composable
private fun ThreadComment(
    comment: PublicationComment,
    publicationAuthorId: String?,
    currentUserId: String?,
    state: PublicationCommentsUiState,
    onReply: (PublicationComment?) -> Unit,
    onReplyDraftChange: (String) -> Unit,
    onSubmitReply: () -> Unit,
    onSignIn: () -> Unit,
    onEdit: (PublicationComment?) -> Unit,
    editContent: @Composable () -> Unit,
    onReact: (String, PublicationReaction) -> Unit,
    onDelete: (String) -> Unit
) {
    PublicationCommentCard(
        comment = comment,
        isAuthor = comment.authorId == publicationAuthorId,
        currentUserId = currentUserId,
        onReply = { if (currentUserId == null) onSignIn() else onReply(comment) },
        onEdit = { onEdit(comment) },
        editContent = editContent.takeIf { currentUserId == comment.authorId && state.edit?.original?.id == comment.id },
        onReact = { onReact(comment.id, it) },
        onDelete = { onDelete(comment.id) }
    )
    if (state.failedReactionCommentId == comment.id) ReactionSaveError()
    if (currentUserId != null && state.replyTo?.id == comment.id) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = Color(0xFFFFF0E5)
        ) {
            Box(Modifier.padding(12.dp)) {
                InlineCommentComposer(
                    draft = state.replyDraft,
                    feedback = state.replyFeedback,
                    mode = CommentComposerMode.Reply,
                    onDraftChange = onReplyDraftChange,
                    onSubmit = onSubmitReply,
                    onCancel = { onReply(null) }
                )
            }
        }
    }
}

@Composable
private fun PublicationCommentCard(
    comment: PublicationComment,
    isAuthor: Boolean,
    currentUserId: String?,
    onReply: () -> Unit,
    onEdit: () -> Unit,
    editContent: (@Composable () -> Unit)?,
    onReact: (PublicationReaction) -> Unit,
    onDelete: () -> Unit
) {
    val context = LocalContext.current
    var menuOpen by remember { mutableStateOf(false) }
    var showDeleteConfirmation by rememberSaveable(comment.id) { mutableStateOf(false) }
    val canManage = currentUserId == comment.authorId

    if (canManage && showDeleteConfirmation) {
        PublicationConfirmationDialog(
            title = "Удалить комментарий?",
            confirmLabel = "Удалить",
            onDismiss = { showDeleteConfirmation = false },
            onConfirm = {
                showDeleteConfirmation = false
                onDelete()
            }
        )
    }
    val name = commentAuthorName(comment.authorId)
    val date = remember(comment.createdAt) {
        SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault()).format(Date(comment.createdAt))
    }

    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.size(30.dp).background(commentSurface, CircleShape), contentAlignment = Alignment.Center) {
                Text(name.split(" ").take(2).joinToString("") { it.take(1) }, color = commentAccent, fontSize = 11.sp)
            }
            Column(Modifier.weight(1f)) {
                Text(if (isAuthor) "$name · Автор" else name, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = commentTextColor)
                Text(
                    text = if (comment.editedAt != null) "$date · изменено" else date,
                    fontSize = 10.sp,
                    color = Color(0xFF84736B)
                )
            }
            Box {
                IconButton(onClick = { menuOpen = true }) {
                    Icon(Icons.Default.MoreVert, contentDescription = "Действия комментария", tint = commentAccent)
                }
                DropdownMenu(
                    expanded = menuOpen,
                    onDismissRequest = { menuOpen = false },
                    shape = RoundedCornerShape(14.dp),
                    containerColor = Color.White,
                    border = BorderStroke(1.dp, Color(0xFFEEDFD6))
                ) {
                    if (canManage) {
                        DropdownMenuItem(
                            text = { Text("Редактировать") },
                            onClick = {
                                menuOpen = false
                                onEdit()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Удалить", color = Color(0xFFB44736)) },
                            onClick = {
                                menuOpen = false
                                showDeleteConfirmation = true
                            }
                        )
                    } else {
                        DropdownMenuItem(
                            text = { Text("Скопировать текст") },
                            onClick = {
                                context.getSystemService(ClipboardManager::class.java)
                                    ?.setPrimaryClip(ClipData.newPlainText("Комментарий", comment.text))
                                menuOpen = false
                            }
                        )
                    }
                }
            }
        }
        comment.replyToAuthorId?.let {
            Text("В ответ ${commentAuthorName(it)}", fontSize = 12.sp, color = commentAccent)
        }
        if (editContent != null) {
            editContent()
        } else {
            Text(comment.text, fontSize = 14.sp, color = commentTextColor)
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            if (editContent == null) {
                TextButton(onClick = onReply) { Text("Ответить", color = commentAccent) }
            }
            Spacer(Modifier.weight(1f))
            val reaction = comment.reactions[currentUserId]
            CommentReaction(R.drawable.feed_like, "Нравится", comment.likes + comment.reactions.count { it.value == PublicationReaction.LIKE }, reaction == PublicationReaction.LIKE) {
                onReact(PublicationReaction.LIKE)
            }
            Spacer(Modifier.width(4.dp))
            CommentReaction(R.drawable.feed_dislike, "Не нравится", comment.dislikes + comment.reactions.count { it.value == PublicationReaction.DISLIKE }, reaction == PublicationReaction.DISLIKE) {
                onReact(PublicationReaction.DISLIKE)
            }
        }
    }
}

@Composable
private fun CommentReaction(icon: Int, label: String, count: Int, selected: Boolean, onClick: () -> Unit) {
    FilledTonalButton(
        onClick = onClick,
        modifier = Modifier.heightIn(min = 40.dp),
        colors = ButtonDefaults.filledTonalButtonColors(
            containerColor = if (selected) Color(0xFFF7C5AC) else commentSurface,
            contentColor = commentAccent
        ),
        contentPadding = PaddingValues(horizontal = 8.dp)
    ) {
        Icon(painterResource(icon), contentDescription = label, modifier = Modifier.size(15.dp))
        Spacer(Modifier.width(4.dp))
        Text(count.toString(), fontSize = 12.sp)
    }
}

private fun commentAuthorName(id: String): String =
    UsersRepository.getById(id)?.name ?: "Пользователь"
