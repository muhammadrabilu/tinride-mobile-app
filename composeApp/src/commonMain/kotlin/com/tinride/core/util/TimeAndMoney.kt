package com.tinride.core.util

import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

/**
 * City rides run Monday to Friday, 10:00 AM to 3:30 PM (spec page 3, "Ride hours"). The server has the final say
 * when booking; the app uses this to show Open/Closed and the hours badge.
 */
object RideHours {
    const val LABEL = "Mon–Fri · 10:00 AM – 3:30 PM"

    private const val OPENS = 10 * 60
    private const val CLOSES = 15 * 60 + 30

    /** Open from 10:00 up to, not including, 15:30 on weekdays. */
    fun isOpen(at: LocalDateTime): Boolean {
        val weekday = at.dayOfWeek != DayOfWeek.SATURDAY && at.dayOfWeek != DayOfWeek.SUNDAY
        val minute = at.hour * 60 + at.minute
        return weekday && minute in OPENS until CLOSES
    }

    fun isOpenNow(): Boolean = isOpen(now())
}

/** "Good morning" before noon, "Good afternoon" before 5 PM, then "Good evening". */
fun greeting(at: LocalDateTime = now()): String = when (at.hour) {
    in 0..11 -> "Good morning"
    in 12..16 -> "Good afternoon"
    else -> "Good evening"
}

@OptIn(ExperimentalTime::class)
fun now(): LocalDateTime = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault())

/** 1432 → "₦1,432". */
fun naira(amount: Long): String {
    val digits = kotlin.math.abs(amount).toString().reversed().chunked(3).joinToString(",").reversed()
    return (if (amount < 0) "-₦" else "₦") + digits
}
