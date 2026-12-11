package com.cse489.findroomie

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ValidationTest {

    @Test
    fun acceptsCommonEmailAddresses() {
        assertTrue(Validation.isValidEmail("riyad@example.com"))
        assertTrue(Validation.isValidEmail("a.b+c@example.co.uk"))
        assertTrue(Validation.isValidEmail("  user@example.com  "))
    }

    @Test
    fun rejectsMalformedEmailAddresses() {
        assertFalse(Validation.isValidEmail(""))
        assertFalse(Validation.isValidEmail("nope"))
        assertFalse(Validation.isValidEmail("a@b"))
        assertFalse(Validation.isValidEmail("two words@example.com"))
    }

    @Test
    fun parsesOnlyPositiveWholeRentValues() {
        assertEquals(8000, Validation.parseRent("8000")!!)
        assertEquals(500, Validation.parseRent(" 500 ")!!)
        assertEquals(1, Validation.parseRent("1")!!)
        assertNull(Validation.parseRent(""))
        assertNull(Validation.parseRent("0"))
        assertNull(Validation.parseRent("-100"))
        assertNull(Validation.parseRent("12.5"))
        assertNull(Validation.parseRent("12a"))
        assertNull(Validation.parseRent("1000001"))
    }

    @Test
    fun enforcesPasswordAndNameLengths() {
        assertTrue(Validation.isValidPassword("12345678"))
        assertFalse(Validation.isValidPassword("1234567"))
        assertTrue(Validation.isValidName("Jo"))
        assertFalse(Validation.isValidName(" J "))
    }

    @Test
    fun locationMatchingIsCaseInsensitiveAndSupportsPartialText() {
        assertTrue(Validation.locationMatches("Dhaka", "dha"))
        assertTrue(Validation.locationMatches("Chattogram", ""))
        assertFalse(Validation.locationMatches("Dhaka", "Sylhet"))
    }

    @Test
    fun filtersByLocationAndBudgetThenSortsByRent() {
        val rooms = listOf(
            Room(rent = 12000, location = "Dhaka", providerId = "a"),
            Room(rent = 8000, location = "Dhaka", providerId = "b"),
            Room(rent = 5000, location = "Sylhet", providerId = "c"),
            Room(rent = 9000, location = "Dhaka", providerId = "d")
        )

        val filtered = Validation.filterRooms(rooms, "dha", 10000)

        assertEquals(2, filtered.size)
        assertEquals(listOf(8000, 9000), filtered.map { it.rent })
    }

    @Test
    fun keepsAllMatchingRoomsWhenNoBudgetIsSet() {
        val rooms = listOf(
            Room(rent = 3000, location = "Dhaka", providerId = "a"),
            Room(rent = 4000, location = "Dhaka", providerId = "b")
        )

        val filtered = Validation.filterRooms(rooms, "DHAKA", null)

        assertEquals(listOf(3000, 4000), filtered.map { it.rent })
    }

    @Test
    fun validatesPreferencesAndMessageBounds() {
        assertTrue(Validation.isValidPreferences("a".repeat(300)))
        assertFalse(Validation.isValidPreferences("a".repeat(301)))
        assertFalse(Validation.isValidMessage("   "))
        assertTrue(Validation.isValidMessage("ok"))
        assertFalse(Validation.isValidMessage("a".repeat(2001)))
    }
}
