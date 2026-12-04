package ru.shelf.client.android.ui.screens.account

import androidx.annotation.DrawableRes
import androidx.compose.runtime.*
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.window.Dialog
import androidx.compose.material3.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.shelf.client.android.R
import ru.shelf.client.android.data.*
import ru.shelf.client.android.ui.theme.ShelfTheme
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import ru.shelf.client.android.ui.viewModels.SecuritySettingsViewModel

private enum class SessionDialog {
    NONE,
    END_SESSION,
    END_ALL_SESSIONS,
    END_SESSION_ERROR,
    END_ALL_SESSIONS_ERROR
}

@Composable
fun SecuritySettingsScreen(
    onBackClick: () -> Unit = {},
    onChangeEmailClick: () -> Unit = {},
    onChangePasswordClick: () -> Unit = {},
    onBlockedUsersClick: () -> Unit = {}
) {
    val viewModel: SecuritySettingsViewModel = viewModel()
    val uiState by viewModel.uiState.collectAsState()

    SecuritySettingsContent(
        email = uiState.email,
        isEmailVerified = uiState.isEmailVerified,
        pendingEmail = uiState.pendingEmail,
        sessions = uiState.sessions,
        onBackClick = onBackClick,
        onChangeEmailClick = onChangeEmailClick,
        onChangePasswordClick = onChangePasswordClick,
        onBlockedUsersClick = onBlockedUsersClick,
        onEndSessionsClick = { result ->
            viewModel.endAllSessions(result)
        },
        onEndSession = { session, result ->
            viewModel.endSession(session, result)
        },
        onResendConfirmation = {
            viewModel.resendConfirmation()
        },
        onCancelEmailChange = {
            viewModel.cancelEmailChange()
        }
    )
}

