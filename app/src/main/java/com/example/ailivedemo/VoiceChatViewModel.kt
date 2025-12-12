package com.example.ailivedemo

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ailivedemo.data.AppDatabase
import com.example.ailivedemo.data.ChatMessage
import com.example.ailivedemo.data.ChatRepository
import org.json.JSONObject
import java.nio.ByteBuffer
import io.livekit.android.LiveKit
import io.livekit.android.events.RoomEvent
import io.livekit.android.room.Room
import io.livekit.android.room.participant.RemoteParticipant
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch

class VoiceChatViewModel(application: Application) : AndroidViewModel(application) {

    private val context = application.applicationContext
    
    // LiveKit Room
    private val _room = MutableStateFlow<Room?>(null)
    val room: StateFlow<Room?> = _room.asStateFlow()

    private val _isConnected = MutableStateFlow(false)
    val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _micEnabled = MutableStateFlow(true)
    val micEnabled: StateFlow<Boolean> = _micEnabled.asStateFlow()
    
    // 数据库和消息
    private val repository: ChatRepository
    private val _currentRoomName = MutableStateFlow<String?>(null)
    
    private val _messages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val messages: StateFlow<List<ChatMessage>> = _messages.asStateFlow()
    
    // 语音识别
    private var speechRecognitionManager: SpeechRecognitionManager? = null
    private val _isRecognizing = MutableStateFlow(false)
    val isRecognizing: StateFlow<Boolean> = _isRecognizing.asStateFlow()
    
    // 音频流管理 (LiveKit)
    private val audioStreamManager = AudioStreamManager()

    companion object {
        private const val TAG = "VoiceChatViewModel"
    }
    
    init {
        val database = AppDatabase.getDatabase(context)
        repository = ChatRepository(database.chatMessageDao())
        
        // 初始化语音识别
        speechRecognitionManager = SpeechRecognitionManager(
            context = context,
            onResult = { recognizedText ->
                // 将识别结果保存为消息
                addMessage(recognizedText, isMine = true, userName = "我")
            },
            onError = { errorMessage ->
                Log.e(TAG, "语音识别错误: $errorMessage")
                _errorMessage.value = "语音识别失败: $errorMessage"
            }
        )
        
        // 监听当前房间变化，加载对应消息
        viewModelScope.launch {
            _currentRoomName.collect { roomName ->
                roomName?.let {
                    repository.getMessagesByRoom(it).collect { messageList ->
                        _messages.value = messageList
                    }
                }
            }
        }
    }

