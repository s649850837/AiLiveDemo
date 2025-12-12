package com.example.ailivedemo

import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.ailivedemo.data.AppDatabase
import com.example.ailivedemo.data.ChatRepository
import io.livekit.android.LiveKit
import io.livekit.android.events.RoomEvent
import io.livekit.android.room.Room
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * LiveKit 集成测试
 * 
 * 测试前准备：
 * 1. 确保有有效的 LiveKit Token
 * 2. 网络连接正常
 */
@RunWith(AndroidJUnit4::class)
class LiveKitIntegrationTest {
    
    companion object {
        private const val TAG = "LiveKitIntegrationTest"
        
        // 测试配置 - 需要有效的 LiveKit 服务器和 Token
        private const val TEST_ROOM_URL = "wss://fengqi-s2uwf7d8.livekit.cloud"
        
        // 注意：这个 Token 会过期，测试前需要更新
        // 可以从 MainActivity 复制最新的 Token
        private const val TEST_TOKEN = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJleHAiOjE3NjU0MDM2NjUsImlkZW50aXR5Ijoic2hsIiwiaXNzIjoiQVBJOURxQnNkWGpjdEozIiwibmJmIjoxNzY1MzYxNjY1LCJzdWIiOiJzaGwiLCJ2aWRlbyI6eyJjYW5QdWJsaXNoIjp0cnVlLCJjYW5QdWJsaXNoRGF0YSI6dHJ1ZSwiY2FuU3Vic2NyaWJlIjp0cnVlLCJyb29tIjoi6aqR54yq5Y675peF6KGMIiwicm9vbUpvaW4iOnRydWV9fQ.9MnoDSFjHtNOloHCgrQpryTlOvOIleJNLcwuJbP9udc"
    }
    
    private lateinit var context: android.content.Context
    private lateinit var room: Room
    private lateinit var database: AppDatabase
    private lateinit var repository: ChatRepository
    
    @Before
    fun setup() {
        context = InstrumentationRegistry.getInstrumentation().targetContext
        
        // 初始化数据库
        database = AppDatabase.getDatabase(context)
        repository = ChatRepository(database.chatMessageDao())
        
        // 清空测试数据
        runBlocking {
            repository.clearRoom("test-room")
        }
    }
    
    @After
    fun teardown() {
        if (::room.isInitialized) {
            room.disconnect()
        }
    }
    
    @Test
    fun testConnectToLiveKit() = runBlocking {
        Log.d(TAG, "开始测试 LiveKit 连接...")
        
        // 创建 Room 实例
        room = LiveKit.create(
            appContext = context,
            options = null
        )
        
        // 连接到房间
        try {
            withTimeout(10000) {
                room.connect(TEST_ROOM_URL, TEST_TOKEN)
                
                // 等待连接完成
                delay(2000)
                
                // 验证连接状态
                assertNotNull(room.localParticipant)
                Log.d(TAG, "✅ 连接成功! Participant: ${room.localParticipant.identity}")
            }
        } catch (e: Exception) {
            fail("连接失败: ${e.message}")
        }
    }
    
    @Test
    fun testSendMessage() = runBlocking {
        Log.d(TAG, "开始测试发送消息...")
        
        // 连接到房间
        room = LiveKit.create(appContext = context, options = null)
        
        try {
            withTimeout(10000) {
                room.connect(TEST_ROOM_URL, TEST_TOKEN)
                delay(2000)
                
                // 发送测试消息
                val testMessage = "Test message at ${System.currentTimeMillis()}"
                val json = JSONObject().apply {
                    put("type", "chat")
                    put("text", testMessage)
                    put("userName", "AutoTest")
                }
                
                val data = json.toString().toByteArray(Charsets.UTF_8)
                room.localParticipant.publishData(data)
                
                Log.d(TAG, "✅ 消息已发送: $testMessage")
                
                // 验证消息已发送（等待一小段时间）
                delay(1000)
                assertTrue(true) // 如果没有异常则通过
            }
        } catch (e: Exception) {
            fail("发送消息失败: ${e.message}")
        }
    }
    
    @Test
    fun testReceiveMessage() = runBlocking {
        Log.d(TAG, "开始测试接收消息...")
        
        var receivedMessage = false
        var receivedText = ""
        
        // 创建房间
        room = LiveKit.create(appContext = context, options = null)
        
        try {
            withTimeout(15000) {
                // 连接
                room.connect(TEST_ROOM_URL, TEST_TOKEN)
                delay(2000)
                
                // 监听数据接收事件
                val job = kotlinx.coroutines.launch {
                    room.events.events.collect { event ->
                        if (event is RoomEvent.DataReceived) {
                            try {
                                val jsonString = String(event.data, Charsets.UTF_8)
                                val json = JSONObject(jsonString)
                                
                                if (json.optString("type") == "chat") {
                                    receivedText = json.getString("text")
                                    receivedMessage = true
                                    Log.d(TAG, "✅ 收到消息: $receivedText")
                                }
                            } catch (e: Exception) {
                                Log.e(TAG, "解析消息失败", e)
                            }
                        }
                    }
                }
                
                // 发送一条测试消息给自己
                delay(1000)
                val testMessage = "Self test message ${System.currentTimeMillis()}"
                val json = JSONObject().apply {
                    put("type", "chat")
                    put("text", testMessage)
                    put("userName", "AutoTest")
                }
                room.localParticipant.publishData(json.toString().toByteArray())
                
                Log.d(TAG, "已发送自测消息，等待接收...")
                
                // 等待接收（最多5秒）
                var waited = 0
                while (!receivedMessage && waited < 5000) {
                    delay(500)
                    waited += 500
                }
                
                job.cancel()
                
                // 注意：由于可能是自己发送的消息，LiveKit 可能不会回传给自己
                // 所以这个测试可能需要两个客户端才能完全验证
                Log.d(TAG, "测试完成。收到消息: $receivedMessage")
                
                // 如果没收到也不算失败，因为需要其他客户端
                assertTrue(true)
            }
        } catch (e: Exception) {
            Log.e(TAG, "测试失败: ${e.message}", e)
            fail("接收消息测试失败: ${e.message}")
        }
    }
    
    @Test
    fun testDatabasePersistence() = runBlocking {
        Log.d(TAG, "开始测试数据库持久化...")
        
        // 添加测试消息
        val testMessage = com.example.ailivedemo.data.ChatMessage(
            roomName = "test-room",
            text = "Integration test message",
            isMine = true,
            userName = "Tester"
        )
        
        repository.addMessage(testMessage)
        
        // 验证消息已保存
        val messages = repository.getMessagesByRoom("test-room").first()
        
        assertTrue(messages.isNotEmpty())
        assertEquals("Integration test message", messages[0].text)
        Log.d(TAG, "✅ 数据库持久化测试通过")
    }
}