@Composable
private fun SecuritySettingsContent(
    email: String,
    isEmailVerified: Boolean = true,
    pendingEmail: String? = null,
    sessions: List<UserSession>,
    onBackClick: () -> Unit = {},
    onChangeEmailClick: () -> Unit = {},
    onChangePasswordClick: () -> Unit = {},
    onEndSessionsClick: ((Boolean) -> Unit) -> Unit,
    onEndSession: (UserSession, (Boolean) -> Unit) -> Unit,
    onBlockedUsersClick: () -> Unit = {},
    onResendConfirmation: () -> Unit = {},
    onCancelEmailChange: () -> Unit = {}
) {
    var sessionDialog by remember {
        mutableStateOf(SessionDialog.NONE)
    }

    var selectedSession by remember {
        mutableStateOf<UserSession?>(null)
    }
    Column(
        modifier = Modifier.
        fillMaxSize().
        background(Color(0xFFFFF9F5)).
        verticalScroll(rememberScrollState()).
        padding(horizontal = 20.dp)
    ) {
        Row(
            modifier = Modifier.padding(top = 12.dp, bottom = 20.dp),
            verticalAlignment = Alignment.CenterVertically
            ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFFFE8DA))
                    .clickable(onClick = onBackClick),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painterResource(R.drawable.back_arrow_to_certain_screen),
                    null,
                    tint = Color.Unspecified
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = "Безопасность",
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF352A26)
            )
        }

        Text(
            text = "Безопасность",
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFFB64D27)
        )

        Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.White)
                    .padding(14.dp)
                ) {
            SecurityCard(
                "Пароль",
                "••••••••••",
                "Изменить пароль",
                R.drawable.settings_password_security,
                onChangePasswordClick
            )
            HorizontalDivider(color = Color(0xFFF0E6DF))
            SecurityCard(
                "Почта для входа",
                email,
                "Изменить почту",
                R.drawable.settings_email_security,
                onChangeEmailClick
            )

            if (!isEmailVerified || pendingEmail != null) {
                Column(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (pendingEmail != null) {
                            "Ожидает подтверждения: $pendingEmail"
                        } else {
                            "Почта не подтверждена"
                        },
                        color = Color(0xFFB64D27),
                        fontSize = 13.sp
                    )

                    Button(
                        onClick = onResendConfirmation,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFFFE8DA)
                        )
                    ) {
                        Text(
                            "Отправить письмо повторно",
                            color = Color(0xFFB64D27)
                        )
                    }

                    Text(
                        text = "Отменить изменение",
                        modifier = Modifier
                            .clickable(onClick = onCancelEmailChange)
                            .align(Alignment.CenterHorizontally)
                            .padding(top = 10.dp),
                        color = Color(0xFFB64D27)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))
        Text(
            text = "Заблокированные пользователи",
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFFB64D27)
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(Color.White)
                .padding(14.dp)
        ) {
            BlockedUsers(
                "Управление списком блокировок",
                R.drawable.settings_blocked_users,
                onBlockedUsersClick
            )
        }
        Spacer(modifier = Modifier.height(18.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Активные сессии",
                modifier = Modifier.weight(1f),
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFFB64D27)
            )

            Text(
                text = sessions.size.toString(),
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFFB64D27)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(Color.White)
                .padding(14.dp)
        ) {
            sessions.forEachIndexed { index, session ->
                SessionRow(
                    session = session,
                    onEndSessionClick = {
                        selectedSession = session
                        sessionDialog = SessionDialog.END_SESSION
                    }
                )

                if (index != sessions.lastIndex) {
                    HorizontalDivider(
                        color = Color(0xFFF0E6DF)
                    )
                }
            }

            Spacer(modifier = Modifier.height(28.dp))

            Button(
                onClick = {
                    sessionDialog = SessionDialog.END_ALL_SESSIONS
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFA6541F)),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    text = "Завершить все сессии",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White
                )
            }
        }
    }
    when (sessionDialog) {

        SessionDialog.END_SESSION -> {
            selectedSession?.let { session ->
                EndSessionDialog(
                    session = session,
                    onConfirm = {
                        onEndSession(session) { success ->
                            sessionDialog = if (success) {
                                SessionDialog.NONE
                            } else {
                                SessionDialog.END_SESSION_ERROR
                            }
                        }
                    },
                    onDismiss = {
                        sessionDialog = SessionDialog.NONE
                    }
                )
            }
        }

        SessionDialog.END_ALL_SESSIONS -> {
            EndAllSessionsDialog(
                onConfirm = {
                    onEndSessionsClick { success ->
                        sessionDialog = if (success) {
                            SessionDialog.NONE
                        } else {
                            SessionDialog.END_ALL_SESSIONS_ERROR
                        }
                    }
                },
                onDismiss = {
                    sessionDialog = SessionDialog.NONE
                }
            )
        }

        SessionDialog.END_SESSION_ERROR -> {
            selectedSession?.let { session ->
                EndSessionErrorDialog(
                    session = session,
                    onRetry = {
                        onEndSession(session) { success ->
                            sessionDialog = if (success) {
                                SessionDialog.NONE
                            } else {
                                SessionDialog.END_SESSION_ERROR
                            }
                        }
                    },
                    onDismiss = {
                        sessionDialog = SessionDialog.NONE
                    }
                )
            }
        }

        SessionDialog.END_ALL_SESSIONS_ERROR -> {
            EndAllSessionsErrorDialog(
                onRetry = {
                    onEndSessionsClick { success ->
                        sessionDialog = if (success) {
                            SessionDialog.NONE
                        } else {
                            SessionDialog.END_ALL_SESSIONS_ERROR
                        }
                    }
                },
                onDismiss = {
                    sessionDialog = SessionDialog.NONE
                }
            )
        }

        SessionDialog.NONE -> Unit
    }
}

@Composable
fun EndSessionDialog(
    session: UserSession,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    SessionDialogCard(
        onDismiss = onDismiss
    ) {
        DialogIcon(isError = false)

        Text(
            text = "Завершить выбранную сессию?",
            color = Color(0xFF352A26),
            fontSize = 16.sp,
            fontWeight = FontWeight.Medium
        )

        Text(
            text = "Для доступа к аккаунту на этом устройстве потребуется войти снова.",
            color = Color(0xFF9C8173),
            fontSize = 12.sp,
            lineHeight = 17.sp
        )

        SessionInfo(session)

        DialogPrimaryButton(
            text = "Завершить",
            onClick = onConfirm
        )

        DialogSecondaryButton(
            text = "Отмена",
            onClick = onDismiss
        )
    }
}