    fun connectToRoom(url: String, token: String) {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            Log.d(TAG, "开始连接到房间，URL: $url")
            
            try {
                // LiveKit 2.23+ 默认启用回声消除、噪声抑制和自动增益控制
                // 创建 Room 实例
                Log.d(TAG, "创建 LiveKit Room 实例（默认启用回声消除）...")
                val room = LiveKit.create(context)
                
                // Connect
                Log.d(TAG, "正在连接...")
                room.connect(url, token)
                Log.d(TAG, "连接成功！")
                
                // 设置当前房间名（从 URL 提取或使用默认）
                val roomName = extractRoomNameFromUrl(url)
                _currentRoomName.value = roomName
                Log.d(TAG, "当前房间: $roomName（回声消除已默认启用）")
                
                // Determine initial mic state (defaulting to enabled for this demo logic, but track might not be published yet)
                val localParticipant = room.localParticipant
                localParticipant.setMicrophoneEnabled(true)
                Log.d(TAG, "麦克风已启用")
                
                _room.value = room
                _isConnected.value = true
                _micEnabled.value = true
                _isLoading.value = false

                Log.d(TAG, "连接流程完成")
                
                // 启动房间事件监听
                observeRoomEvents(room)
                
                Log.d(TAG, "LocalParticipant identity: ${room.localParticipant.identity}")
                
            } catch (e: Exception) {
                Log.e(TAG, "连接失败", e)
                _errorMessage.value = "连接失败: ${e.message}"
                _isConnected.value = false
                _isLoading.value = false
            }
        }
    }
    
    private fun observeRoomEvents(room: Room) {
        viewModelScope.launch {
            // LiveKit RoomEventBus (room.events) has an 'events' property which is the SharedFlow
            room.events.events.collect { event ->
                when (event) {
                    is RoomEvent.TrackSubscribed -> {
                        // 只处理远程参与者的音频轨道，过滤掉本地参与者
                        if (event.participant is RemoteParticipant) {
                            audioStreamManager.onTrackSubscribed(
                                event.track, 
                                event.participant as RemoteParticipant
                            )
                        } else {
                            Log.d(TAG, "过滤掉本地参与者的音频轨道")
                        }
                    }
                    is RoomEvent.TrackUnsubscribed -> {
                        if (event.participant is RemoteParticipant) {
                            audioStreamManager.onTrackUnsubscribed(
                                event.track,
                                event.participant as RemoteParticipant
                            )
                        }
                    }
                    is RoomEvent.DataReceived -> {
                        // 接收到其他参与者发送的数据消息
                        try {
                            val data = event.data
                            val participant = event.participant
                            val senderIdentity = participant?.identity?.value ?: participant?.sid?.value ?: "Unknown"
                            
                            handleDataReceived(data, senderIdentity)
                        } catch (e: Exception) {
                            Log.e(TAG, "DataReceived 事件处理失败", e)
                        }
                    }
                    is RoomEvent.Disconnected -> {
                        Log.d(TAG, "房间已断开连接")
                        _isConnected.value = false
                        audioStreamManager.cleanup()
                    }
                    else -> {}
                }
            }
        }
    }
    
    private fun handleDataReceived(data: ByteArray, senderIdentity: String) {
        try {
            val jsonString = String(data, Charsets.UTF_8)
            val json = JSONObject(jsonString)
            
            val messageType = json.optString("type", "")
            if (messageType == "chat") {
                val text = json.getString("text")
                val userName = json.optString("userName", senderIdentity)
                
                // 检查是否是自己发送的消息（过滤掉）
                val localIdentity = _room.value?.localParticipant?.identity?.value
                if (senderIdentity == localIdentity) {
                    Log.d(TAG, "过滤掉自己发送的消息: $text")
                    return
                }
                
                Log.d(TAG, "收到消息: $text from $userName (identity: $senderIdentity)")
                
                // 保存到数据库（标记为非本人消息）
                viewModelScope.launch {
                    addMessageToDatabase(text, isMine = false, userName = userName)
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "解析接收数据失败", e)
        }
    }
    
    private fun extractRoomNameFromUrl(url: String): String {
        // 简单提取逻辑，实际应根据 URL 格式调整
        return url.substringAfterLast("/").ifEmpty { "default-room" }
    }

    fun disconnect() {
        viewModelScope.launch {
            _room.value?.disconnect()
            _room.value = null
            _isConnected.value = false
            _currentRoomName.value = null
            audioStreamManager.cleanup()
        }
    }

    fun toggleMic() {
        viewModelScope.launch {
            _room.value?.localParticipant?.let { participant ->
                val newEnabledState = !participant.isMicrophoneEnabled
                participant.setMicrophoneEnabled(newEnabledState)
                _micEnabled.value = newEnabledState
            }
        }
    }
    
    // 添加消息（发送到房间）
    fun addMessage(text: String, isMine: Boolean = true, userName: String = "我") {
        viewModelScope.launch {
            val room = _room.value
            if (room == null) {
                Log.e(TAG, "房间未连接，无法发送消息")
                return@launch
            }
            
            // 先保存到本地数据库
            addMessageToDatabase(text, isMine, userName)
            
            // 通过 LiveKit DataChannel 发送到房间
            try {
                val json = JSONObject().apply {
                    put("type", "chat")
                    put("text", text)
                    put("userName", userName)
                }
                val data = json.toString().toByteArray(Charsets.UTF_8)
                
                room.localParticipant.publishData(data)
                Log.d(TAG, "消息已发送到房间: $text")
            } catch (e: Exception) {
                Log.e(TAG, "发送消息失败", e)
                _errorMessage.value = "发送消息失败: ${e.message}"
            }
        }
    }
    
    // 添加消息到数据库（内部方法）
    private suspend fun addMessageToDatabase(text: String, isMine: Boolean, userName: String) {
        val roomName = _currentRoomName.value ?: return
        val message = ChatMessage(
            roomName = roomName,
            text = text,
            isMine = isMine,
            userName = userName,
        )
        repository.addMessage(message)
        Log.d(TAG, "消息已保存: $text")
    }
    
    // 清空当前房间的消息记录
    fun clearMessages() {
        viewModelScope.launch {
            val roomName = _currentRoomName.value ?: return@launch
            repository.clearRoom(roomName)
            Log.d(TAG, "房间消息已清空")
        }
    }
    
    // 开始语音识别
    fun startVoiceRecognition() {
        if (_isRecognizing.value) return
        
        Log.d(TAG, "开始语音识别")
        speechRecognitionManager?.startListening()
        _isRecognizing.value = true
    }
    
    // 停止语音识别
    fun stopVoiceRecognition() {
        if (!_isRecognizing.value) return
        
        Log.d(TAG, "停止语音识别")
        speechRecognitionManager?.stopListening()
        _isRecognizing.value = false
    }

    override fun onCleared() {
        super.onCleared()
        _room.value?.disconnect()
        speechRecognitionManager?.destroy()
        audioStreamManager.cleanup()
    }
}
