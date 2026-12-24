package com.tinride

import com.tinride.core.util.RideHours
import com.tinride.core.util.greeting
import com.tinride.core.util.naira
import kotlinx.datetime.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class RideHoursTest {
    // 2 Dec 2026 is a Wednesday, 5 Dec a Saturday
    private fun wed(h: Int, m: Int) = LocalDateTime(2026, 12, 2, h, m)

    @Test
    fun openOnWeekdaysBetweenTenAndHalfPastThree() {
        assertTrue(RideHours.isOpen(wed(10, 0)))
        assertTrue(RideHours.isOpen(wed(15, 29)))
        assertFalse(RideHours.isOpen(wed(9, 59)))
        assertFalse(RideHours.isOpen(wed(15, 30)))
    }

    @Test
    fun closedAtWeekends() {
        assertFalse(RideHours.isOpen(LocalDateTime(2026, 12, 5, 12, 0)))
        assertFalse(RideHours.isOpen(LocalDateTime(2026, 12, 6, 12, 0)))
    }

    @Test
    fun greetingFollowsTheHour() {
        assertEquals("Good morning", greeting(wed(8, 0)))
        assertEquals("Good afternoon", greeting(wed(13, 0)))
        assertEquals("Good evening", greeting(wed(19, 0)))
    }

    @Test
    fun nairaGroupsThousands() {
        assertEquals("₦0", naira(0))
        assertEquals("₦850", naira(850))
        assertEquals("₦1,432", naira(1432))
        assertEquals("₦237,500", naira(237_500))
        assertEquals("-₦14,390", naira(-14_390))
    }
}
