package com.tinride

import com.tinride.shared.data.local.model.ActivityItem
import com.tinride.ui.screens.support.SupportWhatsApp
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The complaint HQ receives on WhatsApp, and the link that opens it. */
class SupportWhatsAppTest {

    private val lagos = TimeZone.of("Africa/Lagos")

    @Test
    fun aComplaintAboutATrip() {
        // Mon 22 Dec 2026, 9:14 AM in Jos
        val trip = ActivityItem(id = "3f2a1b2c-9d8e-4f00-a111-222233334444", title = "Terminus → Jos Main Market", at = 1_766_391_240_000)
        val message = SupportWhatsApp.complaint("Wrong fare", "  He charged me ₦2,000.  ", trip, "Amina Musa", "PASSENGER", "+2348031234567", lagos)
        assertEquals(
            "Tin Ride complaint · Wrong fare\n\nHe charged me ₦2,000.\n\n" +
                "Trip: Terminus → Jos Main Market, Mon 22 Dec 9:14 AM, ride 3f2a1b2c\n" +
                "From: Amina Musa (passenger), 0803 123 4567",
            message,
        )
    }

    @Test
    fun withoutATripOrAName() {
        assertEquals("Tin Ride complaint · App problem\n\nIt froze.\nFrom: 0803 123 4567",
            SupportWhatsApp.complaint("App problem", "It froze.", null, null, null, "+2348031234567", lagos))
    }

    @Test
    fun theLinkOpensHqsChatWithTheMessageTypedIn() {
        assertEquals("https://wa.me/2348167717499", SupportWhatsApp.link())
        val link = SupportWhatsApp.link("Hi & bye\n₦")
        assertTrue(link.startsWith("https://wa.me/2348167717499?text="), link)
        assertEquals("https://wa.me/2348167717499?text=Hi%20%26%20bye%0A%E2%82%A6", link)
        assertEquals("0816 771 7499", SupportWhatsApp.displayNumber)
    }
}
