package com.tinride.admin

import com.tinride.admin.api.ratingText
import kotlin.test.Test
import kotlin.test.assertEquals

class RatingTextTest {
    @Test
    fun oneDecimalOrADash() {
        assertEquals("4.9", ratingText(4.94))
        assertEquals("5.0", ratingText(4.96))
        assertEquals("2.8", ratingText(2.8))
        assertEquals("—", ratingText(null))
    }
}
