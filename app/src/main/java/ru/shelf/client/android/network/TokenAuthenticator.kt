package ru.shelf.client.android.network

import kotlinx.coroutines.runBlocking
import okhttp3.Authenticator
import okhttp3.Request
import okhttp3.Response
import okhttp3.Route
import ru.shelf.client.android.data.UserSessionManager
import ru.shelf.client.android.network.user.LoginRequestDto
import ru.shelf.client.android.network.user.RefreshRequestDto

/**
 * Автоматический обработчик HTTP 401 Unauthorized в OkHttp.
 * При истёкшем access_token автоматически ротирует токены через refresh_token,
 * либо выполняет повторный вход по сохранённым учетным данным ("Запомнить меня").
 */
class TokenAuthenticator : Authenticator {

    @Synchronized
    override fun authenticate(route: Route?, response: Response): Request? {
        val requestUrl = response.request.url.toString()
        if (requestUrl.contains("auth/login") || requestUrl.contains("auth/refresh")) {
            return null
        }

        val requestToken = response.request.header("Authorization")
        val currentAuthHeader = TokenManager.authHeader
        if (requestToken != null && currentAuthHeader != null && requestToken != currentAuthHeader) {
            return response.request.newBuilder()
                .header("Authorization", currentAuthHeader)
                .build()
        }

        return runBlocking {
            // 1. Пробуем обновить токен через refresh_token
            val refreshToken = TokenManager.refreshToken
            if (!refreshToken.isNullOrBlank()) {
                try {
                    val refreshRes = NetworkClient.userServiceApi.refreshTokens(
                        RefreshRequestDto(refreshToken)
                    )
                    if (refreshRes.isSuccessful && refreshRes.body() != null) {
                        val body = refreshRes.body()!!
                        TokenManager.accessToken = body.accessToken
                        TokenManager.refreshToken = body.refreshToken
                        val newAuthHeader = TokenManager.authHeader ?: ""

                        return@runBlocking response.request.newBuilder()
                            .header("Authorization", newAuthHeader)
                            .build()
                    }
                } catch (e: Exception) {
                    // Refresh failed
                }
            }

            // 2. Если refresh не удался, но активна галочка "Запомнить меня", пробуем войти по логину и паролю
            val savedId = TokenManager.savedIdentifier
            val savedPass = TokenManager.savedPassword
            if (TokenManager.rememberMe && !savedId.isNullOrBlank() && !savedPass.isNullOrBlank()) {
                try {
                    val loginRes = NetworkClient.userServiceApi.login(
                        LoginRequestDto(identifier = savedId, password = savedPass)
                    )
                    if (loginRes.isSuccessful && loginRes.body() != null) {
                        val body = loginRes.body()!!
                        TokenManager.accessToken = body.accessToken
                        TokenManager.refreshToken = body.refreshToken
                        UserSessionManager.updateFromOwnProfile(body.user)

                        val newAuthHeader = TokenManager.authHeader ?: ""
                        return@runBlocking response.request.newBuilder()
                            .header("Authorization", newAuthHeader)
                            .build()
                    }
                } catch (e: Exception) {
                    // Login failed
                }
            }

            // 3. Если ни обновить токен, ни перезайти по учетным данным не удалось — разлогиниваем пользователя
            UserSessionManager.logout()
            null
        }
    }
}