@Composable
fun EndAllSessionsDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    SessionDialogCard(
        onDismiss = onDismiss
    ) {
        DialogIcon(isError = false)

        Text(
            text = "Завершить все активные сессии?",
            color = Color(0xFF352A26),
            fontSize = 16.sp,
            fontWeight = FontWeight.Medium
        )

        Text(
            text = "Вы выйдете из системы на всех устройствах.",
            color = Color(0xFF9C8173),
            fontSize = 12.sp,
            lineHeight = 17.sp
        )

        DialogPrimaryButton(
            text = "Завершить все сессии",
            onClick = onConfirm
        )

        DialogSecondaryButton(
            text = "Отмена",
            onClick = onDismiss
        )
    }
}

@Composable
fun EndSessionErrorDialog(
    session: UserSession,
    onRetry: () -> Unit,
    onDismiss: () -> Unit
) {
    SessionDialogCard(
        onDismiss = onDismiss
    ) {
        DialogIcon(isError = true)

        Text(
            text = "Не удалось завершить сессию. Попробуйте позже",
            color = Color(0xFF352A26),
            fontSize = 16.sp,
            fontWeight = FontWeight.Medium
        )

        Text(
            text = "Сессия по-прежнему активна. Вы можете вернуться к списку активных сессий.",
            color = Color(0xFF9C8173),
            fontSize = 12.sp,
            lineHeight = 17.sp
        )

        SessionInfo(session)

        DialogPrimaryButton(
            text = "Попробовать снова",
            onClick = onRetry
        )

        DialogSecondaryButton(
            text = "К активным сессиям",
            onClick = onDismiss
        )
    }
}

@Composable
fun EndAllSessionsErrorDialog(
    onRetry: () -> Unit,
    onDismiss: () -> Unit
) {
    SessionDialogCard(
        onDismiss = onDismiss
    ) {
        DialogIcon(isError = true)

        Text(
            text = "Не удалось завершить все сессии. Попробуйте позже",
            color = Color(0xFF352A26),
            fontSize = 16.sp,
            fontWeight = FontWeight.Medium
        )

        Text(
            text = "Не все сессии завершены. Проверьте список активных сессий.",
            color = Color(0xFF9C8173),
            fontSize = 12.sp,
            lineHeight = 17.sp
        )

        DialogPrimaryButton(
            text = "Попробовать снова",
            onClick = onRetry
        )

        DialogSecondaryButton(
            text = "К активным сессиям",
            onClick = onDismiss
        )
    }
}

@Composable
private fun SecurityCard(title: String, value: String, action: String,  icon: Int, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White)
            .padding(14.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                painter = painterResource(icon),
                contentDescription = null,
                tint = Color.Unspecified,
                modifier = Modifier.size(20.dp)
            )

            Text(
                text = title,
                color = Color(0xFF352A26),
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium
            )
        }
        Spacer(modifier = Modifier.height(7.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = value,
                modifier = Modifier
                    .weight(1f),
                color = Color(0xFF9C8173),
                fontSize = 14.sp
            )
            Text(
                text = action,
                modifier = Modifier
                    .clickable(onClick = onClick),
                color = Color(0xFFB64D27),
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )

        }
    }
}
@Composable
private fun SessionRow(session: UserSession, onEndSessionClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                painter = painterResource(
                    getDeviceIcon()
                ),
                contentDescription = null,
                tint = Color.Unspecified,
                modifier = Modifier.size(32.dp)
            )

            Spacer(modifier = Modifier.width(12.dp))

            Column(
                modifier = Modifier.weight(1f)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = session.deviceName,
                        color = Color(0xFF352A26),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    )

                    if (session.isCurrent) {
                        Spacer(modifier = Modifier.width(6.dp))

                        Text(
                            text = "Текущее",
                            color = Color(0xFFB64D27),
                            fontSize = 11.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(3.dp))

                Text(
                    text = session.system,
                    color = Color(0xFF9C8173),
                    fontSize = 12.sp
                )
            }

            if (!session.isCurrent) {
                Text(
                    text = "Завершить",
                    modifier = Modifier
                        .clickable(onClick = onEndSessionClick)
                        .padding(start = 8.dp),
                    color = Color(0xFFB64D27),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        Text(
            text = session.date,
            modifier = Modifier.padding(
                start = 44.dp,
                top = 4.dp
            ),
            color = Color(0xFF9C8173),
            fontSize = 12.sp
        )
    }
}
@Composable
private fun BlockedUsers(title: String, icon: Int, onBlockedClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onBlockedClick)
            .padding(vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            tint = Color.Unspecified,
            modifier = Modifier.size(28.dp)
        )

        Spacer(modifier = Modifier.width(10.dp))

        Text(
            text = title,
            modifier = Modifier.weight(1f),
            color = Color(0xFF352A26),
            fontSize = 14.sp
        )

        Icon(
            painter = painterResource(R.drawable.right_arrow),
            contentDescription = "Перейти к заблокированным пользователям",
            tint = Color.Unspecified,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun SessionDialogCard(
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 340.dp),
            shape = RoundedCornerShape(16.dp),
            color = Color.White
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                content = content
            )
        }
    }
}

