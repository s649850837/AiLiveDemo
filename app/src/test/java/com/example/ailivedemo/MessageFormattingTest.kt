package com.example.ailivedemo

import com.example.ailivedemo.data.ChatMessage
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class MessageFormattingTest {
    
    @Test
    fun testMessageToJsonFormat() {
        // Given
        val text = "Hello World"
        val userName = "TestUser"
        
        // When
        val json = JSONObject().apply {
            put("type", "chat")
            put("text", text)
            put("userName", userName)
        }
        
        // Then
        assertEquals("chat", json.getString("type"))
        assertEquals("Hello World", json.getString("text"))
        assertEquals("TestUser", json.getString("userName"))
    }
    
    @Test
    fun testJsonToMessage() {
        // Given
        val jsonString = """{"type":"chat","text":"Hello","userName":"User1"}"""
        
        // When
        val json = JSONObject(jsonString)
        val messageType = json.optString("type", "")
        val text = json.getString("text")
        val userName = json.optString("userName", "Unknown")
        
        // Then
        assertEquals("chat", messageType)
        assertEquals("Hello", text)
        assertEquals("User1", userName)
    }
    
    @Test
    fun testChatMessageCreation() {
        // Given
        val roomName = "test-room"
        val text = "Test message"
        val userName = "TestUser"
        
        // When
        val message = ChatMessage(
            roomName = roomName,
            text = text,
            isMine = true,
            userName = userName
        )
        
        // Then
        assertEquals(roomName, message.roomName)
        assertEquals(text, message.text)
        assertTrue(message.isMine)
        assertEquals(userName, message.userName)
        assertTrue(message.timestamp > 0)
    }
    
    @Test
    fun testEmptyMessageHandling() {
        // Given
        val emptyText = ""
        
        // When
        val message = ChatMessage(
            roomName = "test-room",
            text = emptyText,
            isMine = true,
            userName = "User"
        )
        
        // Then
        assertEquals("", message.text)
    }
    
    @Test
    fun testSpecialCharactersInMessage() {
        // Given
        val specialText = "Hello! 🎉 Testing <>&\"'"
        
        // When
        val json = JSONObject().apply {
            put("type", "chat")
            put("text", specialText)
            put("userName", "User")
        }
        val jsonString = json.toString()
        val parsedJson = JSONObject(jsonString)
        
        // Then
        assertEquals(specialText, parsedJson.getString("text"))
    }
}
