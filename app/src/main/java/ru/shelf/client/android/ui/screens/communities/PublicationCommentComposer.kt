package ru.shelf.client.android.ui.screens.communities

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.shelf.client.android.data.CommentSubmissionResult
import ru.shelf.client.android.data.PublicationComment
import ru.shelf.client.android.ui.components.BannerType
import ru.shelf.client.android.ui.components.NotificationBanner

internal enum class CommentComposerMode { New, Reply, Edit }

@Composable
internal fun CommentComposer(
    draft: String,
    feedback: CommentSubmissionResult?,
    onDraftChange: (String) -> Unit,
    onSubmit: () -> Unit,
    mode: CommentComposerMode = CommentComposerMode.New,
    canSubmitDraft: Boolean = true
) {
    val focusRequester = remember { FocusRequester() }
    val draftError = PublicationComment.validateText(draft)
    val error = draftError ?: feedback
    val canSubmit = canSubmitDraft && draft.isNotBlank() && draftError == null
    val submitLabel = when (mode) {
        CommentComposerMode.New -> "Отправить комментарий"
        CommentComposerMode.Reply -> "Отправить ответ"
        CommentComposerMode.Edit -> "Сохранить изменения"
    }
    LaunchedEffect(mode) {
        if (mode != CommentComposerMode.New) focusRequester.requestFocus()
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = draft,
                onValueChange = onDraftChange,
                modifier = Modifier.weight(1f).focusRequester(focusRequester),
                placeholder = { Text(if (mode == CommentComposerMode.Reply) "Написать ответ" else "Написать комментарий") },
                shape = RoundedCornerShape(24.dp),
                isError = draftError != null,
                maxLines = 5
            )
            IconButton(
                onClick = onSubmit,
                enabled = canSubmit,
                colors = IconButtonDefaults.iconButtonColors(
                    containerColor = Color(0xFFF7C5AC),
                    contentColor = commentAccent,
                    disabledContainerColor = Color(0xFFF5EEE8),
                    disabledContentColor = Color(0xFF93847C)
                )
            ) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = submitLabel)
            }
        }
        val errorMessage = when (error) {
            CommentSubmissionResult.TooLong -> "Комментарий не должен превышать ${PublicationComment.MAX_LENGTH} символов"
            CommentSubmissionResult.InvalidCharacters -> "Комментарий содержит недопустимые символы"
            CommentSubmissionResult.RateLimited -> "Комментарии можно отправлять не чаще одного раза в 10 секунд"
            CommentSubmissionResult.PublicationDeleted -> "Публикация удалена"
            CommentSubmissionResult.AccessDenied -> "Публикация доступна только участникам сообщества"
            CommentSubmissionResult.Failed -> "Не удалось отправить комментарий. Попробуйте позже"
            CommentSubmissionResult.Sent, null -> null
        }
        if (errorMessage != null) {
            Text(
                text = errorMessage,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                color = Color(0xFFB44736),
                fontSize = 12.sp,
                lineHeight = 17.sp
            )
        }
        Text(
            text = "${draft.length} / ${PublicationComment.MAX_LENGTH}",
            modifier = Modifier.padding(start = 4.dp),
            color = Color(0xFF84736B),
            fontSize = 11.sp
        )
        if (feedback == CommentSubmissionResult.Sent) {
            Box(Modifier.semantics { liveRegion = LiveRegionMode.Polite }) {
                NotificationBanner(
                    message = "Комментарий отправлен",
                    typeError = BannerType.Success,
                    showLeadingIcon = false
                )
            }
        }
    }
}

@Composable
internal fun InlineCommentComposer(
    draft: String,
    feedback: CommentSubmissionResult?,
    mode: CommentComposerMode,
    onDraftChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onCancel: () -> Unit,
    canSubmitDraft: Boolean = true
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        CommentComposer(
            draft = draft,
            feedback = feedback,
            onDraftChange = onDraftChange,
            onSubmit = onSubmit,
            mode = mode,
            canSubmitDraft = canSubmitDraft
        )
        Button(
            onClick = onCancel,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (mode == CommentComposerMode.Reply) Color(0xFFFFD3D3) else commentSurface,
                contentColor = commentTextColor
            ),
            shape = RoundedCornerShape(14.dp)
        ) {
            Text("Отмена")
        }
    }
}
