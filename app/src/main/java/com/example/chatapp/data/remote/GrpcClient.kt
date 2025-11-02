package com.example.chatapp.data.remote

import chat.ChatServiceGrpcKt
import io.grpc.ManagedChannel
import io.grpc.ManagedChannelBuilder

object GrpcClient {
    // CHANGEZ CETTE IP PAR VOTRE IP LOCALE!
    // Pour trouver votre IP: ipconfig dans cmd
    private const val HOST = "192.168.100.12" // ← MODIFIEZ ICI
    private const val PORT = 50051

    private val channel: ManagedChannel by lazy {
        ManagedChannelBuilder
            .forAddress(HOST, PORT)
            .usePlaintext()
            .build()
    }

    val chatService: ChatServiceGrpcKt.ChatServiceCoroutineStub by lazy {
        ChatServiceGrpcKt.ChatServiceCoroutineStub(channel)
    }

    fun shutdown() {
        channel.shutdown()
    }
}