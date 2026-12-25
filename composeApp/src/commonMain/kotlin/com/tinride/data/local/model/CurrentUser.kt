package com.tinride.data.local.model

import com.tinride.core.auth.TokenStore
import com.tinride.core.util.AppVault
import com.tinride.shared.data.local.model.User
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.json.Json
import org.koin.core.annotation.Single

/** The signed-in user and their tokens, kept in the encrypted vault. */
@Single
class CurrentUser(private val appVault: AppVault) : TokenStore {

    private val json = Json { ignoreUnknownKeys = true }

    private val _user = MutableStateFlow(readUser())
    val user: StateFlow<User> = _user.asStateFlow()

    // refreshToken is null when the server didn't send one; the stored one is kept
    fun saveToken(accessToken: String, refreshToken: String? = null) {
        vault().set(ACCESS_TOKEN, accessToken)
        if (!refreshToken.isNullOrEmpty()) vault().set(REFRESH_TOKEN, refreshToken)
        vault().set(IS_LOGIN, true)
    }

    fun getAccessToken() = vault().string(ACCESS_TOKEN) ?: ""
    fun getRefreshToken() = vault().string(REFRESH_TOKEN) ?: ""

    // TokenStore (TokenManager): tokens straight from the vault on every request, so a new login is used at once
    override fun accessToken() = getAccessToken()
    override fun refreshToken() = getRefreshToken()
    override fun saveAccessToken(token: String) {
        vault().set(ACCESS_TOKEN, token)
    }

    fun isLogin() = vault().bool(IS_LOGIN) ?: false

    // Stable per install: the backend tells "same device, new token" from "another device" by it
    fun getDeviceID() = vault().string(DEVICE_ID)
    fun saveDeviceID(deviceID: String) {
        vault().set(DEVICE_ID, deviceID)
    }

    fun saveUserInfo(user: User) {
        vault().set(USER_INFO, json.encodeToString(user))
        _user.value = user
    }

    fun getUserInfo(): User = _user.value

    // The device id belongs to the install, not the account, so it's kept
    fun clearSession() {
        listOf(ACCESS_TOKEN, REFRESH_TOKEN, IS_LOGIN, USER_INFO).forEach { vault().deleteObject(it) }
        _user.value = User()
    }

    private fun readUser(): User = try {
        vault().string(USER_INFO)?.takeIf { it.isNotEmpty() }?.let { json.decodeFromString<User>(it) } ?: User()
    } catch (e: Exception) {
        User()
    }

    private fun vault() = appVault.vault()

    private companion object {
        const val ACCESS_TOKEN = "access_token"
        const val REFRESH_TOKEN = "refresh_token"
        const val DEVICE_ID = "device_id"
        const val IS_LOGIN = "is_login"
        const val USER_INFO = "user_info"
    }
}
