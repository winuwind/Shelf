package ru.shelf.client.android.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import kotlinx.coroutines.delay
import ru.shelf.client.android.R
import ru.shelf.client.android.ui.theme.ShelfTheme
import kotlin.time.Duration.Companion.seconds

enum class BannerErrorType(val message: String) {
    SEND_REQUEST_FAILED("Не удалось отправить заявку. Попробуйте позже"),
    ACCEPT_REQUEST_FAILED("Не удалось принять заявку. Попробуйте позже"),
    CANCEL_REQUEST_FAILED("Не удалось отменить заявку"),
    REQUEST_EXPIRED("Заявка больше не актуальна"),
    DECLINE_REQUEST_FAILED("Не удалось отклонить заявку. Попробуйте позже"),
    REMOVE_FRIEND_FAILED("Не удалось удалить пользователя из друзей"),
    MESSAGING_BLOCKED("Обмен сообщениями недоступен из-за блокировки")
}

enum class BannerType {
    Success,
    Failed,
    Blocked,
}

@Composable
fun NotificationBanner(
    message: String,
    typeError: BannerType = BannerType.Failed,
    showLeadingIcon: Boolean = true
) {
    val containerColor = when (typeError) {
        BannerType.Success -> Color(0xFFEDF4EA)
        BannerType.Failed -> Color(0xFFFFF0EB)
        BannerType.Blocked -> Color(0xFFFFE8DA)
    }
    val borderColor = when (typeError) {
        BannerType.Success -> Color(0xFFD6E3D0)
        BannerType.Failed -> Color(0xFFEBC5B9)
        BannerType.Blocked -> Color(0xFFFFE8DA)
    }
    val textColor = when (typeError) {
        BannerType.Success -> Color(0xFF487154)
        BannerType.Failed -> Color(0xFFB44736)
        BannerType.Blocked -> Color(0xFFA54E32)
    }

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = BorderStroke(1.dp, color = borderColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (showLeadingIcon && typeError == BannerType.Success) {
                Icon(
                    painter = painterResource(id = R.drawable.check),
                    contentDescription = null,
                    tint = Color(0xFF487154),
                    modifier = Modifier.size(18.dp)
                )
            } else if (showLeadingIcon && typeError == BannerType.Blocked) {
                Icon(
                    painter = painterResource(id = R.drawable.collection_access_settings),
                    contentDescription = null,
                    tint = Color.Unspecified,
                    modifier = Modifier.size(18.dp)
                )
            }

            Text(
                text = message,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = textColor,
                lineHeight = 20.sp
            )
        }
    }
}

@Composable
internal fun ReactionSaveError() {
    NotificationBanner(
        message = "Не удалось сохранить реакцию. Попробуйте позже",
        showLeadingIcon = false
    )
}

@Composable
fun FloatingNotificationBannerHost(
    modifier: Modifier = Modifier,
    message: String?,
    typeError: BannerType = BannerType.Failed,
    bannerKey: Any? = message,
    onDismiss: () -> Unit = {}
) {
    var isVisible by remember(message, bannerKey) { mutableStateOf(message != null) }
    var lastMessage by remember { mutableStateOf(message) }
    var lastType by remember { mutableStateOf(typeError) }

    if (message != null) {
        lastMessage = message
        lastType = typeError
    }

    LaunchedEffect(message, bannerKey) {
        if (message != null) {
            isVisible = true
            delay(5.seconds)
            isVisible = false
            onDismiss()
        } else {
            isVisible = false
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp)
            .zIndex(100f),
        contentAlignment = Alignment.TopCenter
    ) {
        AnimatedVisibility(
            visible = isVisible && lastMessage != null,
            enter = fadeIn() + slideInVertically(initialOffsetY = { -it }),
            exit = fadeOut() + slideOutVertically(targetOffsetY = { -it })
        ) {
            lastMessage?.let { msg ->
                NotificationBanner(
                    message = msg,
                    typeError = lastType
                )
            }
        }
    }
}

@Preview(name = "1. Ошибка отправки заявки", showBackground = true)
@Composable
fun Preview_Banner_SendFailed() {
    ShelfTheme {
        NotificationBanner(message = BannerErrorType.SEND_REQUEST_FAILED.message, typeError = BannerType.Failed)
    }
}

@Preview(name = "2. Ошибка принятия заявки", showBackground = true)
@Composable
fun Preview_Banner_AcceptFailed() {
    ShelfTheme {
        NotificationBanner(message = BannerErrorType.ACCEPT_REQUEST_FAILED.message, typeError = BannerType.Failed)
    }
}

@Preview(name = "3. Ошибка отмены заявки", showBackground = true)
@Composable
fun Preview_Banner_CancelFailed() {
    ShelfTheme {
        NotificationBanner(message = BannerErrorType.CANCEL_REQUEST_FAILED.message, typeError = BannerType.Failed)
    }
}

@Preview(name = "4. Заявка больше не актуальна", showBackground = true)
@Composable
fun Preview_Banner_Expired() {
    ShelfTheme {
        NotificationBanner(message = BannerErrorType.REQUEST_EXPIRED.message, typeError = BannerType.Failed)
    }
}

@Preview(name = "5. Ошибка удаления из друзей", showBackground = true)
@Composable
fun Preview_Banner_RemoveFailed() {
    ShelfTheme {
        NotificationBanner(message = BannerErrorType.REMOVE_FRIEND_FAILED.message, typeError = BannerType.Failed)
    }
}

@Preview(name = "6. Ошибка отклонения заявки", showBackground = true)
@Composable
fun Preview_Banner_DeclineFailed() {
    ShelfTheme {
        NotificationBanner(message = BannerErrorType.DECLINE_REQUEST_FAILED.message, typeError = BannerType.Failed)
    }
}

@Preview(name = "7. Ошибка отправления сообщения", showBackground = true)
@Composable
fun Preview_Banner_SendMessageFailed() {
    ShelfTheme {
        NotificationBanner(message = BannerErrorType.MESSAGING_BLOCKED.message, typeError = BannerType.Blocked)
    }
}

@Preview(name = "8. Успех", showBackground = true)
@Composable
fun Preview_Banner_Success() {
    ShelfTheme {
        NotificationBanner(message = "Успех", typeError = BannerType.Success)
    }
}
