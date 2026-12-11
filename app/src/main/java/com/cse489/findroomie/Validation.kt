package com.cse489.findroomie

/**
 * Pure, Android-independent rules used by the UI and covered by JVM unit tests.
 */
object Validation {
    const val MIN_PASSWORD_LENGTH = 8
    const val MIN_NAME_LENGTH = 2
    const val MAX_RENT = 1_000_000
    const val MAX_LOCATION_LENGTH = 80
    const val MAX_PREFERENCES_LENGTH = 300
    const val MAX_MESSAGE_LENGTH = 2_000

    private val EMAIL_PATTERN = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

    fun isValidEmail(email: String): Boolean = EMAIL_PATTERN.matches(email.trim())

    fun isValidName(name: String): Boolean = name.trim().length >= MIN_NAME_LENGTH

    fun isValidPassword(password: String): Boolean = password.length >= MIN_PASSWORD_LENGTH

    /** Returns null when the value is not a whole number in 1..[MAX_RENT]. */
    fun parseRent(raw: String): Int? {
        val value = raw.trim()
        if (value.isEmpty() || value.length > 7 || !value.all { it.isDigit() }) return null
        return value.toIntOrNull()?.takeIf { it in 1..MAX_RENT }
    }

    fun isValidLocation(location: String): Boolean =
        location.trim().length in 1..MAX_LOCATION_LENGTH

    fun isValidPreferences(preferences: String): Boolean =
        preferences.trim().length <= MAX_PREFERENCES_LENGTH

    fun isValidMessage(message: String): Boolean =
        message.isNotBlank() && message.length <= MAX_MESSAGE_LENGTH

    fun locationMatches(location: String, query: String): Boolean {
        val trimmed = query.trim()
        return trimmed.isEmpty() || location.contains(trimmed, ignoreCase = true)
    }

    /** Case-insensitive location match plus an optional maximum rent, sorted by rent. */
    fun filterRooms(rooms: List<Room>, locationQuery: String, maxRent: Int?): List<Room> =
        rooms.asSequence()
            .filter { locationMatches(it.location, locationQuery) }
            .filter { maxRent == null || it.rent <= maxRent }
            .sortedBy { it.rent }
            .toList()
}