@Composable
private fun DialogIcon(isError: Boolean) {
        Icon(
            painter = painterResource(
                if (isError) {
                    R.drawable.settings_ending_sessions_error
                }
                else {
                    R.drawable.settings_ending_sessions
                }
            ),
            contentDescription = null,
            tint = Color.Unspecified,
            modifier = Modifier.size(44.dp)
        )
}

@Composable
private fun SessionInfo(session: UserSession) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFFFFF8F4))
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painter = painterResource(getDeviceIcon()),
            contentDescription = null,
            tint = Color.Unspecified,
            modifier = Modifier.size(19.dp)
        )

        Spacer(modifier = Modifier.width(10.dp))

        Column {
            Text(
                text = "${session.deviceName} ${session.system}",
                color = Color(0xFF352A26),
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium
            )

            Text(
                text = session.date,
                color = Color(0xFF9C8173),
                fontSize = 10.sp
            )
        }
    }
}

@Composable
private fun DialogPrimaryButton(
    text: String,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(42.dp),
        shape = RoundedCornerShape(9.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color(0xFFB64D27),
            contentColor = Color.White
        ),
        contentPadding = PaddingValues(horizontal = 8.dp)
    ) {
        Text(
            text = text,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun DialogSecondaryButton(
    text: String,
    onClick: () -> Unit
) {
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(42.dp),
        shape = RoundedCornerShape(9.dp),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            Color(0xFFF0DED4)
        ),
        colors = ButtonDefaults.outlinedButtonColors(
            contentColor = Color(0xFF352A26)
        ),
        contentPadding = PaddingValues(horizontal = 8.dp)
    ) {
        Text(
            text = text,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

@DrawableRes
private fun getDeviceIcon(): Int {
    return R.drawable.settings_device_type_phone
}

@Preview(name = "1. Безопасность", showBackground = true)
@Composable
fun SecuritySettingsScreenPreview() {
    ShelfTheme {
        SecuritySettingsContent(
            email = mockUserMe.email,
            isEmailVerified = true,
            pendingEmail = null,
            sessions = mockSessions,
            onEndSessionsClick = { result ->
                result(false)
            },
            onEndSession = { _, result ->
                result(false)
            }
        )
    }
}

@Preview(name = "2. Безопасность - ожидание подтверждения почты", showBackground = true)
@Composable
fun Preview_Security_PendingEmail() {
    ShelfTheme {
        SecuritySettingsContent(
            email = mockUserMe.email,
            isEmailVerified = true,
            pendingEmail = "new.anna@example.com",
            sessions = mockSessions,
            onEndSessionsClick = { result -> result(true) },
            onEndSession = { _, result -> result(true) }
        )
    }
}

@Preview(name = "3. Безопасность - почта не подтверждена", showBackground = true)
@Composable
fun Preview_Security_EmailNotVerified() {
    ShelfTheme {
        SecuritySettingsContent(
            email = mockUserMe.email,
            isEmailVerified = false,
            pendingEmail = null,
            sessions = mockSessions,
            onEndSessionsClick = { result -> result(true) },
            onEndSession = { _, result -> result(true) }
        )
    }
}