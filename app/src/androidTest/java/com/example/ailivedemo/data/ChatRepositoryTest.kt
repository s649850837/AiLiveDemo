package com.example.ailivedemo.data

import android.content.Context
import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ChatRepositoryTest {
    
    @get:Rule
    val instantTaskExecutorRule = InstantTaskExecutorRule()
    
    private lateinit var database: AppDatabase
    private lateinit var dao: ChatMessageDao
    private lateinit var repository: ChatRepository
    
    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(
            context,
            AppDatabase::class.java
        ).allowMainThreadQueries().build()
        
        dao = database.chatMessageDao()
        repository = ChatRepository(dao)
    }
    
    @After
    fun teardown() {
        database.close()
    }
    
    @Test
    fun testAddMessage() = runTest {
        // Given
        val message = ChatMessage(
            roomName = "test-room",
            text = "Hello World",
            isMine = true,
            userName = "TestUser"
        )
        
        // When
        repository.addMessage(message)
        
        // Then
        val messages = repository.getMessagesByRoom("test-room").first()
        assertEquals(1, messages.size)
        assertEquals("Hello World", messages[0].text)
        assertEquals("TestUser", messages[0].userName)
    }
    
    @Test
    fun testGetMessagesByRoom() = runTest {
        // Given
        val message1 = ChatMessage(
            roomName = "room1",
            text = "Message 1",
            isMine = true,
            userName = "User1"
        )
        val message2 = ChatMessage(
            roomName = "room2",
            text = "Message 2",
            isMine = false,
            userName = "User2"
        )
        
        repository.addMessage(message1)
        repository.addMessage(message2)
        
        // When
        val room1Messages = repository.getMessagesByRoom("room1").first()
        val room2Messages = repository.getMessagesByRoom("room2").first()
        
        // Then
        assertEquals(1, room1Messages.size)
        assertEquals(1, room2Messages.size)
        assertEquals("Message 1", room1Messages[0].text)
        assertEquals("Message 2", room2Messages[0].text)
    }
    
    @Test
    fun testClearRoom() = runTest {
        // Given
        val message1 = ChatMessage(
            roomName = "test-room",
            text = "Message 1",
            isMine = true,
            userName = "User1"
        )
        val message2 = ChatMessage(
            roomName = "test-room",
            text = "Message 2",
            isMine = true,
            userName = "User1"
        )
        
        repository.addMessage(message1)
        repository.addMessage(message2)
        
        // When
        repository.clearRoom("test-room")
        
        // Then
        val messages = repository.getMessagesByRoom("test-room").first()
        assertEquals(0, messages.size)
    }
    
    @Test
    fun testMessagesOrderedByTimestamp() = runTest {
        // Given - 添加三条消息
        val message1 = ChatMessage(
            roomName = "test-room",
            text = "First",
            isMine = true,
            userName = "User",
            timestamp = System.currentTimeMillis()
        )
        
        Thread.sleep(10) // 确保时间戳不同
        
        val message2 = ChatMessage(
            roomName = "test-room",
            text = "Second",
            isMine = true,
            userName = "User",
            timestamp = System.currentTimeMillis()
        )
        
        Thread.sleep(10)
        
        val message3 = ChatMessage(
            roomName = "test-room",
            text = "Third",
            isMine = true,
            userName = "User",
            timestamp = System.currentTimeMillis()
        )
        
        repository.addMessage(message1)
        repository.addMessage(message2)
        repository.addMessage(message3)
        
        // When
        val messages = repository.getMessagesByRoom("test-room").first()
        
        // Then - 验证按时间戳升序排列
        assertEquals(3, messages.size)
        assertEquals("First", messages[0].text)
        assertEquals("Second", messages[1].text)
        assertEquals("Third", messages[2].text)
    }
}
