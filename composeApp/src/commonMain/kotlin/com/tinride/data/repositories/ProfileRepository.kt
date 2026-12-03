package com.tinride.data.repositories

import com.tinride.core.di.HttpClientAuth
import com.tinride.core.util.networkErrorMessage
import com.tinride.data.local.model.CurrentUser
import com.tinride.shared.core.util.UIResponse
import com.tinride.shared.core.util.errorMessageOr
import com.tinride.shared.core.util.netWorkResponse
import com.tinride.shared.data.local.model.User
import io.ktor.client.HttpClient
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.http.isSuccess
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.koin.core.annotation.Single

/**
 * Saving the profile (design 29: name and buddy avatar). The phone number is the login, so it isn't changed here.
 *
 * API (docs/api/users.md): PUT /users/me {name, avatar} → User.
 */
@Single
class ProfileRepository(
    @HttpClientAuth private val httpClient: HttpClient,
    private val currentUser: CurrentUser,
) {
    private val _save = MutableStateFlow<UIResponse<Unit>>(UIResponse.Loading(false))
    val save: StateFlow<UIResponse<Unit>> = _save.asStateFlow()

    suspend fun save(name: String, avatar: String?) {
        _save.value = UIResponse.Loading(true)
        _save.value = try {
            val response = httpClient.put("/users/me") { setBody(mapOf("name" to name.trim(), "avatar" to avatar)) }
            val user = if (response.status.isSuccess()) response.netWorkResponse<User>().data else null
            if (user != null) {
                currentUser.saveUserInfo(user)
                UIResponse.Success(Unit)
            } else {
                UIResponse.Error(response.errorMessageOr("Couldn't save your profile. Please try again."))
            }
        } catch (e: Exception) {
            UIResponse.Error(networkErrorMessage(e, action = "save your profile"))
        }
    }

    fun resetSave() {
        _save.value = UIResponse.Loading(false)
    }
}
