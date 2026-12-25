package com.tinride.data.repositories

import kotlinx.serialization.Serializable

import io.ktor.client.statement.HttpResponse

import com.tinride.core.push.PushEvents
import com.tinride.core.di.HttpClientAuth
import com.tinride.core.di.HttpClientNoAuth
import com.tinride.core.util.networkErrorMessage
import com.tinride.data.local.db.AppDatabase
import com.tinride.data.local.model.CurrentUser
import com.tinride.shared.core.util.OtpCooldown
import com.tinride.shared.core.util.UIResponse
import com.tinride.shared.core.util.errorMessageOr
import com.tinride.shared.core.util.netWorkResponse
import com.tinride.shared.core.util.otpKey
import com.tinride.shared.data.local.model.LoginResponse
import com.tinride.shared.data.local.model.DriverSignup
import com.tinride.shared.data.local.model.ParkSignup
import com.tinride.shared.data.local.model.PassengerSignup
import io.ktor.client.HttpClient
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.isSuccess
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.koin.core.annotation.Single
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

/**
 * Logging in with a phone number and an SMS code, and logging out. The pattern every repository follows:
 * a StateFlow<UIResponse<T>> the screen collects, Loading → Success or Error with a message the user can act on.
 *
 * API (docs/api/auth.md): POST /auth/login {phoneNumber, channel} → {resentCount: ms until another code};
 * POST /auth/validate-otp
 * {phoneNumber, otp, deviceID} → LoginResponse; POST /auth/logout. Responses are {status, message, data}.
 */
/**
 * A code on its way: [resentCount] ms before another can be asked for; [sentBy] "SMS" or "WHATSAPP" (SMS when
 * WhatsApp couldn't deliver); [message] the server's "We sent your code by …".
 */
@Serializable
data class CodeSent(val resentCount: Long = 60_000L, val sentBy: String? = null, val message: String? = null)

