package com.tinride

import com.tinride.core.util.greeting
import com.tinride.core.util.naira
import kotlinx.datetime.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals

class TimeAndMoneyTest {
    private fun wed(h: Int, m: Int) = LocalDateTime(2026, 12, 2, h, m)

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
