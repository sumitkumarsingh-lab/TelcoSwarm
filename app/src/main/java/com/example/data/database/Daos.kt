package com.example.data.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ChatDao {
    @Query("SELECT * FROM chat_messages ORDER BY timestamp ASC")
    fun getAllMessagesFlow(): Flow<List<ChatMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: ChatMessageEntity)

    @Query("DELETE FROM chat_messages")
    suspend fun clearAllMessages()
}

@Dao
interface SessionDao {
    @Query("SELECT * FROM session_status WHERE id = 'active_session' LIMIT 1")
    fun getSessionStateFlow(): Flow<SessionStateEntity?>

    @Query("SELECT * FROM session_status WHERE id = 'active_session' LIMIT 1")
    suspend fun getSessionStateOnce(): SessionStateEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSessionState(state: SessionStateEntity)

    @Query("DELETE FROM session_status")
    suspend fun clearSessionState()
}

@Dao
interface ConfigDao {
    @Query("SELECT * FROM system_configs WHERE id = 1 LIMIT 1")
    fun getConfigFlow(): Flow<SystemConfigEntity?>

    @Query("SELECT * FROM system_configs WHERE id = 1 LIMIT 1")
    suspend fun getConfigOnce(): SystemConfigEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertConfig(config: SystemConfigEntity)
}
