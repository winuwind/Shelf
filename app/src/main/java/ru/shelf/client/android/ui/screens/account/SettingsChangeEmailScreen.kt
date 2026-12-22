package ru.shelf.client.android.ui.screens.account

import androidx.compose.foundation.BorderStroke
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
import ru.shelf.client.android.R
import ru.shelf.client.android.ui.theme.ShelfTheme
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import ru.shelf.client.android.ui.components.BannerType
import ru.shelf.client.android.ui.components.FloatingNotificationBannerHost
import ru.shelf.client.android.ui.viewModels.SettingsChangeEmailViewModel

@Composable
fun ChangeEmailScreen(
    onBackClick: () -> Unit = {},
    onSuccess: () -> Unit,
    onCancelClick: () -> Unit = onBackClick
) {
    val viewModel: SettingsChangeEmailViewModel = viewModel()
    val uiState by viewModel.uiState.collectAsState()

    ChangeEmailContent(
        newEmail = uiState.newEmail,
        currentPassword = uiState.currentPassword,
        errorMessage = uiState.errorMessage,
        onNewEmailChange = viewModel::updateNewEmail,
        onCurrentPasswordChange = viewModel::updateCurrentPassword,
        onBackClick = onBackClick,
        onCancelClick = onCancelClick,
        onSaveClick = {
            viewModel.saveEmail { success ->
                if (success) onSuccess()
            }
        }
    )
}

@Composable
private fun ChangeEmailContent(
    newEmail: String,
    currentPassword: String,
    errorMessage: String? = null,
    onNewEmailChange: (String) -> Unit,
    onCurrentPasswordChange: (String) -> Unit,
    onBackClick: () -> Unit = {},
    onSaveClick: () -> Unit,
    onCancelClick: () -> Unit = onBackClick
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
                        painter = painterResource(id = R.drawable.back_arrow_to_certain_screen),
                        contentDescription = "Назад",
                        tint = Color.Unspecified
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = "Изменение адреса электронной почты",
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF352A26),
                    modifier = Modifier.weight(1f)
                )
            }

            EmailFormField(
                label = "Новый адрес электронной почты",
                value = newEmail,
                onValueChange = onNewEmailChange,
                placeholder = "Введите новый адрес",
                keyboardType = KeyboardType.Email
            )

            Spacer(modifier = Modifier.height(16.dp))

            EmailFormField(
                label = "Текущий пароль",
                value = currentPassword,
                onValueChange = onCurrentPasswordChange,
                placeholder = "Введите текущий пароль",
                isPassword = true,
                imeAction = ImeAction.Done
            )

            Spacer(modifier = Modifier.height(28.dp))

            Button(
                onClick = onSaveClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFA6541F)),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    text = "Сохранить",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedButton(
                onClick = onCancelClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                colors = ButtonDefaults.outlinedButtonColors(containerColor = Color(0xFFFFF8F4)),
                border = BorderStroke(1.dp, Color(0xFFF5C4A8)),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    text = "Отмена",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFFA6541F)
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
        if(errorMessage != null){
            FloatingNotificationBannerHost(
                message = errorMessage,
                typeError = BannerType.Failed
            )
        }
    }
}

@Composable
fun EmailFormField(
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

@Preview(name = "Изменение адреса электронной почты", showBackground = true)
@Composable
fun ChangeEmailScreenPreview() {
    ShelfTheme {
        ChangeEmailContent(
            newEmail = "",
            currentPassword = "",
            onNewEmailChange = {},
            onCurrentPasswordChange = {},
            onSaveClick = {}
        )
    }
}