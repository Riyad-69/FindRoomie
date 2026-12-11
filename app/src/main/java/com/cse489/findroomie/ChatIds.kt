package com.cse489.findroomie

/**
 * A conversation is identified by its two participant UIDs in a stable order,
 * so both people resolve to the same Firestore document.
 */
object ChatIds {
    fun forParticipants(firstUserId: String, secondUserId: String): String {
        require(firstUserId.isNotBlank()) { "first user id is blank" }
        require(secondUserId.isNotBlank()) { "second user id is blank" }
        val (first, second) =
            if (firstUserId <= secondUserId) firstUserId to secondUserId
            else secondUserId to firstUserId
        return "${first}_${second}"
    }

    /** Parses the two UIDs out of a chat document id, or null when it is malformed. */
    fun participantIds(chatId: String): List<String>? {
        val parts = chatId.split("_")
        return if (parts.size == 2 && parts.all { it.isNotBlank() }) parts else null
    }

    fun otherParticipant(participants: List<String>, currentUserId: String): String? =
        participants.firstOrNull { it != currentUserId }
}
