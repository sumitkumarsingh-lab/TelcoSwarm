package com.example.data.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "chat_messages")
data class ChatMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val sender: String, // "user" or "agent"
    val agentName: String, // Name of agent e.g. "Sales & Onboarding Team"
    val text: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "session_status")
data class SessionStateEntity(
    @PrimaryKey val id: String = "active_session",
    val sessionContext: Map<String, Any>? = null,
    val lastUpdated: Long = System.currentTimeMillis()
)

@Entity(tableName = "system_configs")
data class SystemConfigEntity(
    @PrimaryKey val id: Int = 1,
    val serverIp: String = "10.0.2.2", // Standard localhost mapping for Android Emulators
    val serverPort: String = "8000"
)
