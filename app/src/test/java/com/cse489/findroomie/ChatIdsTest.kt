package com.cse489.findroomie

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ChatIdsTest {

    @Test
    fun chatIdIsStableRegardlessOfArgumentOrder() {
        assertEquals(
            ChatIds.forParticipants("userB", "userA"),
            ChatIds.forParticipants("userA", "userB")
        )
        assertEquals("userA_userB", ChatIds.forParticipants("userB", "userA"))
    }

    @Test
    fun parsesAMalformedChatIdAsNull() {
        assertEquals(listOf("a", "b"), ChatIds.participantIds("a_b"))
        assertNull(ChatIds.participantIds("a_b_c"))
        assertNull(ChatIds.participantIds("_b"))
        assertNull(ChatIds.participantIds("a_"))
    }

    @Test
    fun resolvesTheOtherParticipant() {
        assertEquals("b", ChatIds.otherParticipant(listOf("a", "b"), "a"))
        assertEquals("a", ChatIds.otherParticipant(listOf("b", "a"), "b"))
        assertNull(ChatIds.otherParticipant(listOf("a"), "a"))
    }
}
