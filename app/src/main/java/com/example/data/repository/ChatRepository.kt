package com.example.data.repository

import com.example.data.api.ChatRequest
import com.example.data.api.ChatResponse
import com.example.data.api.ChatService
import com.example.data.database.AppDatabase
import com.example.data.database.ChatMessageEntity
import com.example.data.database.SessionStateEntity
import com.example.data.database.SystemConfigEntity
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.flow.Flow
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.TimeUnit

class ChatRepository(private val db: AppDatabase) {

    private val chatDao = db.chatDao()
    private val sessionDao = db.sessionDao()
    private val configDao = db.configDao()

    val allMessagesFlow: Flow<List<ChatMessageEntity>> = chatDao.getAllMessagesFlow()
    val sessionStateFlow: Flow<SessionStateEntity?> = sessionDao.getSessionStateFlow()
    val configFlow: Flow<SystemConfigEntity?> = configDao.getConfigFlow()

    // Caching strategies for optimized lifecycle and connection performance
    private var cachedService: ChatService? = null
    private var cachedBaseUrl: String? = null

    /**
     * Obtains the Retrofit Service dynamically using the persisted IP/Port.
     * Prevents rebuilding okHttpClient or Moshi on consecutive calls unless the config has changed.
     */
    private suspend fun getChatService(): ChatService {
        val config = configDao.getConfigOnce() ?: SystemConfigEntity()
        val formattedBaseUrl = "http://${config.serverIp}:${config.serverPort}/"
        
        if (cachedService != null && cachedBaseUrl == formattedBaseUrl) {
            return cachedService!!
        }

        val logger = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BODY
        }

        val okHttpClient = OkHttpClient.Builder()
            .addInterceptor(logger)
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(12, TimeUnit.SECONDS)
            .writeTimeout(12, TimeUnit.SECONDS)
            .build()

        val moshi = Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()

        val retrofit = Retrofit.Builder()
            .baseUrl(formattedBaseUrl)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()

        val service = retrofit.create(ChatService::class.java)
        cachedService = service
        cachedBaseUrl = formattedBaseUrl
        return service
    }

    /**
     * Persists new server configuration and invalidates dynamic client cache.
     */
    suspend fun saveConfig(ip: String, port: String) {
        configDao.insertConfig(SystemConfigEntity(serverIp = ip, serverPort = port))
        cachedService = null
        cachedBaseUrl = null
    }

    /**
     * Sends message asynchronously.
     * Instantly persists User messages in DB, issues POST, persists responses, and synchronizes memory context.
     */
    suspend fun sendMessage(message: String): ChatResponse {
        val currentSession = sessionDao.getSessionStateOnce()?.sessionContext ?: emptyMap()
        
        // 1. Immediately cache user input to Room DB so it shows up in UI immediately (Optimized user experience)
        val userMessage = ChatMessageEntity(
            sender = "user",
            agentName = "You",
            text = message
        )
        chatDao.insertMessage(userMessage)

        try {
            // 2. Fetch client service lazily from caching provider
            val service = getChatService()
            val request = ChatRequest(message = message, session_context = currentSession)
            
            // 3. Make the API dispatch
            val response = service.sendMessage(request)
            
            // 4. Save agent's reply to local cache
            val agentMessage = ChatMessageEntity(
                sender = "agent",
                agentName = response.active_agent,
                text = response.response_text
            )
            chatDao.insertMessage(agentMessage)

            // 5. Sync the updated payload state internally
            sessionDao.insertSessionState(
                SessionStateEntity(sessionContext = response.session_context)
            )

            return response
        } catch (e: Exception) {
            // 6. Gracefully handle offline / connection exceptions
            val connectionErrorMsg = "System Connection Warning: Unable to connect to FastAPI endpoint. " +
                    "Make sure your server is running on 'http://${cachedBaseUrl?.substringAfter("://")?.substringBefore("/") ?: "10.0.2.2:8000"}' " +
                    "and your Android is on the same local Wi-Fi lane. Error: ${e.localizedMessage}"
                    
            val diagnosticMsg = ChatMessageEntity(
                sender = "agent",
                agentName = "System Supervisor",
                text = connectionErrorMsg
            )
            chatDao.insertMessage(diagnosticMsg)
            
            return ChatResponse(
                active_agent = "System Supervisor",
                response_text = connectionErrorMsg,
                session_context = currentSession
            )
        }
    }

    /**
     * Erases historical chat lists and state context.
     */
    suspend fun clearHistory() {
        chatDao.clearAllMessages()
        sessionDao.clearSessionState()
    }
}
