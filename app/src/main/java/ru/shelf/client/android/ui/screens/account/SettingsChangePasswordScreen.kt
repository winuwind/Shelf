package ru.shelf.client.android.ui.screens.account

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.*
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import ru.shelf.client.android.R
import ru.shelf.client.android.ui.components.BannerType
import ru.shelf.client.android.ui.components.FloatingNotificationBannerHost
import ru.shelf.client.android.ui.theme.ShelfTheme
import ru.shelf.client.android.ui.viewModels.SettingsChangePasswordUiState
import ru.shelf.client.android.ui.viewModels.SettingsChangePasswordViewModel


@Composable
fun SettingsChangePasswordScreen(
    onBackClick: () -> Unit = {},
    onPasswordChanged: () -> Unit
) {
    val viewModel: SettingsChangePasswordViewModel = viewModel()
    val uiState by viewModel.uiState.collectAsState()

    SettingsChangePasswordContent(
        uiState = uiState,
        onBackClick = onBackClick,
        onCurrentPasswordChange = viewModel::onCurrentPasswordChange,
        onNewPasswordChange = viewModel::onNewPasswordChange,
        onConfirmNewPasswordChange = viewModel::onConfirmNewPasswordChange,
        onSaveClick = {
            viewModel.validateAndGetPasswords { currentPassword, newPassword ->
                onPasswordChanged()
            }
        }
    )
}

@Composable
private fun SettingsChangePasswordContent(
    uiState: SettingsChangePasswordUiState,
    onBackClick: () -> Unit,
    onCurrentPasswordChange: (String) -> Unit,
    onNewPasswordChange: (String) -> Unit,
    onConfirmNewPasswordChange: (String) -> Unit,
    onSaveClick: () -> Unit
) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFFFFF9F5))
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp, bottom = 24.dp),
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
                        painter = painterResource(
                            id = R.drawable.back_arrow_to_certain_screen
                        ),
                        contentDescription = "Назад",
                        tint = Color.Unspecified
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Text(
                    text = "Изменение пароля",
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF352A26),
                    modifier = Modifier.weight(1f)
                )
            }

            PasswordFormField(
                label = "Текущий пароль",
                value = uiState.currentPassword,
                onValueChange = onCurrentPasswordChange,
                placeholder = "Введите текущий пароль",
                isPassword = true
            )

            Spacer(modifier = Modifier.height(16.dp))

            PasswordFormField(
                label = "Новый пароль",
                value = uiState.newPassword,
                onValueChange = onNewPasswordChange,
                placeholder = "Введите новый пароль",
                isPassword = true
            )

            Spacer(modifier = Modifier.height(16.dp))

            PasswordFormField(
                label = "Подтверждение нового пароля",
                value = uiState.confirmNewPassword,
                onValueChange = onConfirmNewPasswordChange,
                placeholder = "Повторите новый пароль",
                isPassword = true,
                imeAction = ImeAction.Done
            )

            if (uiState.newPassword.isNotEmpty() &&
                uiState.confirmNewPassword.isNotEmpty() &&
                uiState.newPassword != uiState.confirmNewPassword
            ) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Пароли не совпадают",
                    color = Color(0xFFB64D27),
                    fontSize = 13.sp
                )
            }

            Spacer(modifier = Modifier.height(28.dp))

            Button(
                onClick = onSaveClick,
                enabled = uiState.canSave,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFA6541F)
                ),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    text = "Изменить пароль",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
        }

        uiState.errorMessage?.let { message ->
            FloatingNotificationBannerHost(
                message = message,
                typeError = BannerType.Failed
                )
        }
    }
}

@Composable
fun PasswordFormField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    isPassword: Boolean = false,
    keyboardType: KeyboardType = KeyboardType.Text,
    imeAction: ImeAction = ImeAction.Next
) {
    var isVisible by remember { mutableStateOf(false) }

    val inputTextStyle = TextStyle(
        fontSize = 16.sp,
        fontWeight = FontWeight.Medium,
        color = Color(0xFF3D2B1F)
    )

    val passwordToggle: (@Composable () -> Unit)? = if (isPassword) {
        {
            IconButton(onClick = { isVisible = !isVisible }) {
                Icon(
                    painter = painterResource(
                        if (isVisible) R.drawable.show_password else R.drawable.hide_password_or_message
                    ),
                    contentDescription = null,
                    tint = Color.Unspecified
                )
            }
        }
    } else {
        null
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = buildAnnotatedString {
                append("$label ")
                withStyle(SpanStyle(color = Color(0xFFB64D27))) { append("*") }
            },
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = Color(0xFF3D2B1F)
        )
        Spacer(modifier = Modifier.height(6.dp))
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = { Text(placeholder, color = Color(0xFFC49880)) },
            textStyle = inputTextStyle,
            trailingIcon = passwordToggle,
            visualTransformation = if (isPassword && !isVisible) {
                PasswordVisualTransformation(mask = '●')
            } else {
                VisualTransformation.None
            },
            keyboardOptions = KeyboardOptions(
                keyboardType = if (isPassword) KeyboardType.Password else keyboardType,
                imeAction = imeAction
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Color(0xFFF5C4A8),
                unfocusedBorderColor = Color(0xFFF5C4A8),
                focusedContainerColor = Color(0xFFFFF8F4),
                unfocusedContainerColor = Color(0xFFFFF8F4),
                focusedTextColor = Color(0xFF3D2B1F),
                unfocusedTextColor = Color(0xFF3D2B1F)
            ),
            singleLine = true
        )
    }
}

@Preview(name = "Изменение пароля", showBackground = true)
@Composable
fun SettingsChangePasswordScreenPreview() {
    ShelfTheme {
        SettingsChangePasswordContent(
            uiState = SettingsChangePasswordUiState(),
            onBackClick = {},
            onCurrentPasswordChange = {},
            onNewPasswordChange = {},
            onConfirmNewPasswordChange = {},
            onSaveClick = {}
        )
    }
}