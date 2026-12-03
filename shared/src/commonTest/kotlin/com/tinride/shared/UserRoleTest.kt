package com.tinride.shared

import com.tinride.shared.data.local.model.User
import com.tinride.shared.data.local.model.UserRole
import kotlin.test.Test
import kotlin.test.assertEquals

class UserRoleTest {
    @Test
    fun knownRolesMapIgnoringCase() {
        assertEquals(UserRole.DRIVER, UserRole.from("driver"))
        assertEquals(UserRole.DRIVER, UserRole.from("DRIVER"))
        assertEquals(UserRole.ADMIN, UserRole.from(" Admin "))
        assertEquals(UserRole.PASSENGER, UserRole.from("PASSENGER"))
        assertEquals(UserRole.PARK, UserRole.from("park"))
    }

    @Test
    fun missingOrUnknownRoleIsPassenger() {
        assertEquals(UserRole.PASSENGER, User().userRole)
        assertEquals(UserRole.PASSENGER, UserRole.from("rider"))
    }
}
