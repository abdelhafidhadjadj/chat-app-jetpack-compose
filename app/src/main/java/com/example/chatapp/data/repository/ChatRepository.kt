package com.example.chatapp.data.repository

import chat.Chat
import chat.ChatServiceGrpcKt
import com.example.chatapp.data.model.*
import com.example.chatapp.data.remote.GrpcClient
import com.example.chatapp.data.remote.GrpcClient.chatService
import com.example.chatapp.data.remote.JoinRoomRequestRest
import com.example.chatapp.data.remote.RestApiClient
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class ChatRepository {
    private val chatService: ChatServiceGrpcKt.ChatServiceCoroutineStub = GrpcClient.chatService
    private val apiService = RestApiClient.apiService

    // ===== REST API Methods =====

    suspend fun createUser(username: String): Result<User> {
        return try {
            val request = CreateUserRequest(username)
            val response = apiService.createUser(request)

            if (response.isSuccessful) {
                response.body()?.let { userResponse ->
                    Result.success(User(
                        id = userResponse.id,
                        username = userResponse.username
                    ))
                } ?: Result.failure(Exception("Empty response"))
            } else {
                Result.failure(Exception("Failed to create user: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun createRoom(roomName: String): Result<Room> {
        return try {
            val request = CreateRoomRequest(roomName)
            val response = apiService.createRoom(request)

            if (response.isSuccessful) {
                response.body()?.let { roomResponse ->
                    Result.success(Room(
                        id = roomResponse.id,
                        name = roomResponse.name
                    ))
                } ?: Result.failure(Exception("Empty response"))
            } else {
                Result.failure(Exception("Failed to create room: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getAllRooms(): Result<List<Room>> {
        return try {
            val response = apiService.getRooms()

            if (response.isSuccessful) {
                response.body()?.let { rooms ->
                    Result.success(rooms.map { roomResponse ->
                        Room(
                            id = roomResponse.id,
                            name = roomResponse.name
                        )
                    })
                } ?: Result.failure(Exception("Empty response"))
            } else {
                Result.failure(Exception("Failed to get rooms: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getRoomMembers(roomId: String): Result<List<String>> {
        return try {
            val response = apiService.getRoomMembers(roomId)

            if (response.isSuccessful) {
                response.body()?.let { members ->
                    Result.success(members.map { it.user_id })
                } ?: Result.failure(Exception("Empty response"))
            } else {
                Result.failure(Exception("Failed to get members: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun joinRoomRest(roomId: String, userId: String): Result<Boolean> {
        return try {
            val request = JoinRoomRequestRest(userId)
            val response = apiService.joinRoom(roomId, request)

            if (response.isSuccessful) {
                Result.success(true)
            } else {
                Result.failure(Exception("Failed to join room: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ===== gRPC Methods =====

    suspend fun joinRoom(roomId: String, userId: String): Result<Boolean> {
        return try {
            val request = Chat.JoinRoomRequest.newBuilder()
                .setRoomId(roomId)
                .setUserId(userId)
                .build()

            val response = chatService.joinRoom(request)
            if (response.success) {
                Result.success(true)
            } else {
                Result.failure(Exception(response.error))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun sendMessage(
        roomId: String,
        sender: String,
        senderName: String,
        content: String,
        encryptionType: EncryptionType,
        encryptionKey: String
    ): Result<String> {
        return try {
            val protoEncType = when (encryptionType) {
                EncryptionType.NONE -> Chat.EncryptionType.NONE
                EncryptionType.CAESAR -> Chat.EncryptionType.CAESAR
                EncryptionType.VIGENERE -> Chat.EncryptionType.VIGENERE
                EncryptionType.TRANSPOSITION -> Chat.EncryptionType.TRANSPOSITION
            }

            val request = Chat.SendMessageRequest.newBuilder()
                .setRoomId(roomId)
                .setSender(sender)
                .setSenderName(senderName)
                .setContent(content)
                .setEncryptionType(protoEncType)
                .setEncryptionKey(encryptionKey)
                .build()

            val response = chatService.sendMessage(request)
            if (response.success) {
                Result.success(response.messageId)
            } else {
                Result.failure(Exception(response.error))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getMessages(roomId: String, limit: Int = 50): Result<List<Message>> {
        return try {
            val request = Chat.GetMessagesRequest.newBuilder()
                .setRoomId(roomId)
                .setLimit(limit)
                .setSinceTimestamp(0)
                .build()

            val response = chatService.getMessages(request)
            val messages = response.messagesList.map { msg ->
                Message(
                    id = msg.id,
                    sender = msg.sender,
                    senderName = msg.senderName, // Default, will be updated
                    content = msg.content,
                    encryptionType = mapEncryptionType(msg.encryptionType),
                    timestamp = msg.timestamp
                )
            }
            Result.success(messages)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun streamMessages(roomId: String): Flow<Message> {
        val request = Chat.StreamMessagesRequest.newBuilder()
            .setRoomId(roomId)
            .build()

        return chatService.streamMessages(request).map { msg ->
            Message(
                id = msg.id,
                sender = msg.sender,
                senderName = msg.senderName, // Default, will be updated
                content = msg.content,
                encryptionType = mapEncryptionType(msg.encryptionType),
                timestamp = msg.timestamp
            )
        }
    }

    // ===== Typing Indicator Methods =====

    suspend fun sendTyping(
        roomId: String,
        userId: String,
        username: String,
        isTyping: Boolean
    ): Result<Boolean> {
        return try {
            val request = Chat.TypingRequest.newBuilder()
                .setRoomId(roomId)
                .setUserId(userId)
                .setUsername(username)
                .setIsTyping(isTyping)
                .build()

            chatService.sendTyping(request)
            Result.success(true)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun streamTyping(roomId: String): Flow<TypingEvent> {
        val request = Chat.StreamTypingRequest.newBuilder()
            .setRoomId(roomId)
            .build()

        return chatService.streamTyping(request).map { response ->
            TypingEvent(
                userId = response.userId,
                username = response.username,
                isTyping = response.isTyping
            )
        }
    }

    // ===== Helper Methods =====

    private fun mapEncryptionType(protoType: Chat.EncryptionType): EncryptionType {
        return when (protoType) {
            Chat.EncryptionType.NONE -> EncryptionType.NONE
            Chat.EncryptionType.CAESAR -> EncryptionType.CAESAR
            Chat.EncryptionType.VIGENERE -> EncryptionType.VIGENERE
            Chat.EncryptionType.TRANSPOSITION -> EncryptionType.TRANSPOSITION
            else -> EncryptionType.NONE
        }
    }


    suspend fun markAsRead(messageId: String, userId: String): Result<Boolean> {
        return try {
            val request = Chat.MarkAsReadRequest.newBuilder()
                .setMessageId(messageId)
                .setUserId(userId)
                .build()

            val response = GrpcClient.chatService.markAsRead(request)
            if (response.success) {
                Result.success(true)
            } else {
                Result.failure(Exception(response.error))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun streamReadReceipts(roomId: String): Flow<ReadReceiptEvent> {
        val request = Chat.StreamReadReceiptsRequest.newBuilder()
            .setRoomId(roomId)
            .build()

        return GrpcClient.chatService.streamReadReceipts(request).map { receipt ->
            ReadReceiptEvent(
                messageId = receipt.messageId,
                userId = receipt.userId,
                readAt = receipt.readAt
            )
        }
    }


}

// Data class for typing events
data class TypingEvent(
    val userId: String,
    val username: String,
    val isTyping: Boolean
)





data class ReadReceiptEvent(
    val messageId: String,
    val userId: String,
    val readAt: Long
)

