package com.example.ailivedemo.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ChatMessageDao {
    @Query("SELECT * FROM chat_messages WHERE room_name = :roomName ORDER BY timestamp ASC")
    fun getMessagesByRoom(roomName: String): Flow<List<ChatMessage>>
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: ChatMessage)
    
    @Query("DELETE FROM chat_messages WHERE room_name = :roomName")
    suspend fun deleteMessagesByRoom(roomName: String)
    
    @Query("DELETE FROM chat_messages")
    suspend fun deleteAllMessages()
}
