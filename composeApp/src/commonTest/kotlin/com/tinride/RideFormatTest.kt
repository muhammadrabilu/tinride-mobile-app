package com.tinride

import com.tinride.ui.screens.booking.km
import com.tinride.ui.screens.trip.clock
import com.tinride.ui.screens.trip.oneDecimal
import com.tinride.ui.screens.trip.thousands
import kotlin.test.Test
import kotlin.test.assertEquals

class RideFormatTest {
    @Test
    fun distances() {
        assertEquals("5.2 km", km(5.2))
        assertEquals("12 km", km(12.0))
        assertEquals("0.8 km", km(0.84))
    }

    @Test
    fun waitingTimer() {
        assertEquals("00:00", clock(0))
        assertEquals("02:41", clock(161))
        assertEquals("61:05", clock(3665))
    }

    @Test
    fun ratingsAndCounts() {
        assertEquals("4.9", oneDecimal(4.94))
        assertEquals("5.0", oneDecimal(4.96))
        assertEquals("1,240", thousands(1240))
        assertEquals("86", thousands(86))
    }
}

class ProfileFormatTest {
    @Test
    fun phoneShownWithoutCountryCode() {
        assertEquals("803 123 4567", com.tinride.ui.screens.profile.localPhone("+2348031234567"))
        assertEquals("803 123 4567", com.tinride.ui.screens.profile.localPhone("08031234567"))
        assertEquals("12345", com.tinride.ui.screens.profile.localPhone("12345"))
        assertEquals("", com.tinride.ui.screens.profile.localPhone(null))
    }
}

class ParkFormatTest {
    @Test
    fun bookingAge() {
        assertEquals("just now", com.tinride.ui.screens.home.ago(30_000))
        assertEquals("2 min ago", com.tinride.ui.screens.home.ago(120_000))
        assertEquals("2 h ago", com.tinride.ui.screens.home.ago(7_200_000))
    }
}
