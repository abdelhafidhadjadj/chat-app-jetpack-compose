package com.example.chatapp.data.model


import com.google.gson.annotations.SerializedName

// Request models
data class CreateUserRequest(
    val username: String
)

data class CreateRoomRequest(
    val name: String
)

data class SendMessageRequest(
    @SerializedName("room_id") val roomId: String,
    @SerializedName("sender_id") val senderId: String,
    val content: String,
    @SerializedName("encryption_type") val encryptionType: Int,
    @SerializedName("encryption_key") val encryptionKey: String
)

// Response models
data class UserResponse(
    val id: String,
    val username: String,
    @SerializedName("created_at") val createdAt: String
)

data class RoomResponse(
    val id: String,
    val name: String,
    @SerializedName("created_at") val createdAt: String
)

data class MessageResponse(
    val id: String,
    @SerializedName("room_id") val roomId: String,
    @SerializedName("sender_id") val senderId: String,
    val content: String,
    @SerializedName("encryption_type") val encryptionType: Int,
    @SerializedName("encryption_key") val encryptionKey: String,
    val timestamp: String
)