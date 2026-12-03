package com.tinride.shared.core.util

import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpStatusCode
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlin.time.Clock

/**
 * Limits on sending OTP codes (docs/otp-rate-limits.md in the backend repo). Over a limit the
 * server answers 429 with a message saying how long to wait; the app then doesn't ask again for
 * that number until then. A burst limit in front of the server answers 429 with an HTML page.
 */
object OtpCooldown {

    // Key (phone number, or a fixed key for codes sent to my own number) to when it can ask again
    private val blockedUntil = mutableMapOf<String, Long>()

    /** Epoch ms when [key] may ask for a code again; 0 if it isn't blocked. */
    fun until(key: String): Long = blockedUntil[key]?.takeIf { it > nowMs() } ?: 0L

    fun remainingMs(key: String): Long = (until(key) - nowMs()).coerceAtLeast(0)

    internal fun block(key: String, waitMs: Long) {
        blockedUntil[key] = maxOf(until(key), nowMs() + waitMs)
    }

    /** Message for a request turned away before reaching the server, or null to go ahead. */
    fun blockedMessage(key: String): String? {
        val remaining = remainingMs(key)
        return if (remaining > 0) "Too many codes requested. Try again in ${readableWait(remaining)}." else null
    }

    private fun nowMs() = Clock.System.now().toEpochMilliseconds()
}

/** Keys for codes the server sends to my primary number, which the app doesn't send itself. */
object OtpCooldownKeys {
    const val DELETE_ACCOUNT = "delete-account"
    const val PAYOUT_ACCOUNT = "payout-account"
}

/** Normalised phone number, so "+234 806..." and "+234806..." share one cooldown. */
fun otpKey(phoneNumber: String) = phoneNumber.replace(" ", "")

const val TOO_MANY_ATTEMPTS = "Too many attempts. Please wait a minute and try again."

private val lenientJson = Json { ignoreUnknownKeys = true }

/**
 * The server's message for a failed request, or [fallback]. Reads the body as text, so an HTML
 * error page (the burst limit) can't throw. For a 429 on a send-code request, also blocks
 * [cooldownKey] for as long as the message says.
 */
suspend fun HttpResponse.errorMessageOr(fallback: String, cooldownKey: String? = null): String {
    val message = try {
        lenientJson.decodeFromString<NetworkResponse<JsonElement>>(bodyAsText()).message.ifBlank { null }
    } catch (e: Exception) {
        null
    }
    if (status != HttpStatusCode.TooManyRequests) return message ?: fallback
    return rateLimited(message, cooldownKey)
}

/** A 429's text to show; [message] is null when the body wasn't the usual JSON. */
fun rateLimited(message: String?, cooldownKey: String?): String {
    cooldownKey?.let { OtpCooldown.block(it, waitFromMessage(message)) }
    return message ?: TOO_MANY_ATTEMPTS
}

private val WAIT = Regex("""in (an?|\d+) (minute|hour)s?""", RegexOption.IGNORE_CASE)

/**
 * How long "Too many codes requested. Try again in 42 minutes." says to wait. The server rounds up
 * to "a minute", "N minutes" or "N hours"; anything else (e.g. the HTML burst page) is a minute.
 */
fun waitFromMessage(message: String?): Long {
    val match = message?.let { WAIT.find(it) } ?: return MINUTE_MS
    val amount = match.groupValues[1].toLongOrNull() ?: 1L
    val unit = if (match.groupValues[2].equals("hour", ignoreCase = true)) HOUR_MS else MINUTE_MS
    return amount * unit
}

/** "a minute", "42 minutes", "2 hours", rounded up like the server's own message. */
fun readableWait(ms: Long): String {
    val seconds = (ms + 999) / 1000
    if (seconds <= 60) return "a minute"
    val minutes = (seconds + 59) / 60
    if (minutes < 60) return "$minutes minutes"
    val hours = (minutes + 59) / 60
    return if (hours == 1L) "1 hour" else "$hours hours"
}

private const val MINUTE_MS = 60_000L
private const val HOUR_MS = 60 * MINUTE_MS
