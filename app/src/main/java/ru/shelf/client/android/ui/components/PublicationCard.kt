package ru.shelf.client.android.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.shelf.client.android.R
import ru.shelf.client.android.ui.theme.ShelfTheme

data class PublicationItem(
    val id: String,
    val authorName: String,
    val date: String,
    val text: String,
    val categoryTag: String? = null,
    val likesCount: Int = 0,
    val dislikesCount: Int = 0,
    val commentsCount: Int = 0,
    val statusText: String? = null,
    val isLiked: Boolean = false,
    val communityTitle: String? = null,
    val communityIsPrivate: Boolean? = null,
    val communityAvatarUrl: String? = null,
    val isAnonymous: Boolean = false,
    val isEdited: Boolean = false
)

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
    publication: PublicationItem,
    modifier: Modifier = Modifier,
    communityTitle: String? = publication.communityTitle,
    communityIsPrivate: Boolean? = publication.communityIsPrivate,
    communityAvatarUrl: String? = publication.communityAvatarUrl,
    onMenuClick: () -> Unit = {},
    onLikeClick: () -> Unit = {},
    onDislikeClick: () -> Unit = {},
    onCommentClick: () -> Unit = {},
    onApproveClick: (() -> Unit)? = null,
    onRejectClick: (() -> Unit)? = null
) {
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
            if (onApproveClick != null && onRejectClick != null) {
                // Status badge row (Figma 910:4946)
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFFFFF0E5))
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = publication.statusText ?: "На проверке",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFFA54E32)
                    )
                }

                // Author row
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFFFE8DA)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (publication.isAnonymous) "А" else extractInitials(publication.authorName),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Normal,
                            color = Color(0xFFA54E32)
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = if (publication.isAnonymous) "Анонимный автор" else publication.authorName,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Normal,
                            color = Color(0xFF352A26)
                        )
                        Text(
                            text = if (publication.date.startsWith("Отправлено")) publication.date else "Отправлено ${publication.date}",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Normal,
                            color = Color(0xFF84736B)
                        )
                    }
                }

                // Text
                Text(
                    text = publication.text,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Normal,
                    color = Color(0xFF352A26),
                    lineHeight = 21.75.sp
                )

                // Stacked Approve / Reject buttons (Figma 910:4946)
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
                // Community Header Row (Figma 525:64150 / 525:64288 / 525:64483)
                if (communityTitle != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            CommunityAvatarImage(
                                avatarUrl = communityAvatarUrl,
                                modifier = Modifier.size(38.dp),
                                cornerRadius = 12.dp
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = communityTitle,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Normal,
                                    color = Color(0xFF352A26)
                                )
                                Text(
                                    text = if (communityIsPrivate == true) "Приватное сообщество" else "Открытое сообщество",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Normal,
                                    color = Color(0xFF84736B)
                                )
                            }
                        }

                        Icon(
                            painter = painterResource(id = R.drawable.feed_post_menu),
                            contentDescription = "Меню публикации",
                            tint = Color.Unspecified,
                            modifier = Modifier
                                .size(20.dp)
                                .clickable { onMenuClick() }
                        )
                    }
                }

                // Author Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFFFE8DA)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (publication.isAnonymous) "А" else extractInitials(publication.authorName),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Normal,
                                color = Color(0xFFA54E32)
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = if (publication.isAnonymous) "Анонимный автор" else publication.authorName,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Normal,
                                color = Color(0xFF352A26)
                            )
                            Text(
                                text = if (publication.isEdited) "${publication.date} · Изменено" else publication.date,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Normal,
                                color = Color(0xFF84736B)
                            )
                        }
                    }

                    if (publication.statusText != null) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFFFFF0E5))
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = publication.statusText,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFFA54E32)
                            )
                        }
                    }
                }

                // Body text
                Text(
                    text = publication.text,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Normal,
                    color = Color(0xFF352A26),
                    lineHeight = 21.75.sp
                )

                // Footer with top divider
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
                                    .background(if (publication.isLiked) Color(0xFFFFE8DA) else Color(0xFFFFF0E5))
                                    .clickable { onLikeClick() }
                                    .padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    painter = painterResource(id = R.drawable.feed_like),
                                    contentDescription = "Нравится",
                                    tint = if (publication.isLiked) Color(0xFFDE6B3B) else Color(0xFFA54E32),
                                    modifier = Modifier.size(17.dp)
                                )
                                Text(
                                    text = publication.likesCount.toString(),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Normal,
                                    color = Color(0xFFA54E32)
                                )
                            }

                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(100.dp))
                                    .clickable { onDislikeClick() }
                                    .padding(horizontal = 4.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    painter = painterResource(id = R.drawable.feed_dislike),
                                    contentDescription = "Не нравится",
                                    tint = Color(0xFF84736B),
                                    modifier = Modifier.size(17.dp)
                                )
                                Text(
                                    text = publication.dislikesCount.toString(),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Normal,
                                    color = Color(0xFF84736B)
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

@Preview(name = "Publication Card - Feed", showBackground = true)
@Composable
private fun Preview_PublicationCard_Feed() {
    ShelfTheme {
        Box(modifier = Modifier.background(Color(0xFFFFF9F5)).padding(16.dp)) {
            PublicationCard(
                publication = PublicationItem(
                    id = "1",
                    authorName = "Анна Смирнова",
                    date = "Сегодня в 14:20",
                    text = "Всем привет! Завершила чтение нового романа «Пиранези». Потрясающая атмосфера бесконечных залов!",
                    likesCount = 24,
                    dislikesCount = 0,
                    commentsCount = 5,
                    isLiked = true
                ),
                communityTitle = "Мир книгоманов",
                communityIsPrivate = false
            )
        }
    }
}

@Preview(name = "Publication Card - My Proposal", showBackground = true)
@Composable
private fun Preview_PublicationCard_MyProposal() {
    ShelfTheme {
        Box(modifier = Modifier.background(Color(0xFFFFF9F5)).padding(16.dp)) {
            PublicationCard(
                publication = PublicationItem(
                    id = "mp1",
                    authorName = "Илья Соколов",
                    date = "Сегодня в 10:15",
                    text = "Подборка малоизвестных детективов с неожиданной развязкой — делюсь впечатлениями.",
                    statusText = "На модерации",
                    likesCount = 0,
                    commentsCount = 0
                ),
                communityTitle = "Мир книгоманов",
                communityIsPrivate = false
            )
        }
    }
}

@Preview(name = "Publication Card - Moderation", showBackground = true)
@Composable
private fun Preview_PublicationCard_Moderation() {
    ShelfTheme {
        Box(modifier = Modifier.background(Color(0xFFFFF9F5)).padding(16.dp)) {
            PublicationCard(
                publication = PublicationItem(
                    id = "prop1",
                    authorName = "Иван Соколов",
                    date = "Сегодня в 11:30",
                    text = "Предлагаю обсудить экранизации классических романов последних пяти лет.",
                    statusText = "На проверке"
                ),
                onApproveClick = {},
                onRejectClick = {}
            )
        }
    }
}
