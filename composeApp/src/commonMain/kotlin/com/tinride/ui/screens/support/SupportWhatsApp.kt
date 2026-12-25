package com.tinride.ui.screens.support

import com.tinride.core.util.Constance
import com.tinride.shared.data.local.model.ActivityItem
import io.ktor.http.encodeURLParameter
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.ExperimentalTime
import kotlin.time.Instant

/**
 * Complaints and questions go to Tin HQ on WhatsApp for now: the app opens a chat with HQ's number with the message
 * typed in, and the user sends it from WhatsApp (where they can add photos). HQ answers there.
 */
object SupportWhatsApp {

    /** "0816 771 7499", to show or call. */
    val displayNumber: String = "0" + Constance.supportWhatsApp.removePrefix("234").let { "${it.take(3)} ${it.substring(3, 6)} ${it.drop(6)}" }

    /** Opens a chat with HQ; [text] is typed in, ready to send. */
    fun link(text: String? = null): String =
        "https://wa.me/${Constance.supportWhatsApp}" + (text?.let { "?text=" + it.encodeURLParameter() } ?: "")

    /**
     * The complaint as HQ reads it: the topic, what happened, the trip (so HQ can find it) and who sent it.
     * [phone] as stored (+2348031234567).
     */
    fun complaint(topic: String, text: String, trip: ActivityItem?, name: String?, role: String?, phone: String?, timeZone: TimeZone = TimeZone.currentSystemDefault()): String =
        buildString {
            append("Tin Ride complaint · ").append(topic).append("\n\n").append(text.trim())
            trip?.let { append("\n\nTrip: ").append(tripLine(it, timeZone)) }
            val who = listOfNotNull(
                listOfNotNull(name?.trim()?.takeIf { it.isNotEmpty() }, role?.lowercase()?.let { "($it)" }).joinToString(" ").takeIf { it.isNotEmpty() },
                phone?.let(::localPhone),
            )
            if (who.isNotEmpty()) append("\nFrom: ").append(who.joinToString(", "))
        }

    /** "Terminus → Jos Main Market, Tue 22 Dec 9:14 AM, ride 3f2a1b2c" */
    @OptIn(ExperimentalTime::class)
    fun tripLine(trip: ActivityItem, timeZone: TimeZone = TimeZone.currentSystemDefault()): String {
        val t = Instant.fromEpochMilliseconds(trip.at).toLocalDateTime(timeZone)
        val day = t.dayOfWeek.name.take(3).lowercase().replaceFirstChar(Char::uppercase)
        val month = t.month.name.take(3).lowercase().replaceFirstChar(Char::uppercase)
        val hour = if (t.hour % 12 == 0) 12 else t.hour % 12
        val time = "$hour:${t.minute.toString().padStart(2, '0')} ${if (t.hour < 12) "AM" else "PM"}"
        return "${trip.title}, $day ${t.day} $month $time, ride ${trip.id.take(8)}"
    }

    /** +2348031234567 → "0803 123 4567" */
    fun localPhone(phone: String): String {
        val digits = phone.filter(Char::isDigit).let { if (it.startsWith("234")) it.drop(3) else it.removePrefix("0") }
        return if (digits.length == 10) "0${digits.take(3)} ${digits.substring(3, 6)} ${digits.drop(6)}" else phone
    }
}
