package ru.shelf.client.android.network

object TokenManager {
    var accessToken: String? = null
    var refreshToken: String? = null

    val authHeader: String?
        get() = accessToken?.let { if (it.startsWith("Bearer ")) it else "Bearer $it" }

    fun clear() {
        accessToken = null
        refreshToken = null
    }
}
