package com.tinride.data.repositories

import com.tinride.core.di.HttpClientAuth
import com.tinride.core.di.HttpClientNoAuth
import com.tinride.core.util.Constance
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
import com.tinride.shared.data.local.model.User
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
 * API (docs/api/auth.md): POST /auth/login {phoneNumber, channel, role} → {resentCount: ms until another code};
 * POST /auth/validate-otp
 * {phoneNumber, otp, deviceID} → LoginResponse; POST /auth/logout. Responses are {status, message, data}.
 */
@Single
class AuthRepository(
    @HttpClientNoAuth private val httpClient: HttpClient,
    @HttpClientAuth private val authHttpClient: HttpClient,
    private val currentUser: CurrentUser,
    private val database: AppDatabase,
) {
    private val _sendCode = MutableStateFlow<UIResponse<Long>>(UIResponse.Loading(false))
    val sendCode: StateFlow<UIResponse<Long>> = _sendCode.asStateFlow()

    private val _verify = MutableStateFlow<UIResponse<Unit>>(UIResponse.Loading(false))
    val verify: StateFlow<UIResponse<Unit>> = _verify.asStateFlow()

    // Preview mode: the role picked on Login or sign up, given to the local user when any code is "verified"
    private var previewRole: String = "passenger"

    /** Preview mode: the code "went" at once and another can be asked for after 5 s. */
    private fun previewSent(role: String?): Boolean {
        if (!Constance.PREVIEW_MODE) return false
        role?.let { previewRole = it }
        _sendCode.value = UIResponse.Success(5_000L)
        return true
    }

    /** Preview mode: signs in locally as [role] (also used by the Screens menu to switch role). */
    fun previewSignIn(role: String, phoneNumber: String? = null) {
        currentUser.saveToken("preview")
        val name = when (role.lowercase()) {
            "driver" -> "Musa Driver"
            "park" -> "Terminus Motor Park"
            "admin" -> "Tin HQ Admin"
            else -> "Amina Passenger"
        }
        currentUser.saveUserInfo(
            User(id = "preview", name = name, phoneNumber = phoneNumber ?: "+2348000000000", state = "Plateau", localGovernment = "Jos North", rating = 4.8, trips = 12, role = role.lowercase()),
        )
    }

    /**
     * Sends the login code by [channel] ("SMS" or "WHATSAPP", design 04 Verify). [role] is what the person picked on
     * Login (passenger, driver, park), so the server can say when the number belongs to another kind of account.
     * Success carries the milliseconds until another code can be asked for.
     */
    suspend fun sendCode(phoneNumber: String, channel: String = "SMS", role: String? = null) {
        if (previewSent(role)) return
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
                    role?.let { put("role", it) }
                })
            }
            if (response.status.isSuccess()) {
                UIResponse.Success(response.netWorkResponse<Map<String, Long>>().data?.get("resentCount") ?: 60_000L)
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
        if (previewSent("driver")) return
        _sendCode.value = UIResponse.Loading(true)
        _sendCode.value = try {
            val response = httpClient.post("/auth/register") { setBody(signup.copy(phoneNumber = otpKey(signup.phoneNumber))) }
            if (response.status.isSuccess()) UIResponse.Success(response.netWorkResponse<Map<String, Long>>().data?.get("resentCount") ?: 60_000L)
            else UIResponse.Error(response.errorMessageOr("Couldn't create your account. Please try again."))
        } catch (e: Exception) {
            UIResponse.Error(networkErrorMessage(e))
        }
    }

    /** Park sign up (design 11): same as [register] for parks; POST /auth/register with the park's details. */
    suspend fun registerPark(signup: ParkSignup) {
        if (previewSent("park")) return
        _sendCode.value = UIResponse.Loading(true)
        _sendCode.value = try {
            val response = httpClient.post("/auth/register") { setBody(signup.copy(phoneNumber = otpKey(signup.phoneNumber))) }
            if (response.status.isSuccess()) UIResponse.Success(response.netWorkResponse<Map<String, Long>>().data?.get("resentCount") ?: 60_000L)
            else UIResponse.Error(response.errorMessageOr("Couldn't register your park. Please try again."))
        } catch (e: Exception) {
            UIResponse.Error(networkErrorMessage(e))
        }
    }

    /** Passenger sign up (design 02): POST /auth/register, then the code screen. */
    suspend fun registerPassenger(signup: PassengerSignup) {
        if (previewSent("passenger")) return
        _sendCode.value = UIResponse.Loading(true)
        _sendCode.value = try {
            val response = httpClient.post("/auth/register") { setBody(signup.copy(phoneNumber = otpKey(signup.phoneNumber))) }
            if (response.status.isSuccess()) UIResponse.Success(response.netWorkResponse<Map<String, Long>>().data?.get("resentCount") ?: 60_000L)
            else UIResponse.Error(response.errorMessageOr("Couldn't create your account. Please try again."))
        } catch (e: Exception) {
            UIResponse.Error(networkErrorMessage(e))
        }
    }

    @OptIn(ExperimentalUuidApi::class)
    suspend fun verifyCode(phoneNumber: String, otp: String) {
        if (Constance.PREVIEW_MODE) {
            previewSignIn(previewRole, phoneNumber)
            _verify.value = UIResponse.Success(Unit)
            return
        }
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
        try {
            authHttpClient.post("/auth/logout")
        } catch (e: Exception) {
            println("AuthRepository: logout request failed: ${e.message}")
        }
        endSession()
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
