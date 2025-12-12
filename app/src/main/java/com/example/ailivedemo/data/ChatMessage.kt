package com.example.ailivedemo.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(tableName = "chat_messages")
data class ChatMessage(
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),
    
    @ColumnInfo(name = "room_name")
    val roomName: String, // 房间名称，用于隔离不同房间的消息
    
    val text: String,
    
    @ColumnInfo(name = "is_mine")
    val isMine: Boolean, // 是否是本地用户
    
    @ColumnInfo(name = "user_name")
    val userName: String, // 用户名
    
    val timestamp: Long = System.currentTimeMillis()
)
