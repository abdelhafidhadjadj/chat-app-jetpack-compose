package com.example.chatapp.data.model


data class Message(
    val id: String,
    val sender: String,
    val senderName: String = "",
    val content: String,
    val encryptionType: EncryptionType,
    val timestamp: Long,
    val isOwn: Boolean = false,
    val isRead: Boolean = false,
    val readBy: Set<String> = emptySet()
)

enum class EncryptionType(val value: Int, val displayName: String) {
    NONE(0, "Aucun"),
    CAESAR(1, "Caesar"),
    VIGENERE(2, "Vigenère"),
    TRANSPOSITION(3, "Transposition")
}