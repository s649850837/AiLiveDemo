package com.example.ailivedemo

import android.app.Application
import android.util.Log
import io.livekit.android.LiveKit
import io.livekit.android.events.RoomEvent
import io.livekit.android.room.Room
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONObject

/**
 * LiveKit 自动化测试工具
 * 
 * 使用方法：在 BaseApplication.onCreate() 中调用 AutoTestHelper.runTests(this)
 */
object AutoTestHelper {
    
    private const val TAG = "AutoTestHelper"
    
    // 测试配置
    private const val TEST_ROOM_URL = "wss://fengqi-s2uwf7d8.livekit.cloud"
    
    // Token 已更新 (2025-12-11)
    private const val TEST_TOKEN = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJleHAiOjE3NjYyNjg1OTIsImlkZW50aXR5Ijoic2hsLXRlc3QiLCJpc3MiOiJBUEk5RHFCc2RYamN0SjMiLCJuYmYiOjE3NjUzNjg1OTIsInN1YiI6InNobC10ZXN0IiwidmlkZW8iOnsiY2FuUHVibGlzaCI6dHJ1ZSwiY2FuUHVibGlzaERhdGEiOnRydWUsImNhblN1YnNjcmliZSI6dHJ1ZSwicm9vbSI6IumqkeeMquWOu-aXheihjCIsInJvb21Kb2luIjp0cnVlfX0.6lDgRWJuA-mAsiTwEx8Oy3rTDG0tD5h5lAu4Z4FFh4E"
    
    private var testRoom: Room? = null
    
    /**
     * 运行自动化测试
     * 
     * 注意：这会在应用启动时自动运行测试
     * 仅用于开发调试，生产环境应禁用
     */
    fun runTests(application: Application) {
        Log.d(TAG, "========================================")
        Log.d(TAG, "开始 LiveKit 自动化测试")
        Log.d(TAG, "========================================")
        
        CoroutineScope(Dispatchers.IO).launch {
            try {
                // 测试1: 连接测试
                testConnection(application)
                
                delay(2000)
                
                // 测试2: 发送消息测试
                testSendMessage()
                
                delay(2000)
                
                // 测试3: 接收消息监听
                testReceiveMessage()
                
                delay(5000)
                
                Log.d(TAG, "========================================")
                Log.d(TAG, "✅ 所有测试完成")
                Log.d(TAG, "========================================")
                
            } catch (e: Exception) {
                Log.e(TAG, "❌ 测试失败", e)
            }
        }
    }
    
    private suspend fun testConnection(application: Application) {
        Log.d(TAG, "\n[测试1] 连接到 LiveKit 房间...")
        
        try {
            testRoom = LiveKit.create(
                appContext = application
            )
            
            testRoom!!.connect(TEST_ROOM_URL, TEST_TOKEN)
            
            // 等待连接完成
            delay(3000)
            
            val identity = testRoom!!.localParticipant.identity?.value
            Log.d(TAG, "✅ [测试1] 连接成功!")
            Log.d(TAG, "   - Participant: $identity")
            Log.d(TAG, "   - Room: ${testRoom!!.name}")
            
        } catch (e: Exception) {
            Log.e(TAG, "❌ [测试1] 连接失败", e)
            throw e
        }
    }
    
    private suspend fun testSendMessage() {
        Log.d(TAG, "\n[测试2] 发送测试消息...")
        
        if (testRoom == null) {
            Log.e(TAG, "❌ [测试2] Room 未初始化")
            return
        }
        
        try {
            val testMessage = "自动测试消息 - ${System.currentTimeMillis()}"
            
            val json = JSONObject().apply {
                put("type", "chat")
                put("text", testMessage)
                put("userName", "AutoTest")
            }
            
            val data = json.toString().toByteArray(Charsets.UTF_8)
            testRoom!!.localParticipant.publishData(data)
            
            Log.d(TAG, "✅ [测试2] 消息已发送!")
            Log.d(TAG, "   - 内容: $testMessage")
            
        } catch (e: Exception) {
            Log.e(TAG, "❌ [测试2] 发送消息失败", e)
        }
    }
    
    private suspend fun testReceiveMessage() {
        Log.d(TAG, "\n[测试3] 监听接收消息（持续5秒）...")
        
        if (testRoom == null) {
            Log.e(TAG, "❌ [测试3] Room 未初始化")
            return
        }
        
        try {
            var messageCount = 0
            
            val job = CoroutineScope(Dispatchers.IO).launch {
                testRoom!!.events.events.collect { event ->
                    when (event) {
                        is RoomEvent.DataReceived -> {
                            try {
                                val jsonString = String(event.data, Charsets.UTF_8)
                                val json = JSONObject(jsonString)
                                
                                if (json.optString("type") == "chat") {
                                    val text = json.getString("text")
                                    val userName = json.optString("userName", "Unknown")
                                    
                                    messageCount++
                                    Log.d(TAG, "✅ [测试3] 收到消息 #$messageCount")
                                    Log.d(TAG, "   - 发送者: $userName")
                                    Log.d(TAG, "   - 内容: $text")
                                }
                            } catch (e: Exception) {
                                Log.e(TAG, "解析消息失败", e)
                            }
                        }
                        is RoomEvent.ParticipantConnected -> {
                            val identity = event.participant.identity?.value
                            Log.d(TAG, "📥 有新参与者加入: $identity")
                        }
                        is RoomEvent.ParticipantDisconnected -> {
                            val identity = event.participant.identity?.value
                            Log.d(TAG, "📤 参与者离开: $identity")
                        }
                        else -> {}
                    }
                }
            }
            
            // 在监听期间再发送一条消息
            delay(1000)
            val json = JSONObject().apply {
                put("type", "chat")
                put("text", "测试接收 - ${System.currentTimeMillis()}")
                put("userName", "AutoTest")
            }
            testRoom!!.localParticipant.publishData(json.toString().toByteArray())
            Log.d(TAG, "   已发送测试消息，等待接收...")
            
            // 等待5秒
            delay(4000)
            
            job.cancel()
            
            Log.d(TAG, "✅ [测试3] 监听完成")
            Log.d(TAG, "   - 共收到 $messageCount 条消息")
            
        } catch (e: Exception) {
            Log.e(TAG, "❌ [测试3] 监听消息失败", e)
        }
    }
    
    /**
     * 断开测试连接
     */
    fun cleanup() {
        testRoom?.disconnect()
        testRoom = null
        Log.d(TAG, "测试清理完成")
    }
}
