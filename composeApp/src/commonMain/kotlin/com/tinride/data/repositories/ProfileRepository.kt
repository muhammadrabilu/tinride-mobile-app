package com.tinride.data.repositories

import com.tinride.core.di.HttpClientAuth
import com.tinride.core.util.networkErrorMessage
import com.tinride.data.local.model.CurrentUser
import com.tinride.shared.core.util.UIResponse
import com.tinride.shared.core.util.errorMessageOr
import com.tinride.shared.core.util.netWorkResponse
import com.tinride.shared.data.local.model.User
import io.ktor.client.HttpClient
import io.ktor.client.request.delete
import io.ktor.client.request.forms.formData
import io.ktor.client.request.forms.submitFormWithBinaryData
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.http.Headers
import io.ktor.http.HttpHeaders
import io.ktor.http.isSuccess
import io.ktor.utils.io.errors.IOException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.koin.core.annotation.Single

/**
 * Saving the profile (design 29: name, buddy avatar or an uploaded photo). The phone number is the login, so it isn't
 * changed here. A photo and a buddy are one choice: the server clears the buddy when a photo is uploaded, and removes
 * the photo when a buddy is saved.
 *
 * API (docs/api/users.md): PUT /users/me {name, avatar} → User; POST /users/me/photo (multipart "file") → User;
 * DELETE /users/me/photo → User.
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

    private val _photo = MutableStateFlow<UIResponse<Unit>>(UIResponse.Loading(false))
    /** Uploading or removing the photo: Loading(true) while it's under way. */
    val photo: StateFlow<UIResponse<Unit>> = _photo.asStateFlow()

    suspend fun uploadPhoto(fileName: String, bytes: ByteArray) {
        // A streamed upload can't be replayed on a stale kept-alive connection, so try once more (as for receipts)
        val upload: suspend () -> HttpResponse = {
            httpClient.submitFormWithBinaryData(
                url = "/users/me/photo",
                formData = formData {
                    append("file", bytes, Headers.build {
                        append(HttpHeaders.ContentType, if (fileName.endsWith(".png", true)) "image/png" else "image/jpeg")
                        append(HttpHeaders.ContentDisposition, "filename=\"${fileName.replace("\"", "")}\"")
                    })
                },
            )
        }
        updatePhoto("upload your photo", "Couldn't upload your photo. Please try again.") {
            try { upload() } catch (e: IOException) { upload() }
        }
    }

    suspend fun removePhoto() {
        updatePhoto("remove your photo", "Couldn't remove your photo. Please try again.") { httpClient.delete("/users/me/photo") }
    }

    fun resetPhoto() {
        _photo.value = UIResponse.Loading(false)
    }

    private suspend fun updatePhoto(action: String, fallback: String, request: suspend () -> HttpResponse) {
        _photo.value = UIResponse.Loading(true)
        _photo.value = try {
            val response = request()
            val user = if (response.status.isSuccess()) response.netWorkResponse<User>().data else null
            if (user != null) {
                currentUser.saveUserInfo(user)
                UIResponse.Success(Unit)
            } else {
                UIResponse.Error(response.errorMessageOr(fallback))
            }
        } catch (e: Exception) {
            UIResponse.Error(networkErrorMessage(e, action = action))
        }
    }
}
