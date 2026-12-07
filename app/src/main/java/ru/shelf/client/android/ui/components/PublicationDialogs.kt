package ru.shelf.client.android.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

@Composable
internal fun DeletePublicationConfirmationDialog(
    isRejected: Boolean,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    PublicationConfirmationDialog(
        title = if (isRejected) "Удалить отклонённую публикацию?" else "Удалить публикацию?",
        confirmLabel = "Удалить",
        description = if (isRejected) null else "Публикацию после удаления не вернуть :(",
        onDismiss = onDismiss,
        onConfirm = onConfirm
    )
}

@Composable
internal fun AnonymousPublicationCommentConfirmationDialog(
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    PublicationConfirmationDialog(
        title = "Комментарий будет опубликован от вашего имени.",
        confirmLabel = "Отправить",
        description = "Другие пользователи не узнают, что вы автор публикации, но смогут связать комментарий с вами.",
        onDismiss = onDismiss,
        onConfirm = onConfirm,
        isDestructive = false
    )
}

@Composable
internal fun PublicationConfirmationDialog(
    title: String,
    confirmLabel: String,
    description: String? = null,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
    isDestructive: Boolean = true
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF8F4)),
            border = BorderStroke(1.dp, Color(0xFFEEDFD6)),
            modifier = Modifier.padding(horizontal = 24.dp).widthIn(max = 360.dp).fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                Text(
                    text = title,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF352A26)
                )

                if (description != null) {
                    Text(
                        text = description,
                        fontSize = 14.sp,
                        color = Color(0xFF84736B),
                        lineHeight = 20.sp
                    )
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (isDestructive) Color(0xFFB44736) else Color(0xFFF7C5AC))
                            .clickable { onConfirm() },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = confirmLabel,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isDestructive) Color.White else Color(0xFF352A26)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFFFFE8DA))
                            .clickable { onDismiss() },
                        contentAlignment = Alignment.Center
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
}
