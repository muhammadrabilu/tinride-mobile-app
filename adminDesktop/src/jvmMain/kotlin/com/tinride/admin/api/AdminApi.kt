package com.tinride.admin.api

import com.tinride.admin.AdminConfig
import com.tinride.shared.core.util.OtpCooldown
import com.tinride.shared.core.util.errorMessageOr
import com.tinride.shared.core.util.netWorkResponse
import com.tinride.shared.core.util.otpKey
import com.tinride.shared.data.local.model.LoginResponse
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.bearerAuth
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

sealed interface ApiResult<out T> {
    data class Ok<T>(val data: T) : ApiResult<T>

    // status 0: the API couldn't be reached (VPN off, server down, timeout)
    data class Failed(val status: Int, val message: String) : ApiResult<Nothing>
}

/**
 * Every call the admin app makes, against [AdminConfig.baseUrl]. A 401 on a logged-in call ends [session], so the
 * app goes back to the login screen with the server's reason. Add one function per endpoint, each a one-line send().
 */
class AdminApi(private val session: Session, private val baseUrl: String = AdminConfig.baseUrl) {

    private val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
        isLenient = true
        // Send every field, even one equal to its default: without this, unchanged fares (₦350, × 0.7…) were left out
        // of PUT admin/fares and the server refused the whole request
        encodeDefaults = true
    }

    private val client = HttpClient(OkHttp) {
        expectSuccess = false
        install(ContentNegotiation) { json(json) }
        install(HttpTimeout) {
            connectTimeoutMillis = 8_000
            requestTimeoutMillis = 30_000
        }
        defaultRequest { url("$baseUrl/") }
    }

    private val unreachable = "Can't reach the admin API at $baseUrl. Check the connection (and the VPN) and try again."

    // ---- Login ----

    suspend fun requestCode(phoneNumber: String): ApiResult<OtpSent> {
        OtpCooldown.blockedMessage(otpKey(phoneNumber))?.let { return ApiResult.Failed(429, it) }
        return send("Couldn't send the code. Try again.", authed = false, cooldownKey = otpKey(phoneNumber)) {
            post("auth/login") { jsonBody(mapOf("phoneNumber" to phoneNumber)) }
        }
    }

    suspend fun validateCode(phoneNumber: String, otp: String): ApiResult<LoginResponse> =
        send("Couldn't check the code. Try again.", authed = false) {
            post("auth/validate-otp") {
                jsonBody(mapOf("phoneNumber" to phoneNumber, "otp" to otp, "deviceID" to AdminConfig.deviceId))
            }
        }

    suspend fun logout(): ApiResult<JsonElement?> =
        send("Couldn't log out on the server.", allowEmpty = true) { post("auth/logout") { auth() } }

    // ---- Overview ----

    /** The dashboard's numbers, as the server names them (shown as a grid of label/value cards). */
    suspend fun overview(): ApiResult<JsonObject> =
        send("Couldn't load the overview.") { get("admin/overview") { auth() } }

    // ---- Drivers (KYC is done in person at the office; approval records the vehicle checked there) ----

    suspend fun drivers(status: String, page: Int): ApiResult<Page<AdminDriver>> =
        send("Couldn't load the drivers.") { get("admin/drivers") { auth(); paged(status, page) } }

    suspend fun driver(id: String): ApiResult<AdminDriver> =
        send("Couldn't load this driver.") { get("admin/drivers/$id") { auth() } }

    suspend fun saveDriverVehicle(id: String, vehicle: DriverApproval): ApiResult<AdminDriver> =
        send("Couldn't save the vehicle.") { put("admin/drivers/$id/vehicle") { auth(); jsonBody(vehicle) } }

    /** Uses the vehicle already saved for the driver. */
    suspend fun approveDriver(id: String): ApiResult<AdminDriver> =
        send("Couldn't approve this driver.") { post("admin/drivers/$id/approve") { auth() } }

    suspend fun rejectDriver(id: String, reason: String): ApiResult<AdminDriver> =
        send("Couldn't reject this driver.") { post("admin/drivers/$id/reject") { auth(); jsonBody(mapOf("reason" to reason)) } }

    suspend fun suspendDriver(id: String, reason: String): ApiResult<AdminDriver> =
        send("Couldn't suspend this driver.") { post("admin/drivers/$id/suspend") { auth(); jsonBody(mapOf("reason" to reason)) } }

    // ---- Commission: payments to check, cash at the office, reversals, flags ----

    suspend fun payments(status: String, page: Int): ApiResult<Page<AdminPayment>> =
        send("Couldn't load the payments.") { get("admin/payments") { auth(); paged(status, page) } }

    /** [amount]: what Tin HQ received; null takes the amount the driver entered. */
    suspend fun approvePayment(id: String, amount: Long?): ApiResult<AdminPayment> =
        send("Couldn't approve this payment.") { post("admin/payments/$id/approve") { auth(); jsonBody(AmountBody(amount)) } }

    suspend fun rejectPayment(id: String, reason: String): ApiResult<AdminPayment> =
        send("Couldn't reject this payment.") { post("admin/payments/$id/reject") { auth(); jsonBody(mapOf("reason" to reason)) } }

    suspend fun reversePayment(id: String, reason: String): ApiResult<AdminPayment> =
        send("Couldn't reverse this payment.") { post("admin/payments/$id/reverse") { auth(); jsonBody(mapOf("reason" to reason)) } }

    suspend fun driverRatings(id: String): ApiResult<List<AdminRating>> =
        send("Couldn't load this driver's ratings.") { get("admin/drivers/$id/ratings") { auth() } }

    suspend fun driverCommission(id: String): ApiResult<DriverCommission> =
        send("Couldn't load this driver's commission.") { get("admin/drivers/$id/commission") { auth() } }

    suspend fun recordCash(id: String, amount: Long, note: String?): ApiResult<AdminPayment> =
        send("Couldn't record the payment.") { post("admin/drivers/$id/payments") { auth(); jsonBody(AmountBody(amount, note)) } }

    suspend fun flagDriver(id: String, reason: String): ApiResult<DriverCommission> =
        send("Couldn't flag this driver.") { post("admin/drivers/$id/flag") { auth(); jsonBody(mapOf("reason" to reason)) } }

    suspend fun unflagDriver(id: String, reason: String): ApiResult<DriverCommission> =
        send("Couldn't clear the flag.") { post("admin/drivers/$id/unflag") { auth(); jsonBody(mapOf("reason" to reason)) } }

    // ---- Fares ----

    suspend fun fares(): ApiResult<Fares> = send("Couldn't load the fares.") { get("admin/fares") { auth() } }

    suspend fun saveFares(rules: FareRules): ApiResult<Fares> =
        send("Couldn't save the fares.") { put("admin/fares") { auth(); jsonBody(rules) } }

    // ---- Helpers ----

    private fun HttpRequestBuilder.auth() {
        session.token?.let { bearerAuth(it) }
    }

    private fun HttpRequestBuilder.paged(status: String, page: Int) {
        parameter("status", status)
        parameter("page", page)
        parameter("size", PAGE_SIZE)
    }

    private inline fun <reified B> HttpRequestBuilder.jsonBody(body: B) {
        contentType(ContentType.Application.Json)
        setBody(body)
    }

    /**
     * Sends a request and unwraps the {status, message, data} envelope. Failures carry the server's message, or
     * [fallback] when there's none; [cooldownKey] records an OTP 429 so the code isn't asked for again too soon.
     */
    private suspend inline fun <reified T> send(
        fallback: String,
        authed: Boolean = true,
        allowEmpty: Boolean = false,
        cooldownKey: String? = null,
        crossinline request: suspend HttpClient.() -> HttpResponse,
    ): ApiResult<T> {
        val response = try {
            client.request()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            return ApiResult.Failed(0, unreachable)
        }

        if (!response.status.isSuccess()) {
            val serverMessage = response.errorMessageOr(fallback, cooldownKey)
            val message = when {
                !authed -> serverMessage
                response.status == HttpStatusCode.Unauthorized ->
                    serverMessage.takeIf { it.contains("expired", ignoreCase = true) } ?: SESSION_ENDED
                // Spring Security's 403 has no message of its own
                response.status == HttpStatusCode.Forbidden && serverMessage == fallback -> NO_ADMIN_ACCESS
                else -> serverMessage
            }
            if (authed && response.status == HttpStatusCode.Unauthorized) session.end(message)
            return ApiResult.Failed(response.status.value, message)
        }

        val data = try {
            response.netWorkResponse<T>().data
        } catch (e: Exception) {
            return ApiResult.Failed(response.status.value, "$fallback The server sent something unexpected.")
        }
        @Suppress("UNCHECKED_CAST")
        return when {
            data != null -> ApiResult.Ok(data)
            allowEmpty -> ApiResult.Ok(null as T)
            else -> ApiResult.Failed(response.status.value, "$fallback The server sent no data.")
        }
    }

    companion object {
        const val PAGE_SIZE = 50
        const val SESSION_ENDED = "Your session ended (logged out, logged in somewhere else, or too old). Log in again."
        const val NO_ADMIN_ACCESS = "No admin access: this account doesn't have the ADMIN role."
    }
}
