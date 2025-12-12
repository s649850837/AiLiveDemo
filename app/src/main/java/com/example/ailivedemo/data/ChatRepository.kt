package com.example.ailivedemo.data

import kotlinx.coroutines.flow.Flow

class ChatRepository(private val chatMessageDao: ChatMessageDao) {
    
    fun getMessagesByRoom(roomName: String): Flow<List<ChatMessage>> {
        return chatMessageDao.getMessagesByRoom(roomName)
    }
    
    suspend fun addMessage(message: ChatMessage) {
        chatMessageDao.insertMessage(message)
    }
    
    suspend fun clearRoom(roomName: String) {
        chatMessageDao.deleteMessagesByRoom(roomName)
    }
}
