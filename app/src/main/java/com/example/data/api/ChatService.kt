package com.example.data.api

import retrofit2.http.Body
import retrofit2.http.POST

interface ChatService {
    @POST("chat")
    suspend fun sendMessage(@Body request: ChatRequest): ChatResponse
}
