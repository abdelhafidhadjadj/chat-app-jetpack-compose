package com.example.chatapp.data.remote

import com.example.chatapp.data.model.*
import retrofit2.Response
import retrofit2.http.*

interface ChatApiService {
    @POST("api/users")
    suspend fun createUser(@Body request: CreateUserRequest): Response<UserResponse>

    @POST("api/rooms")
    suspend fun createRoom(@Body request: CreateRoomRequest): Response<RoomResponse>

    @GET("api/rooms")  // ← NOUVELLE ROUTE
    suspend fun getRooms(): Response<List<RoomResponse>>

    @GET("api/rooms/{roomId}/members")
    suspend fun getRoomMembers(@Path("roomId") roomId: String): Response<List<RoomMemberResponse>>

    @POST("api/rooms/{roomId}/join")
    suspend fun joinRoom(
        @Path("roomId") roomId: String,
        @Body request: JoinRoomRequestRest
    ): Response<Map<String, String>>
}

data class JoinRoomRequestRest(
    val user_id: String
)

data class RoomMemberResponse(
    val room_id: String,
    val user_id: String,
    val joined_at: String
)