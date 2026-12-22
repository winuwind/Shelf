package ru.shelf.client.android.ui.screens.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import ru.shelf.client.android.R
import ru.shelf.client.android.ui.theme.ShelfTheme
import ru.shelf.client.android.ui.viewModels.ProfileSettingsViewModel
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import coil.compose.AsyncImage
import ru.shelf.client.android.ui.components.BannerType
import ru.shelf.client.android.ui.components.FloatingNotificationBannerHost

@Composable
fun ProfileSettingsScreen(
    onBackClick: () -> Unit = {},
    onEditBannerClick: () -> Unit = {},
    onSaveClick: () -> Unit = {},
    onExit: () -> Unit = {},
    viewModel: ProfileSettingsViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    var bannerUri by remember { mutableStateOf<Uri?>(null) }

    val bannerPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            bannerUri = uri
        }
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFFFFF9F5))
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(top = 12.dp, bottom = 20.dp)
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
                    text = "Профиль",
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF352A26)
                )
            }

            Text(
                text = "Баннер",
                color = Color(0xFF352A26),
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(100.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFFF4D5C5)),
                contentAlignment = Alignment.BottomEnd
            ) {
                if (bannerUri != null) {
                    AsyncImage(
                        model = bannerUri,
                        contentDescription = "Баннер профиля",
                        modifier = Modifier.matchParentSize(),
                        contentScale = androidx.compose.ui.layout.ContentScale.Crop
                    )
                }

                Icon(
                    painter = painterResource(R.drawable.settings_edit_banner),
                    contentDescription = "Изменить баннер",
                    tint = Color.Unspecified,
                    modifier = Modifier
                        .padding(10.dp)
                        .size(40.dp)
                        .clip(CircleShape)
                        .clickable {
                            bannerPicker.launch("image/*")
                        }
                )
            }

            Text(
                text = "Информация о вас",
                color = Color(0xFF352A26),
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 14.dp)
            )

            OutlinedTextField(
                value = uiState.displayName,
                onValueChange = viewModel::onDisplayNameChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                placeholder = {
                    Text(text = "Имя пользователя")
                },
                shape = RoundedCornerShape(12.dp),
                colors = profileFieldColors()
            )

            OutlinedTextField(
                value = uiState.about,
                onValueChange = viewModel::onAboutChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                placeholder = {
                    Text(text = "Расскажите о себе")
                },
                minLines = 2,
                shape = RoundedCornerShape(12.dp),
                colors = profileFieldColors()
            )

            Spacer(modifier = Modifier.height(14.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.White)
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Text(
                    text = "Приватность",
                    color = Color(0xFFB64D27),
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )

                PrivacyChoice(
                    label = "Профиль целиком",
                    value = uiState.profilePrivacy,
                    onChange = viewModel::onProfilePrivacyChange
                )

                HorizontalDivider(color = Color(0xFFF0E6DF))

                PrivacyChoice(
                    label = "Описание пользователя",
                    value = uiState.descriptionPrivacy,
                    onChange = viewModel::onDescriptionPrivacyChange
                )

                HorizontalDivider(color = Color(0xFFF0E6DF))

                PrivacyChoice(
                    label = "Друзья",
                    value = uiState.friendsPrivacy,
                    onChange = viewModel::onFriendsPrivacyChange
                )

                HorizontalDivider(color = Color(0xFFF0E6DF))

                PrivacyChoice(
                    label = "Сообщества",
                    value = uiState.communitiesPrivacy,
                    onChange = viewModel::onCommunitiesPrivacyChange
                )
            }

            Button(
                onClick = {
                    viewModel.saveProfile {
                        onSaveClick()
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 14.dp)
                    .height(48.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFB64D27)
                ),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text(
                    text = "Сохранить",
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 28.dp, bottom = 20.dp)
                    .clickable { onExit() },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    painter = painterResource(R.drawable.exit),
                    contentDescription = "Выход",
                    tint = Color.Unspecified,
                    modifier = Modifier.size(20.dp)
                )

                Spacer(modifier = Modifier.width(10.dp))

                Text(
                    text = "Выход",
                    color = Color(0xFFDC2626),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
        if (uiState.errorMessage != null) {
            FloatingNotificationBannerHost(
                message = uiState.errorMessage,
                typeError = BannerType.Failed
            )
        }
    }
}

@Composable
private fun profileFieldColors() =
    OutlinedTextFieldDefaults.colors(
        focusedBorderColor = Color(0xFFF5C4A8),
        unfocusedBorderColor = Color(0xFFF5C4A8),
        focusedContainerColor = Color(0xFFFFF8F4),
        unfocusedContainerColor = Color(0xFFFFF8F4)
    )

@Composable
private fun PrivacyChoice(
    label: String,
    value: String,
    onChange: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 7.dp)
            .clickable { expanded = true }
            .padding(horizontal = 12.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            modifier = Modifier.weight(1f),
            color = Color(0xFF352A26),
            fontSize = 13.sp
        )

        Text(
            text = value,
            color = Color(0xFFB64D27),
            fontSize = 13.sp
        )

        Icon(
            painterResource(
                if (expanded) R.drawable.up_arrow
                else R.drawable.down_arrow
            ),
            null,
            tint = Color.Unspecified,
            modifier = Modifier.padding(start = 5.dp)
        )

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            listOf("Все", "Только друзья", "Только я").forEach { option ->
                DropdownMenuItem(
                    text = { Text(option) },
                    onClick = {
                        onChange(option)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun ProfileSettingsScreenPreview() {
    ShelfTheme {
        ProfileSettingsScreen()
    }
}