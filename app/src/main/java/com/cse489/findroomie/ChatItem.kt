package com.cse489.findroomie

data class ChatItem(
    val chatId: String = "",
    val otherUserId: String = "",
    var otherUserName: String = "",
    var lastMessage: String = "",
    var lastMessageAt: Long = 0L
)
