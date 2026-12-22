package ru.shelf.client.android.network

import android.content.Context
import android.content.SharedPreferences

object TokenManager {
    private const val PREFS_NAME = "shelf_auth_prefs"
    private const val KEY_ACCESS_TOKEN = "access_token"
    private const val KEY_REFRESH_TOKEN = "refresh_token"
    private const val KEY_SAVED_IDENTIFIER = "saved_identifier"
    private const val KEY_SAVED_PASSWORD = "saved_password"
    private const val KEY_REMEMBER_ME = "remember_me"

    private var prefs: SharedPreferences? = null

    fun init(context: Context) {
        if (prefs == null) {
            prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            _accessToken = prefs?.getString(KEY_ACCESS_TOKEN, null)
            _refreshToken = prefs?.getString(KEY_REFRESH_TOKEN, null)
        }
    }

    private var _accessToken: String? = null
    var accessToken: String?
        get() = _accessToken
        set(value) {
            _accessToken = value
            prefs?.edit()?.putString(KEY_ACCESS_TOKEN, value)?.apply()
        }

    private var _refreshToken: String? = null
    var refreshToken: String?
        get() = _refreshToken
        set(value) {
            _refreshToken = value
            prefs?.edit()?.putString(KEY_REFRESH_TOKEN, value)?.apply()
        }

    var savedIdentifier: String?
        get() = prefs?.getString(KEY_SAVED_IDENTIFIER, null)
        set(value) {
            prefs?.edit()?.putString(KEY_SAVED_IDENTIFIER, value)?.apply()
        }

    var savedPassword: String?
        get() = prefs?.getString(KEY_SAVED_PASSWORD, null)
        set(value) {
            prefs?.edit()?.putString(KEY_SAVED_PASSWORD, value)?.apply()
        }

    var rememberMe: Boolean
        get() = prefs?.getBoolean(KEY_REMEMBER_ME, false) ?: false
        set(value) {
            prefs?.edit()?.putBoolean(KEY_REMEMBER_ME, value)?.apply()
        }

    fun saveCredentials(identifier: String, password: String) {
        rememberMe = true
        savedIdentifier = identifier
        savedPassword = password
    }

    fun clearCredentials() {
        rememberMe = false
        savedIdentifier = null
        savedPassword = null
        prefs?.edit()
            ?.remove(KEY_SAVED_IDENTIFIER)
            ?.remove(KEY_SAVED_PASSWORD)
            ?.remove(KEY_REMEMBER_ME)
            ?.apply()
    }

    val authHeader: String?
        get() = accessToken?.let { if (it.startsWith("Bearer ")) it else "Bearer $it" }

    val hasSavedSession: Boolean
        get() = !accessToken.isNullOrBlank() || rememberMe

    fun clear() {
        _accessToken = null
        _refreshToken = null
        clearCredentials()
        prefs?.edit()
            ?.remove(KEY_ACCESS_TOKEN)
            ?.remove(KEY_REFRESH_TOKEN)
            ?.apply()
    }
}