@Single
class AuthRepository(
    @HttpClientNoAuth private val httpClient: HttpClient,
    @HttpClientAuth private val authHttpClient: HttpClient,
    private val currentUser: CurrentUser,
    private val database: AppDatabase,
    private val push: PushRepository,
) {
    private val _sendCode = MutableStateFlow<UIResponse<CodeSent>>(UIResponse.Loading(false))
    val sendCode: StateFlow<UIResponse<CodeSent>> = _sendCode.asStateFlow()

    private suspend fun codeSent(response: HttpResponse): CodeSent {
        val envelope = response.netWorkResponse<CodeSent>()
        return (envelope.data ?: CodeSent()).copy(message = envelope.message)
    }

    private val _verify = MutableStateFlow<UIResponse<Unit>>(UIResponse.Loading(false))
    val verify: StateFlow<UIResponse<Unit>> = _verify.asStateFlow()

    /**
     * Sends the login code by [channel] ("SMS" or "WHATSAPP", design 04 Verify). No role: the server sends the
     * account's role with the login, and that picks the home screen. Success carries the milliseconds until another
     * code can be asked for.
     */
    suspend fun sendCode(phoneNumber: String, channel: String = "WHATSAPP") {
        val key = otpKey(phoneNumber)
        OtpCooldown.blockedMessage(key)?.let {
            _sendCode.value = UIResponse.Error(it)
            return
        }
        _sendCode.value = UIResponse.Loading(true)
        _sendCode.value = try {
            val response = httpClient.post("/auth/login") {
                setBody(buildMap {
                    put("phoneNumber", key)
                    put("channel", channel)
                })
            }
            if (response.status.isSuccess()) {
                UIResponse.Success(codeSent(response))
            } else {
                UIResponse.Error(response.errorMessageOr(SEND_CODE_FAILED, cooldownKey = key))
            }
        } catch (e: Exception) {
            UIResponse.Error(networkErrorMessage(e))
        }
    }

    /**
     * Driver sign up (design 03): creates the account and sends the first code by [DriverSignup.channel]
     * (POST /auth/register, docs/api/auth.md). Then the code screen takes over as at login.
     */
    suspend fun register(signup: DriverSignup) {
        _sendCode.value = UIResponse.Loading(true)
        _sendCode.value = try {
            val response = httpClient.post("/auth/register") { setBody(signup.copy(phoneNumber = otpKey(signup.phoneNumber))) }
            if (response.status.isSuccess()) UIResponse.Success(codeSent(response))
            else UIResponse.Error(response.errorMessageOr("Couldn't create your account. Please try again."))
        } catch (e: Exception) {
            UIResponse.Error(networkErrorMessage(e))
        }
    }

    /** Park sign up (design 11): same as [register] for parks; POST /auth/register with the park's details. */
    suspend fun registerPark(signup: ParkSignup) {
        _sendCode.value = UIResponse.Loading(true)
        _sendCode.value = try {
            val response = httpClient.post("/auth/register") { setBody(signup.copy(phoneNumber = otpKey(signup.phoneNumber))) }
            if (response.status.isSuccess()) UIResponse.Success(codeSent(response))
            else UIResponse.Error(response.errorMessageOr("Couldn't register your park. Please try again."))
        } catch (e: Exception) {
            UIResponse.Error(networkErrorMessage(e))
        }
    }

    /** Passenger sign up (design 02): POST /auth/register, then the code screen. */
    suspend fun registerPassenger(signup: PassengerSignup) {
        _sendCode.value = UIResponse.Loading(true)
        _sendCode.value = try {
            val response = httpClient.post("/auth/register") { setBody(signup.copy(phoneNumber = otpKey(signup.phoneNumber))) }
            if (response.status.isSuccess()) UIResponse.Success(codeSent(response))
            else UIResponse.Error(response.errorMessageOr("Couldn't create your account. Please try again."))
        } catch (e: Exception) {
            UIResponse.Error(networkErrorMessage(e))
        }
    }

    @OptIn(ExperimentalUuidApi::class)
    suspend fun verifyCode(phoneNumber: String, otp: String) {
        val deviceID = currentUser.getDeviceID() ?: Uuid.random().toString()
        _verify.value = UIResponse.Loading(true)
        _verify.value = try {
            val response = httpClient.post("/auth/validate-otp") {
                setBody(mapOf("phoneNumber" to otpKey(phoneNumber), "otp" to otp, "deviceID" to deviceID))
            }
            val data = if (response.status.isSuccess()) response.netWorkResponse<LoginResponse>().data else null
            val token = data?.token
            if (token != null) {
                currentUser.saveDeviceID(deviceID)
                currentUser.saveToken(token, data.refreshToken)
                data.user?.let(currentUser::saveUserInfo)
                UIResponse.Success(Unit)
            } else {
                UIResponse.Error(response.errorMessageOr("That code didn't work. Check it and try again."))
            }
        } catch (e: Exception) {
            UIResponse.Error(networkErrorMessage(e, action = "check the code"))
        }
    }

    fun resetSendCode() {
        _sendCode.value = UIResponse.Loading(false)
    }

    /** Ends the session on the server (best effort) and clears everything this account left on the phone. */
    suspend fun logout() {
        // This phone stops getting this account's notifications (before the session, which the call needs, ends)
        PushEvents.token.value?.let { push.unregister(it) }
        try {
            authHttpClient.post("/auth/logout")
        } catch (e: Exception) {
            println("AuthRepository: logout request failed: ${e.message}")
        }
        endSession()
    }

    /** Account deletion, step 1: a code to confirm (POST /users/me/delete/code). Refused with the reason, e.g. commission owed. */
    suspend fun sendDeleteCode(channel: String): UIResponse<CodeSent> = try {
        val response = authHttpClient.post("/users/me/delete/code") { setBody(mapOf("channel" to channel)) }
        if (response.status.isSuccess()) UIResponse.Success(codeSent(response))
        else UIResponse.Error(response.errorMessageOr("Couldn't send the code. Please try again."))
    } catch (e: Exception) {
        UIResponse.Error(networkErrorMessage(e, action = "send the code"))
    }

    /**
     * Step 2: deletes the account with the code (POST /users/me/delete), then clears this phone. The server has already
     * dropped the account's push tokens and ended its logins, so there's no logout call.
     */
    suspend fun deleteAccount(code: String): UIResponse<Unit> = try {
        val response = authHttpClient.post("/users/me/delete") { setBody(mapOf("code" to code)) }
        if (response.status.isSuccess()) {
            endSession()
            UIResponse.Success(Unit)
        } else UIResponse.Error(response.errorMessageOr("Couldn't delete your account. Please try again."))
    } catch (e: Exception) {
        UIResponse.Error(networkErrorMessage(e, action = "delete your account"))
    }

    /** Signed out by the server (SessionEnd) or by the user: nothing of the account stays. */
    suspend fun endSession() {
        currentUser.clearSession()
        database.keyValueDao().clear()
        _verify.value = UIResponse.Loading(false)
        _sendCode.value = UIResponse.Loading(false)
    }

    private companion object {
        const val SEND_CODE_FAILED = "Couldn't send the code. Please try again."
    }
}
