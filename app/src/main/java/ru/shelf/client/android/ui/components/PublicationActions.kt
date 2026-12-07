package ru.shelf.client.android.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.shelf.client.android.R
import ru.shelf.client.android.data.PublicationItem
import ru.shelf.client.android.data.PublicationReaction

@Composable
internal fun PublicationActions(
    publication: PublicationItem,
    userReaction: PublicationReaction,
    showProposalActions: Boolean,
    canWithdraw: Boolean,
    canDeleteRejected: Boolean,
    onApproveClick: (() -> Unit)?,
    onRejectClick: (() -> Unit)?,
    onWithdrawClick: () -> Unit,
    onDeleteClick: () -> Unit,
    onLikeClick: () -> Unit,
    onDislikeClick: () -> Unit,
    onCommentClick: () -> Unit
) {
    if (onApproveClick != null && onRejectClick != null) {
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
        val isLiked = userReaction == PublicationReaction.LIKE
        val isDisliked = userReaction == PublicationReaction.DISLIKE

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
