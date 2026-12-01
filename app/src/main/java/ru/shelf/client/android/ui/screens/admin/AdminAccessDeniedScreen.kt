package ru.shelf.client.android.ui.screens.admin

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.shelf.client.android.ui.theme.ShelfTheme

@Composable
fun AdminAccessDeniedScreen(
    onNavigateHome: () -> Unit = {}
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFFFF9F5))
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "Доступ ограничен",
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF352A26)
            )

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "У вас нет прав администратора для просмотра этой страницы",
                fontSize = 15.sp,
                color = Color(0xFF84736B),
                textAlign = TextAlign.Center,
                lineHeight = 20.sp
            )

            Spacer(modifier = Modifier.height(24.dp))

            Button(
                onClick = onNavigateHome,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFA6541F)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text(
                    text = "На главную",
                    fontSize = 15.sp,
                    color = Color.White
                )
            }
        }
    }
}

@Preview(name = "Admin Access Denied Screen", showBackground = true)
@Composable
fun Preview_AdminAccessDeniedScreen() {
    ShelfTheme {
        AdminAccessDeniedScreen()
    }
}
