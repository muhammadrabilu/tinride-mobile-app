package com.tinride.shared

import com.tinride.shared.ui.component.isNigerianMobile
import com.tinride.shared.ui.component.limitPhoneInput
import com.tinride.shared.ui.component.nigerianMobileError
import com.tinride.shared.ui.component.nigerianPhoneNumber
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class NigerianPhoneTest {
    @Test
    fun acceptsMobileNumbersHoweverTheyAreTyped() {
        listOf("0803 123 4567", "803 123 4567", "08031234567", "+234 803 123 4567", "2348031234567",
            "0701 234 5678", "0810 000 0000", "0905 555 1234", "0913 111 2222", "0712 345 6789").forEach {
            assertTrue(isNigerianMobile(it), it)
            assertNull(nigerianMobileError(it), it)
        }
    }

    @Test
    fun rejectsShortLongAndNonMobileNumbers() {
        listOf("", "0803 123 456", "0803 123 45678", "0603 123 4567", "0823 123 4567", "0123 456 7890", "1234567890").forEach {
            assertFalse(isNigerianMobile(it), it)
            assertNotNull(nigerianMobileError(it), it)
        }
    }

    @Test
    fun buildsTheInternationalNumber() {
        assertEquals("+2348031234567", nigerianPhoneNumber("0803 123 4567"))
        assertEquals("+2348031234567", nigerianPhoneNumber("803 123 4567"))
        assertEquals("+2348031234567", nigerianPhoneNumber("+234 803 123 4567"))
    }

    @Test
    fun phoneFieldStopsAtTwelveDigits() {
        assertEquals("0803 123 4567", limitPhoneInput("0803 123 4567"))
        assertEquals("080312345678", limitPhoneInput("0803123456789999"))
        assertEquals("0803 123 45678", limitPhoneInput("0803 123 45678 9"))
        assertEquals("08031234567", limitPhoneInput("abc0803-123-4567"))
    }

    @Test
    fun pastedCountryCodeBecomesTheLocalNumber() {
        assertEquals("0803 123 4567", limitPhoneInput("+234 803 123 4567"))
        assertEquals("08031234567", limitPhoneInput("2348031234567"))
        assertNull(nigerianMobileError(limitPhoneInput("+234 803 123 4567")))
    }
}
